package com.beadweaver.model;

public class TilingRule {
    public String type = "grid";   // "grid" | "radial"

    // grid
    public int rows = 2, cols = 2;
    public double spacingX = 80, spacingY = 80;
    public boolean mirror = false;

    // radial
    public int count = 6;
    public double radius = 120;

    public TilingRule() {}
}