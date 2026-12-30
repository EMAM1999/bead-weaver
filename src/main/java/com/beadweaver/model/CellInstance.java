package com.beadweaver.model;

import java.util.ArrayList;
import java.util.List;

public class CellInstance {

       public String id;
       public String cellId;
       public double anchorX, anchorY;
       public double rotation;         // radians
       public List<BeadInstance> beads = new ArrayList<BeadInstance>();
       public ThreadPath internalThread; // copied from the cell; independent per instance


       public CellInstance() {
       }


       public CellInstance(String id , String cellId) {
              this.id = id;
              this.cellId = cellId;
       }

}
