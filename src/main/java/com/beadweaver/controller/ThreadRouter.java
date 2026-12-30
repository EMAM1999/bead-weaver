package com.beadweaver.controller;

import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.BeadType;
import com.beadweaver.model.ThreadPath;
import com.beadweaver.model.Vec2;

public final class ThreadRouter {
    private ThreadRouter() {
    }

    private static final double HOLE_FRAC = 0.55;

    /** World-space hole endpoints (entry/exit candidates). */
    public static Vec2[] holeEndpoints(BeadInstance b, BeadType t) {
        double hx = Math.cos(b.rotation), hy = Math.sin(b.rotation);
        double half = t.size * HOLE_FRAC;
        return new Vec2[] {
                new Vec2(b.x - hx * half, b.y - hy * half),
                new Vec2(b.x + hx * half, b.y + hy * half)
        };
    }

    /**
     * Build a bead pass: entry = hole endpoint nearest to `from`,
     * exit = the opposite endpoint. If `from` is null (very first pass),
     * enter from the "minus" side.
     */
    public static ThreadPath.Pass passThrough(BeadInstance b, BeadType t, Vec2 from) {
        Vec2[] ends = holeEndpoints(b, t);
        Vec2 entry, exit;
        if (from == null) {
            entry = ends[0];
            exit = ends[1];
        } else {
            double d0 = dist2(from, ends[0]);
            double d1 = dist2(from, ends[1]);
            if (d0 <= d1) {
                entry = ends[0];
                exit = ends[1];
            } else {
                entry = ends[1];
                exit = ends[0];
            }
        }
        return new ThreadPath.Pass(b.id, entry, exit);
    }

    private static double dist2(Vec2 a, Vec2 b) {
        double dx = a.x - b.x, dy = a.y - b.y;
        return dx * dx + dy * dy;
    }
}