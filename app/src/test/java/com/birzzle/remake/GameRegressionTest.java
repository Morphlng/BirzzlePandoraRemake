package com.birzzle.remake;

import org.junit.Test;

/** Run the same deterministic checks in Gradle's variant tests and Android Studio. */
public final class GameRegressionTest {
    @Test public void boardAndSettlement() {
        BoardRegression.main(new String[0]);
    }

    @Test public void menuAndClassic() {
        ClassicSceneRegression.main(new String[0]);
    }
}
