package com.beadweaver.model;

import java.util.ArrayList;
import java.util.List;

public class ThreadPath {
    public String id;
    public String typeId;
    /** The passes, in order. A pass is either a bead hole or a free waypoint. */
    public List<Pass> passes = new ArrayList<Pass>();

    public ThreadPath() {
    }

    public ThreadPath(String id, String typeId) {
        this.id = id;
        this.typeId = typeId;
    }

    public static class Pass {
        public String beadId; // null => free waypoint (no bead)
        public Vec2 point; // where the thread enters: hole side or free point
        public Vec2 exit; // where it leaves: opposite hole side (== point if free)

        public Pass() {
        }

        public Pass(String beadId, Vec2 point, Vec2 exit) {
            this.beadId = beadId;
            this.point = point;
            this.exit = exit;
        }

        public boolean isBead() {
            return beadId != null;
        }
    }
}