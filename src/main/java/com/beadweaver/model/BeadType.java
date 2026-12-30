package com.beadweaver.model;

public class BeadType {
    public String id;
    public String name;
    public String shape;      // "round" | "cube" | "tube" | "oval"
    public double size;       // radius in px
    public String color;      // "#rrggbb"
    public double brightness; // 0..1
    public String finish;     // "matte" | "glossy" | "metallic"

    public BeadType() {}

    public BeadType(String id, String name, String shape, double size,
                    String color, double brightness, String finish) {
        this.id = id; this.name = name; this.shape = shape; this.size = size;
        this.color = color; this.brightness = brightness; this.finish = finish;
    }
}