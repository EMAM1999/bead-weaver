package com.beadweaver.model;

public final class ProjectFactory {

       private ProjectFactory() {
       }


       public static Project newDefault() {
              Project p = new Project();
              p.beadTypes.add(new BeadType("bt_red_round_s" , "Red Round - S" , "round" , 16 , "#d9433f" , 0.6 , "glossy"));
              p.beadTypes.add(new BeadType("bt_red_round_m" , "Red Round - M" , "round" , 18 , "#d9433f" , 0.8 , "glossy"));
              p.beadTypes.add(new BeadType("bt_red_round_l" , "Red Round - L" , "round" , 22 , "#d9433f" , 1.0 , "glossy"));

              p.beadTypes.add(new BeadType("bt_blue_round_s" , "Blue Round - S" , "round" , 16 , "#3f7fd9" , 0.6 , "glossy"));
              p.beadTypes.add(new BeadType("bt_blue_round_m" , "Blue Round - M" , "round" , 18 , "#3f7fd9" , 0.8 , "glossy"));
              p.beadTypes.add(new BeadType("bt_blue_round_l" , "Blue Round - L" , "round" , 22 , "#3f7fd9" , 1.0 , "glossy"));

              p.beadTypes.add(new BeadType("bt_gold_cube_s" , "Gold Cube - S" , "cube" , 16 , "#e6c34a" , 0.6 , "metallic"));
              p.beadTypes.add(new BeadType("bt_gold_cube_m" , "Gold Cube - M" , "cube" , 18 , "#e6c34a" , 0.8 , "metallic"));
              p.beadTypes.add(new BeadType("bt_gold_cube_l" , "Gold Cube - L" , "cube" , 22 , "#e6c34a" , 1.0 , "metallic"));

              p.beadTypes.add(new BeadType("bt_jade_tube_s" , "Jade Tube - S" , "tube" , 16 , "#4caf7d" , 0.6 , "matte"));
              p.beadTypes.add(new BeadType("bt_jade_tube_m" , "Jade Tube - M" , "tube" , 18 , "#4caf7d" , 0.8 , "matte"));
              p.beadTypes.add(new BeadType("bt_jade_tube_l" , "Jade Tube - L" , "tube" , 22 , "#4caf7d" , 1.0 , "matte"));

              p.beadTypes.add(new BeadType("bt_white_oval_s" , "White Oval - S" , "oval" , 16 , "#f2f2f2" , 0.6 , "matte"));
              p.beadTypes.add(new BeadType("bt_white_oval_m" , "White Oval - M" , "oval" , 18 , "#f2f2f2" , 0.8 , "matte"));
              p.beadTypes.add(new BeadType("bt_white_oval_l" , "White Oval - L" , "oval" , 22 , "#f2f2f2" , 1.0 , "matte"));

              p.beadTypes.add(new BeadType("bt_black_round_s" , "Black Round - S" , "round" , 16 , "#222222" , 0.6 , "matte"));
              p.beadTypes.add(new BeadType("bt_black_round_m" , "Black Round - M" , "round" , 18 , "#222222" , 0.8 , "matte"));
              p.beadTypes.add(new BeadType("bt_black_round_l" , "Black Round - L" , "round" , 22 , "#222222" , 1.0 , "matte"));

              p.threadTypes.add(new ThreadType("tt_white" , "#f5f5f5" , 2.0));
              p.threadTypes.add(new ThreadType("tt_red" , "#c0392b" , 2.0));
              p.threadTypes.add(new ThreadType("tt_black" , "#111111" , 2.0));
              return p;
       }

}
