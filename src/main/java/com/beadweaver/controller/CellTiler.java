package com.beadweaver.controller;

import com.beadweaver.model.BaseCell;
import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.CellInstance;
import com.beadweaver.model.ThreadPath;
import com.beadweaver.model.TilingRule;
import com.beadweaver.model.Vec2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CellTiler {
    private CellTiler() {}

    /** Instantiate a cell at a point (no tiling). */
    public static CellInstance instantiate(BaseCell cell, double x, double y) {
        return build(cell, x, y, 0, false);
    }

    /** Tile a cell: grid or radial. */
    public static List<CellInstance> tile(BaseCell cell, TilingRule rule,
                                          double originX, double originY) {
        List<CellInstance> out = new ArrayList<>();
        if ("radial".equals(rule.type)) {
            for (int i = 0; i < rule.count; i++) {
                double a = 2 * Math.PI * i / rule.count;
                double cx = originX + rule.radius * Math.cos(a);
                double cy = originY + rule.radius * Math.sin(a);
                out.add(build(cell, cx, cy, a, false));
            }
        } else { // grid
            for (int r = 0; r < rule.rows; r++) {
                for (int c = 0; c < rule.cols; c++) {
                    double cx = originX + c * rule.spacingX;
                    double cy = originY + r * rule.spacingY;
                    boolean mirror = rule.mirror && ((r + c) % 2 == 1);
                    out.add(build(cell, cx, cy, 0, mirror));
                }
            }
        }
        return out;
    }

    /** Build one instance: transform beads, then transform the thread using the id map. */
    private static CellInstance build(BaseCell cell, double tx, double ty,
                                      double rotation, boolean mirror) {
        CellInstance ci = new CellInstance("ci" + System.nanoTime(), cell.id);
        ci.anchorX = tx; ci.anchorY = ty; ci.rotation = rotation;

        Map<String, String> idMap = new HashMap<>();
        ci.beads.addAll(transformBeads(cell.beads, tx, ty, rotation, mirror, idMap));
        ci.internalThread = transformThread(cell.thread, tx, ty, rotation, mirror, idMap);
        return ci;
    }

    // ---- transforms ----

    private static List<BeadInstance> transformBeads(List<BeadInstance> src,
                                                     double tx, double ty,
                                                     double rotation,
                                                     boolean mirror,
                                                     Map<String, String> idMap) {
        List<BeadInstance> out = new ArrayList<>();
        double cos = Math.cos(rotation), sin = Math.sin(rotation);
        for (BeadInstance b : src) {
            double lx = mirror ? -b.x : b.x;
            double ly = b.y;
            double wx = tx + lx * cos - ly * sin;
            double wy = ty + lx * sin + ly * cos;

            String newId = "b" + System.nanoTime();
            BeadInstance nb = new BeadInstance(newId, b.typeId, wx, wy);
            nb.rotation = b.rotation + rotation;
//            nb.holeAngle = (mirror ? Math.PI - b.holeAngle : b.holeAngle) + rotation;
            out.add(nb);

            if (b.id != null) idMap.put(b.id, newId);
        }
        return out;
    }

    private static ThreadPath transformThread(ThreadPath src,
                                              double tx, double ty,
                                              double rotation,
                                              boolean mirror,
                                              Map<String, String> idMap) {
        if (src == null || src.passes == null || src.passes.isEmpty()) return null;
        ThreadPath tp = new ThreadPath("t" + System.nanoTime(), src.typeId);
        double cos = Math.cos(rotation), sin = Math.sin(rotation);
        for (ThreadPath.Pass p : src.passes) {
            Vec2 a = map(p.point, tx, ty, cos, sin, mirror);
            Vec2 e = map(p.exit,  tx, ty, cos, sin, mirror);
            // Re-point the pass at the instance's new bead id (if it was a bead pass)
            String newBeadId = null;
            if (p.beadId != null) {
                newBeadId = idMap.get(p.beadId);
            }
            tp.passes.add(new ThreadPath.Pass(newBeadId, a, e));
        }
        return tp;
    }

    private static Vec2 map(Vec2 v, double tx, double ty,
                            double cos, double sin, boolean mirror) {
        double lx = mirror ? -v.x : v.x;
        double ly = v.y;
        return new Vec2(tx + lx * cos - ly * sin, ty + lx * sin + ly * cos);
    }
}