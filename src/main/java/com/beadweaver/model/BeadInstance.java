package com.beadweaver.model;

public class BeadInstance {
    public String id;
    public String typeId;
    public double x, y;
    public double rotation;   // radians
//    public double holeAngle;  // radians — hole axis direction (0 = horizontal)

    public BeadInstance() {}

    public BeadInstance(String id, String typeId, double x, double y) {
        this.id = id; this.typeId = typeId;
        this.x = x; this.y = y;
        this.rotation = 0;
//        this.holeAngle = 0;
    }
}