package com.beadweaver.model;

public class Vec2 {
    public double x, y;

    public Vec2() { this(0, 0); }
    public Vec2(double x, double y) { this.x = x; this.y = y; }

    public Vec2 add(Vec2 o) { return new Vec2(x + o.x, y + o.y); }


       public double getX() {
              return x;
       }


       public double getY() {
              return y;
       }
    public Vec2 sub(Vec2 o) { return new Vec2(x - o.x, y - o.y); }
    public Vec2 scale(double s) { return new Vec2(x * s, y * s); }
    public double dot(Vec2 o) { return x * o.x + y * o.y; }
    public double len() { return Math.hypot(x, y); }
    public Vec2 norm() {
        double l = len();
        return l == 0 ? new Vec2(0, 0) : new Vec2(x / l, y / l);
    }
    
}