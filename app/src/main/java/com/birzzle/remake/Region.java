package com.birzzle.remake;

/** 图集中的一个精灵区域。 */
public class Region {
    public String name;
    public int texture;
    public float u0, v0, u1, v1;
    public int w, h;      // 图集内像素尺寸
    public int ow, oh;    // 原始尺寸（逻辑坐标）
    public float offsetX, offsetY;
}
