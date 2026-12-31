package com.beadweaver.model;

public class BeadType {
    public String id;
    public String name;
    public String shape;      // "round" | "cube" | "tube" | "oval"
    public double size;       // outer radius in px
    public double holeRadius; // physical hole radius (bore) in px — thread must fit through
    public String color;      // "#rrggbb"
    public double brightness; // 0..1
    public String finish;     // "matte" | "glossy" | "metallic"

    public BeadType() {}

    public BeadType(String id, String name, String shape, double size,
                    double holeRadius, String color, double brightness, String finish) {
        this.id = id;
        this.name = name;
        this.shape = shape;
        this.size = size;
        this.holeRadius = holeRadius;
        this.color = color;
        this.brightness = brightness;
        this.finish = finish;
    }

    /**
     * Hole radius with a safe default for old bead types that were created
     * before holeRadius existed (Jackson leaves a primitive double at 0).
     */
    public double effectiveHoleRadius() {
        if (holeRadius > 0) return holeRadius;
        return Math.max(1.0, size * 0.15);   // fallback: 15% of bead size
    }
}