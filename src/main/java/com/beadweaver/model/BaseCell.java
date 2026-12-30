package com.beadweaver.model;

import java.util.ArrayList;
import java.util.List;

public class BaseCell {
    public String id;
    public String name;
    /** Beads in LOCAL coords (centered around the cell anchor). */
    public List<BeadInstance> beads = new ArrayList<BeadInstance>();
    /** Optional ordered thread through this cell's beads, in the same local coord space. */
    public ThreadPath thread;

    public BaseCell() {}
    public BaseCell(String id, String name) { this.id = id; this.name = name; }
}