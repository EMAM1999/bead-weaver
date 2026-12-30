package com.beadweaver.model;

import java.util.ArrayList;
import java.util.List;

public class BaseCell {
    public String id;
    public String name;
    public List<BeadInstance> beads = new ArrayList<BeadInstance>();
    public ThreadPath internalThread; // optional

    public BaseCell() {}
    public BaseCell(String id, String name) {
        this.id = id; this.name = name;
    }
}