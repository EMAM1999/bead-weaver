package com.beadweaver.view;

import com.beadweaver.model.BeadType;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

public final class BeadRenderer {
    private BeadRenderer() {}

    /** Draws a bead centered at (cx, cy), rotated, with its hole slot. */
    public static void draw(GraphicsContext g, BeadType t, double cx, double cy,
                            double rotation, double holeAngle, boolean showHole) {
        double r = t.size;
        Color base = Color.web(t.color);
        base = base.deriveColor(0, 1, 0.5 + t.brightness * 0.7, 1);

        g.save();
        g.translate(cx, cy);
        g.rotate(Math.toDegrees(rotation));

        switch (t.shape) {
            case "cube":
                drawCube(g, r, base, t.finish);
                break;
            case "tube":
                drawTube(g, r, base, t.finish);
                break;
            case "oval":
                drawOval(g, r, base, t.finish);
                break;
            default:
                drawRound(g, r, base, t.finish);
        }

        if (showHole) {
            // hole slot — a short line through the center along holeAngle
            // (rotated by -rotation so it stays world-correct relative to bead)
            g.save();
            g.rotate(Math.toDegrees(holeAngle - rotation));
            g.setStroke(Color.rgb(0, 0, 0, 0.55));
            g.setLineWidth(Math.max(2, r * 0.18));
            g.strokeLine(-r * 0.55, 0, r * 0.55, 0);
            g.restore();
        }
        g.restore();
    }

    private static RadialGradient gradientFor(Color base, String finish) {
        double spec = "metallic".equals(finish) ? 1.0 : ("glossy".equals(finish) ? 0.85 : 0.55);
        return new RadialGradient(0, 0, 0.35, 0.35, 0.75, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, base.interpolate(Color.WHITE, spec)),
                new Stop(0.7, base),
                new Stop(1.0, base.deriveColor(0, 1, 0.55, 1)));
    }

    private static void drawRound(GraphicsContext g, double r, Color base, String finish) {
        g.setFill(gradientFor(base, finish));
        g.fillOval(-r, -r, 2 * r, 2 * r);
        g.setStroke(base.deriveColor(0, 1, 0.45, 1));
        g.setLineWidth(1.2);
        g.strokeOval(-r, -r, 2 * r, 2 * r);
    }

    private static void drawCube(GraphicsContext g, double r, Color base, String finish) {
        g.setFill(gradientFor(base, finish));
        g.fillRoundRect(-r, -r, 2 * r, 2 * r, r * 0.25, r * 0.25);
        g.setStroke(base.deriveColor(0, 1, 0.45, 1));
        g.setLineWidth(1.2);
        g.strokeRoundRect(-r, -r, 2 * r, 2 * r, r * 0.25, r * 0.25);
    }

    private static void drawTube(GraphicsContext g, double r, Color base, String finish) {
        g.setFill(gradientFor(base, finish));
        g.fillRoundRect(-r, -r * 0.6, 2 * r, 1.2 * r, r * 0.5, r * 0.5);
        g.setStroke(base.deriveColor(0, 1, 0.45, 1));
        g.setLineWidth(1.2);
        g.strokeRoundRect(-r, -r * 0.6, 2 * r, 1.2 * r, r * 0.5, r * 0.5);
    }

    private static void drawOval(GraphicsContext g, double r, Color base, String finish) {
        g.setFill(gradientFor(base, finish));
        g.fillOval(-r, -r * 0.7, 2 * r, 1.4 * r);
        g.setStroke(base.deriveColor(0, 1, 0.45, 1));
        g.setLineWidth(1.2);
        g.strokeOval(-r, -r * 0.7, 2 * r, 1.4 * r);
    }
}