package com.beadweaver.model;

import java.util.ArrayList;
import java.util.List;

public class ThreadPath {
    public String id;
    public String typeId;
    /** Snapped polyline actually rendered. */
    public List<Vec2> points = new ArrayList<Vec2>();
    /** Original free-drawn stroke (used for re-routing when beads move). */
    public List<Vec2> rawPoints = new ArrayList<Vec2>();
    public List<String> beadIds = new ArrayList<String>();
    public List<HoleSegment> holeSegments = new ArrayList<HoleSegment>();

    public ThreadPath() {}
    public ThreadPath(String id, String typeId) { this.id = id; this.typeId = typeId; }

    public static class HoleSegment {
        public String beadId;
        public Vec2 entry;
        public Vec2 exit;
        public HoleSegment() {}
        public HoleSegment(String beadId, Vec2 entry, Vec2 exit) {
            this.beadId = beadId; this.entry = entry; this.exit = exit;
        }
    }
}