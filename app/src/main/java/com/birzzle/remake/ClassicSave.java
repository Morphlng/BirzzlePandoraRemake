package com.birzzle.remake;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

record ClassicSave(int[][] board, int[] preview, int level, int progress, int score, int removed,
                   int maxCombo, int chain, double elapsed, float comboRemaining, float dropTimer,
                   float refillTimer, int refills, float rescue, boolean resolving, float grace,
                   float pendingTime, List<Throw> throwsInFlight,
                   long nextRowSeed, boolean playedClear) {
    record Throw(int x, int y, int target) {}
    private static final int VERSION = 4;

    String encode() {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION);
            for (int[] column : board) for (int tile : column) out.writeByte(tile);
            for (int tile : preview) out.writeByte(tile);
            for (int v : new int[]{level, progress, score, removed, maxCombo, chain}) out.writeInt(v);
            out.writeDouble(elapsed);
            out.writeFloat(comboRemaining);
            out.writeFloat(dropTimer);
            out.writeFloat(refillTimer);
            out.writeInt(refills);
            out.writeFloat(rescue);
            out.writeBoolean(resolving);
            out.writeFloat(grace);
            out.writeFloat(pendingTime);
            out.writeByte(throwsInFlight.size());
            for (Throw move : throwsInFlight) {
                out.writeByte(move.x);
                out.writeByte(move.y);
                out.writeByte(move.target);
            }
            out.writeLong(nextRowSeed);
            out.writeBoolean(playedClear);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }

    static ClassicSave decode(String encoded) {
        if (encoded == null || encoded.length() > 512) return null;
        try (var in = new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(encoded)))) {
            int version = in.readUnsignedByte();
            if (version < 1 || version > VERSION) return null;
            int[][] board = new int[ClassicRules.WIDTH][ClassicRules.HEIGHT];
            for (int[] column : board) {
                boolean occupied = false;
                for (int y = 0; y < column.length; y++) {
                    int tile = in.readUnsignedByte();
                    if (tile == 255 && !occupied) tile = BoardRules.EMPTY;
                    else if (tile < BoardRules.COLORS || (tile >= BoardRules.POWER
                            && tile < BoardRules.POWER + 4 * BoardRules.COLORS)) occupied = true;
                    else return null;
                    column[y] = tile;
                }
            }
            int[] preview = new int[ClassicRules.WIDTH];
            for (int x = 0; x < preview.length; x++) {
                preview[x] = in.readUnsignedByte();
                if (preview[x] >= BoardRules.COLORS) return null;
            }
            int level = in.readInt(), progress = in.readInt(), score = in.readInt(), removed = in.readInt();
            int maxCombo = in.readInt(), chain = in.readInt();
            double elapsed = in.readDouble();
            float combo = in.readFloat(), drop = in.readFloat(), refill = in.readFloat();
            int refills = in.readInt();
            float rescue = in.readFloat();
            boolean resolving = in.readBoolean();
            float grace = in.readFloat(), pendingTime = in.readFloat();
            // Versions 1 and 2 stored one optional move as a triple, with -1 for no move.
            int count = version < 3 ? 1 : in.readUnsignedByte();
            if (count > ClassicRules.WIDTH * ClassicRules.HEIGHT) return null;
            List<Throw> moves = new ArrayList<>(count);
            int[] heights = new int[board.length];
            for (int x = 0; x < board.length; x++) {
                for (int tile : board[x]) if (tile != BoardRules.EMPTY) heights[x]++;
            }
            long used = 0;
            for (int i = 0; i < count; i++) {
                int x = in.readByte(), y = in.readByte(), target = in.readByte();
                if (version < 3 && x == -1) continue;
                if (!resolving || !BoardRules.inside(board, x, y) || board[x][y] == BoardRules.EMPTY
                        || x == target || !BoardRules.inside(board, target, 0)
                        || heights[target] == ClassicRules.HEIGHT) return null;
                long bit = 1L << (x * ClassicRules.HEIGHT + y);
                if ((used & bit) != 0) return null;
                used |= bit;
                heights[x]--;
                heights[target]++;
                moves.add(new Throw(x, y, target));
            }
            // Version 1 did not distinguish a settling row from a scored clear.
            long nextRowSeed = version == 1 ? java.util.Arrays.deepHashCode(board) : in.readLong();
            boolean playedClear = version == 1 ? resolving && chain > 0 : in.readBoolean();
            if (level < 1 || progress < 0) return null;
            // A scored but not yet compacted wave can add an entire board.
            int maxProgress = version >= 4 && level <= 3
                    ? ClassicRules.goal(level) - 1 + ClassicRules.WIDTH * ClassicRules.HEIGHT : 100;
            if (progress > maxProgress) return null;
            if (version < 4) {
                progress = ClassicRules.migrateProgress(level, progress);
                if (combo > 2.5f) return null;
                combo = Math.min(combo, ClassicRules.COMBO_SECONDS);
            }
            ClassicSave save = new ClassicSave(board, preview, level, progress, score, removed, maxCombo,
                    chain, elapsed, combo, drop, refill, refills, rescue, resolving, grace, pendingTime,
                    moves, nextRowSeed, playedClear);
            if (in.available() != 0
                    || save.score < 0 || save.removed < 0 || save.chain < 0 || save.maxCombo < save.chain
                    || !Double.isFinite(save.elapsed) || save.elapsed < 0 || save.refills < 0
                    || !Float.isFinite(save.comboRemaining + save.dropTimer + save.refillTimer
                            + save.rescue + save.grace + save.pendingTime)) return null;
            // Only level two starts with a lead-in. Older checkpoints can still carry up to 12 s.
            float earliest = level == 2 && version >= 4 ? -ClassicRules.FIRST_PREVIEW_HOLD : 0;
            if (combo < 0 || combo > ClassicRules.COMBO_SECONDS || drop < earliest || drop > 12 || refill < 0 || refill > 0.24f
                    || rescue < 0 || rescue > ClassicRules.RESCUE_SECONDS || grace < 0 || grace > ClassicRules.MATCH_SECONDS
                    || pendingTime < 0 || pendingTime > 3 || (playedClear && !resolving)
                    || (grace > 0 && ((version < 4 && resolving) || !ClassicRules.hasMatch(board)))) return null;
            return save;
        } catch (IOException | IllegalArgumentException badSave) {
            return null;
        }
    }
}
