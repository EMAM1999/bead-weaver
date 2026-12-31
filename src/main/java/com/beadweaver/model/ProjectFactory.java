package com.beadweaver.model;

public final class ProjectFactory {

       private ProjectFactory() {
       }

       public static Project newDefault() {
              Project p = new Project();
              p.beadTypes.add(
                            new BeadType("bt_red_round_s", "Red RS", "round", 16, 1, "#d9433f", 0.6, "glossy"));
              p.beadTypes.add(
                            new BeadType("bt_red_round_m", "Red RM", "round", 18, 2, "#d9433f", 0.8, "glossy"));
              p.beadTypes.add(
                            new BeadType("bt_red_round_l", "Red RL", "round", 22, 3, "#d9433f", 1.0, "glossy"));

              p.beadTypes.add(new BeadType("bt_blue_round_s", "Blue RS", "round", 16, 1, "#3f7fd9", 0.6,
                            "glossy"));
              p.beadTypes.add(new BeadType("bt_blue_round_m", "Blue RM", "round", 18, 2, "#3f7fd9", 0.8,
                            "glossy"));
              p.beadTypes.add(new BeadType("bt_blue_round_l", "Blue RL", "round", 22, 3, "#3f7fd9", 1.0,
                            "glossy"));

              p.beadTypes.add(
                            new BeadType("bt_gold_cube_s", "Gold CS", "cube", 16, 1, "#e6c34a", 0.6, "metallic"));
              p.beadTypes.add(
                            new BeadType("bt_gold_cube_m", "Gold CM", "cube", 18, 2, "#e6c34a", 0.8, "metallic"));
              p.beadTypes.add(
                            new BeadType("bt_gold_cube_l", "Gold CL", "cube", 22, 3, "#e6c34a", 1.0, "metallic"));

              p.beadTypes.add(new BeadType("bt_jade_tube_s", "Jade TS", "tube", 16, 1, "#4caf7d", 0.6, "matte"));
              p.beadTypes.add(new BeadType("bt_jade_tube_m", "Jade TM", "tube", 18, 2, "#4caf7d", 0.8, "matte"));
              p.beadTypes.add(new BeadType("bt_jade_tube_l", "Jade TL", "tube", 22, 3, "#4caf7d", 1.0, "matte"));

              p.beadTypes.add(
                            new BeadType("bt_white_oval_s", "White OS", "oval", 16, 1, "#f2f2f2", 0.6, "matte"));
              p.beadTypes.add(
                            new BeadType("bt_white_oval_m", "White OM", "oval", 18, 2, "#f2f2f2", 0.8, "matte"));
              p.beadTypes.add(
                            new BeadType("bt_white_oval_l", "White OL", "oval", 22, 3, "#f2f2f2", 1.0, "matte"));

              p.beadTypes.add(new BeadType("bt_black_round_s", "Black RS", "round", 16, 1, "#222222", 0.6,
                            "matte"));
              p.beadTypes.add(new BeadType("bt_black_round_m", "Black RM", "round", 18, 2, "#222222", 0.8,
                            "matte"));
              p.beadTypes.add(new BeadType("bt_black_round_l", "Black RL", "round", 22, 3, "#222222", 1.0,
                            "matte"));

              p.threadTypes.add(new ThreadType("tt_white", "#f5f5f5", 2.0));
              p.threadTypes.add(new ThreadType("tt_red", "#c0392b", 2.0));
              p.threadTypes.add(new ThreadType("tt_black", "#111111", 2.0));
              return p;
       }

}
