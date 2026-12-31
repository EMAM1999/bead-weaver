package com.beadweaver.io;

import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.BeadType;
import com.beadweaver.model.Project;
import com.beadweaver.model.ThreadPath;
import com.beadweaver.model.ThreadType;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.WritableImage;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Exporter {
    private Exporter() {
    }

    // ---------- PNG ----------

    public static void exportPng(Canvas canvas, File file) throws IOException {
        WritableImage img = new WritableImage(
                (int) Math.max(1, canvas.getWidth()),
                (int) Math.max(1, canvas.getHeight()));
        canvas.snapshot(null, img);
        ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", file);
    }

    // ---------- Component details ----------

    /**
     * Build a summary of all bead types used (with count) and all thread types
     * used.
     * Thread thickness is derived from the smallest bead HOLE RADIUS in use —
     * a thread must fit through every hole it passes.
     */
    public static String buildDetailsText(Project project) {
        StringBuilder sb = new StringBuilder();

        // ---- Bead counts by type ----
        Map<String, Integer> beadCounts = new LinkedHashMap<>();
        for (BeadInstance b : project.beads) {
            Integer n = beadCounts.get(b.typeId);
            beadCounts.put(b.typeId, n == null ? 1 : n + 1);
        }

        // ---- Thread counts by type ----
        Map<String, Integer> threadCounts = new LinkedHashMap<>();
        int totalPasses = 0;
        for (ThreadPath tp : project.threads) {
            Integer n = threadCounts.get(tp.typeId);
            threadCounts.put(tp.typeId, n == null ? 1 : n + 1);
            totalPasses += tp.passes.size();
        }

        // ---- Derive thread thickness from smallest hole radius in use ----
        double minHoleRadius = Double.MAX_VALUE;
        for (BeadInstance b : project.beads) {
            if (!isThreaded(project, b.id))
                continue;
            BeadType t = findBeadType(project, b.typeId);
            if (t == null)
                continue;
            double r = t.effectiveHoleRadius(); // PHYSICAL bore radius
            if (r < minHoleRadius)
                minHoleRadius = r;
        }
        // Thread diameter must fit: thickness <= 2 * minHoleRadius.
        // Leave 20% clearance for rendering comfort.
        double derivedThickness = (minHoleRadius == Double.MAX_VALUE)
                ? 0
                : (2 * minHoleRadius) * 0.8;

        // ---- Header ----
        sb.append("BEADWEAVER — COMPONENT DETAILS\n");
        sb.append("================================\n\n");

        sb.append("SUMMARY\n");
        sb.append("  Beads placed    : ").append(project.beads.size()).append("\n");
        sb.append("  Bead types used : ").append(beadCounts.size()).append("\n");
        sb.append("  Threads         : ").append(project.threads.size()).append("\n");
        sb.append("  Thread passes   : ").append(totalPasses).append("\n");
        if (derivedThickness > 0) {
            sb.append(String.format(
                    "  Derived thread thickness : %.2f px  (80%% of smallest hole diameter %.2f px)%n",
                    derivedThickness, 2 * minHoleRadius));
        } else {
            sb.append("  Derived thread thickness : (no threaded beads)\n");
        }
        sb.append("\n");

        // ---- Beads ----
        sb.append("BEADS\n");
        sb.append("-----\n");
        for (Map.Entry<String, Integer> en : beadCounts.entrySet()) {
            BeadType t = findBeadType(project, en.getKey());
            if (t == null)
                continue;
            sb.append(String.format(
                    "  %-20s  x%-4d  shape=%-6s  size=%.1f  holeRadius=%.2f  color=%s  finish=%s%n",
                    safe(t.name, t.id), en.getValue(), t.shape, t.size,
                    t.effectiveHoleRadius(), t.color, t.finish));
        }
        sb.append("\n");

        // ---- Threads ----
        sb.append("THREADS\n");
        sb.append("-------\n");
        for (Map.Entry<String, Integer> en : threadCounts.entrySet()) {
            ThreadType tt = findThreadType(project, en.getKey());
            if (tt == null)
                continue;
            sb.append(String.format(
                    "  color=%-8s  x%-4d  thickness=%.2f px (derived from smallest hole)%n",
                    tt.color, en.getValue(), derivedThickness));
        }
        sb.append("\n");

        // ---- Notes ----
        sb.append("NOTES\n");
        sb.append("-----\n");
        sb.append("  Thread thickness is not stored per thread; it is derived from the\n");
        sb.append("  smallest bead hole RADIUS used along the threads. A thread must fit\n");
        sb.append("  through the hole, so diameter(thread) <= diameter(hole) = 2 * holeRadius.\n");
        sb.append("  The exported value is 80% of that diameter to leave clearance.\n");

        return sb.toString();
    }

    private static boolean isThreaded(Project project, String beadId) {
        for (ThreadPath tp : project.threads) {
            for (ThreadPath.Pass p : tp.passes) {
                if (beadId.equals(p.beadId))
                    return true;
            }
        }
        return false;
    }

    private static BeadType findBeadType(Project project, String id) {
        for (BeadType t : project.beadTypes)
            if (t.id.equals(id))
                return t;
        return null;
    }

    private static ThreadType findThreadType(Project project, String id) {
        for (ThreadType t : project.threadTypes)
            if (t.id.equals(id))
                return t;
        return null;
    }

    private static String safe(String s, String fallback) {
        return (s == null || s.trim().isEmpty()) ? fallback : s;
    }
}