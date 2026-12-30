package com.beadweaver.controller;

import com.beadweaver.model.BaseCell;
import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.CellInstance;
import com.beadweaver.model.ThreadPath;
import com.beadweaver.model.TilingRule;
import com.beadweaver.model.Vec2;

import java.util.ArrayList;
import java.util.List;

public final class CellTiler {

       private CellTiler() {
       }


       /** Instantiate a cell at a point (no tiling). */
       public static CellInstance instantiate(BaseCell cell , double x , double y) {
              CellInstance ci = new CellInstance("ci" + System.nanoTime() , cell.id);
              ci.anchorX = x;
              ci.anchorY = y;
              ci.rotation = 0;
              ci.beads.addAll(transformBeads(cell.beads , x , y , 0 , false));
              ci.internalThread = transformThread(cell.thread , x , y , 0 , false);
              return ci;
       }


       /** Tile a cell: grid or radial. Returns instances placed in the project. */
       public static List<CellInstance> tile(BaseCell cell , TilingRule rule ,
               double originX , double originY) {
              List<CellInstance> out = new ArrayList<CellInstance>();
              if ( "radial".equals(rule.type) ) {
                     for ( int i = 0 ; i < rule.count ; i++ ) {
                            double a = 2 * Math.PI * i / rule.count;
                            double cx = originX + rule.radius * Math.cos(a);
                            double cy = originY + rule.radius * Math.sin(a);
                            CellInstance ci = new CellInstance("ci" + System.nanoTime() , cell.id);
                            ci.anchorX = cx;
                            ci.anchorY = cy;
                            ci.rotation = a;
                            ci.beads.addAll(transformBeads(cell.beads , cx , cy , a , false));
                            ci.internalThread = transformThread(cell.thread , cx , cy , a , false);
                            out.add(ci);
                     }
              } else { // grid
                     for ( int r = 0 ; r < rule.rows ; r++ ) {
                            for ( int c = 0 ; c < rule.cols ; c++ ) {
                                   double cx = originX + c * rule.spacingX;
                                   double cy = originY + r * rule.spacingY;
                                   boolean mirror = rule.mirror && ((r + c) % 2 == 1);
                                   CellInstance ci = new CellInstance("ci" + System.nanoTime() , cell.id);
                                   ci.anchorX = cx;
                                   ci.anchorY = cy;
                                   ci.rotation = 0;
                                   ci.beads.addAll(transformBeads(cell.beads , cx , cy , 0 , mirror));
                                   ci.internalThread = transformThread(cell.thread , cx , cy , 0 , mirror);
                                   out.add(ci);
                            }
                     }
              }
              return out;
       }

       // ---- transforms ----

       private static List<BeadInstance> transformBeads(List<BeadInstance> src ,
               double tx , double ty ,
               double rotation ,
               boolean mirror) {
              List<BeadInstance> out = new ArrayList<BeadInstance>();
              double cos = Math.cos(rotation), sin = Math.sin(rotation);
              for ( BeadInstance b : src ) {
                     double lx = mirror ? -b.x : b.x;
                     double ly = b.y;
                     double wx = tx + lx * cos - ly * sin;
                     double wy = ty + lx * sin + ly * cos;

                     BeadInstance nb = new BeadInstance("b" + System.nanoTime() , b.typeId , wx , wy);
                     nb.rotation = b.rotation + rotation;
//            nb.holeAngle = (mirror ? Math.PI - b.holeAngle : b.holeAngle) + rotation;
                     out.add(nb);
              }
              return out;
       }


       private static ThreadPath transformThread(ThreadPath src ,
               double tx , double ty ,
               double rotation ,
               boolean mirror) {
              if ( src == null || src.passes == null || src.passes.isEmpty() ) {
                     return null;
              }
              ThreadPath tp = new ThreadPath("t" + System.nanoTime() , src.typeId);
              double cos = Math.cos(rotation), sin = Math.sin(rotation);
              for ( ThreadPath.Pass p : src.passes ) {
                     Vec2 a = map(p.point , tx , ty , cos , sin , mirror);
                     Vec2 e = map(p.exit , tx , ty , cos , sin , mirror);
                     tp.passes.add(new ThreadPath.Pass(p.beadId , a , e));
              }
              return tp;
       }


       private static Vec2 map(Vec2 v , double tx , double ty ,
               double cos , double sin , boolean mirror) {
              double lx = mirror ? -v.x : v.x;
              double ly = v.y;
              return new Vec2(tx + lx * cos - ly * sin , ty + lx * sin + ly * cos);
       }

}
