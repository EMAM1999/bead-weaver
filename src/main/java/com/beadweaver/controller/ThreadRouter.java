package com.beadweaver.controller;

import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.BeadType;
import com.beadweaver.model.ThreadPath;
import com.beadweaver.model.Vec2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class ThreadRouter {
    private ThreadRouter() {}
    private static final double HOLE_FRAC = 0.55;

    public static Vec2[] holeSegment(BeadInstance b, BeadType t) {
        double hx = Math.cos(b.holeAngle), hy = Math.sin(b.holeAngle);
        double half = t.size * HOLE_FRAC;
        return new Vec2[]{
            new Vec2(b.x - hx * half, b.y - hy * half),
            new Vec2(b.x + hx * half, b.y + hy * half)
        };
    }

    /** Snap a raw stroke through every hole crossing (multi-pass allowed). */
    public static ThreadPath snap(List<Vec2> raw,
                                  List<BeadInstance> beads,
                                  Map<String, BeadType> typeById,
                                  String typeId) {
        ThreadPath tp = new ThreadPath("t" + System.nanoTime(), typeId);
        tp.rawPoints.addAll(raw);
        if (raw.size() < 2) { tp.points.addAll(raw); return tp; }

        List<Hit> hits = collectHits(raw, beads, typeById);

        // Build snapped polyline
        int rawIdx = 0;
        tp.points.add(raw.get(0));
        for (Hit h : hits) {
            // add raw points strictly before this hit's segment
            while (rawIdx < h.segIndex) {
                rawIdx++;
                if (rawIdx < raw.size()) tp.points.add(raw.get(rawIdx));
            }
            tp.points.add(h.entry);
            tp.points.add(h.exit);
            tp.beadIds.add(h.bead.id);
            tp.holeSegments.add(new ThreadPath.HoleSegment(h.bead.id, h.entry, h.exit));
            rawIdx = h.segIndex + 1;
        }
        while (rawIdx < raw.size()) { tp.points.add(raw.get(rawIdx)); rawIdx++; }
        return tp;
    }

    /** Re-snap an existing thread from its stored rawPoints. */
    public static void reroute(ThreadPath tp,
                               List<BeadInstance> beads,
                               Map<String, BeadType> typeById) {
        if (tp.rawPoints == null || tp.rawPoints.size() < 2) return;
        ThreadPath fresh = snap(tp.rawPoints, beads, typeById, tp.typeId);
        // preserve id
        tp.points = fresh.points;
        tp.beadIds = fresh.beadIds;
        tp.holeSegments = fresh.holeSegments;
    }

    // ---- internals ----

    private static class Hit {
        int segIndex;
        double tOnSeg;
        BeadInstance bead;
        Vec2 entry, exit;
        double distAlong;
    }

    private static List<Hit> collectHits(List<Vec2> raw,
                                         List<BeadInstance> beads,
                                         Map<String, BeadType> typeById) {
        List<Hit> hits = new ArrayList<Hit>();
        double[] cum = new double[raw.size()];
        for (int i = 1; i < raw.size(); i++)
            cum[i] = cum[i - 1] + raw.get(i).sub(raw.get(i - 1)).len();

        for (BeadInstance b : beads) {
            BeadType t = typeById.get(b.typeId);
            if (t == null) continue;
            Vec2[] hole = holeSegment(b, t);

            for (int i = 0; i < raw.size() - 1; i++) {
                Vec2 p0 = raw.get(i), p1 = raw.get(i + 1);
                double[] st = segIntersect(p0, p1, hole[0], hole[1]);
                if (st == null) continue;

                Hit h = new Hit();
                h.segIndex = i;
                h.tOnSeg = st[0];
                h.bead = b;
                double dirDot = p1.sub(p0).dot(hole[1].sub(hole[0]));
                if (dirDot >= 0) { h.entry = hole[0]; h.exit = hole[1]; }
                else             { h.entry = hole[1]; h.exit = hole[0]; }
                h.distAlong = cum[i] + (cum[i + 1] - cum[i]) * st[0];
                hits.add(h);
                // NO break -> multi-pass: same bead can be hit several times
            }
        }
        hits.sort(new Comparator<Hit>() {
            public int compare(Hit a, Hit b) { return Double.compare(a.distAlong, b.distAlong); }
        });
        return hits;
    }

    private static Vec2 lerp(Vec2 a, Vec2 b, double t) {
        return new Vec2(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t);
    }

    private static double[] segIntersect(Vec2 p0, Vec2 p1, Vec2 a, Vec2 b) {
        double rX = p1.x - p0.x, rY = p1.y - p0.y;
        double sX = b.x - a.x,   sY = b.y - a.y;
        double denom = rX * sY - rY * sX;
        if (Math.abs(denom) < 1e-9) return null;
        double qpX = a.x - p0.x, qpY = a.y - p0.y;
        double t = (qpX * sY - qpY * sX) / denom;
        double u = (qpX * rY - qpY * rX) / denom;
        if (t >= 0 && t <= 1 && u >= 0 && u <= 1) return new double[]{ t, u };
        return null;
    }
}