package com.beadweaver.model;

public final class ProjectFactory {
    private ProjectFactory() {}

    public static Project newDefault() {
        Project p = new Project();
        p.beadTypes.add(new BeadType("bt_red_round",   "Red Round",   "round", 18, "#d9433f", 0.8, "glossy"));
        p.beadTypes.add(new BeadType("bt_blue_round",  "Blue Round",  "round", 22, "#3f7fd9", 0.7, "glossy"));
        p.beadTypes.add(new BeadType("bt_gold_cube",   "Gold Cube",   "cube",  16, "#e6c34a", 0.9, "metallic"));
        p.beadTypes.add(new BeadType("bt_jade_tube",   "Jade Tube",   "tube",  20, "#4caf7d", 0.6, "matte"));
        p.beadTypes.add(new BeadType("bt_white_oval",  "White Oval",  "oval",  24, "#f2f2f2", 0.5, "matte"));
        p.beadTypes.add(new BeadType("bt_black_round", "Black Round", "round", 20, "#222222", 0.2, "matte"));
        p.threadTypes.add(new ThreadType("tt_white", "#f5f5f5", 2.0));
        p.threadTypes.add(new ThreadType("tt_red",   "#c0392b", 2.0));
        p.threadTypes.add(new ThreadType("tt_black", "#111111", 2.0));
        return p;
    }
}