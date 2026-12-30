package com.beadweaver.model;

import java.util.ArrayList;
import java.util.List;

public class Project {

       public List<BeadType> beadTypes = new ArrayList<BeadType>();
       public List<ThreadType> threadTypes = new ArrayList<ThreadType>();
       public List<BeadInstance> beads = new ArrayList<BeadInstance>();
       public List<ThreadPath> threads = new ArrayList<ThreadPath>();
       public List<BaseCell> cells = new ArrayList<BaseCell>();
       public List<CellInstance> cellInstances = new ArrayList<CellInstance>();
       public boolean bulbOn = false;

}
