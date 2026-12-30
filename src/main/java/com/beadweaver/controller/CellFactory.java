//package com.beadweaver.controller;
//
//import com.beadweaver.model.BaseCell;
//import com.beadweaver.model.BeadInstance;
//import com.beadweaver.model.CellInstance;
//import com.beadweaver.model.ThreadPath;
//import com.beadweaver.model.Vec2;
//
//import java.util.List;
//import java.util.UUID;
//
//public final class CellFactory {
//
//       private CellFactory() {
//       }
//
//
//       /**
//        Build a BaseCell from a selection of loose beads.
//        Local coords = bead coords minus the centroid of the selection.
//        Hole angles are copied as-is (world == local rotation for v1).
//        */
//       public static BaseCell fromSelection(String name , List<BeadInstance> selection) {
//              BaseCell cell = new BaseCell("cell_" + UUID.randomUUID().toString() , name);
//              if ( selection.isEmpty() ) {
//                     return cell;
//              }
//
//              double cx = 0, cy = 0;
//              for ( BeadInstance b : selection ) {
//                     cx += b.x;
//                     cy += b.y;
//              }
//              cx /= selection.size();
//              cy /= selection.size();
//
//              for ( BeadInstance b : selection ) {
//                     BeadInstance local = new BeadInstance(
//                             "b_" + UUID.randomUUID().toString() ,
//                             b.typeId ,
//                             b.x - cx , b.y - cy
//                     );
//                     local.rotation = b.rotation;
////                     local.holeAngle = b.holeAngle;
//                     cell.beads.add(local);
//              }
//              return cell;
//       }
//
//
//       /** Instances a cell at (worldX, worldY). Returns the CellInstance (beads already in world coords). */
//       public static CellInstance instantiate(BaseCell cell , double worldX , double worldY ,
//               double rotation , boolean mirror , double scale) {
//              CellInstance ci = new CellInstance("ci_" + UUID.randomUUID().toString() , cell.id);
//              ci.anchorX = worldX;
//              ci.anchorY = worldY;
//              ci.rotation = rotation;
//              ci.mirror = mirror;
//              ci.scale = scale;
//              for ( BeadInstance local : cell.beads ) {
//                     BeadInstance w = transformBead(local , worldX , worldY , rotation , mirror , scale);
//                     ci.beads.add(w);
//              }
//              // threads: copy local threads (if any), transform their points
//              for ( ThreadPath lt : cell.threads ) {
//                     ci.threads.add(transformThread(lt , worldX , worldY , rotation , mirror , scale));
//              }
//              return ci;
//       }
//
//
//       private static BeadInstance transformBead(BeadInstance local ,
//               double tx , double ty ,
//               double rot , boolean mirror , double s) {
//              double lx = local.x * (mirror ? -1 : 1) * s;
//              double ly = local.y * s;
//              double cos = Math.cos(rot), sin = Math.sin(rot);
//              double wx = tx + lx * cos - ly * sin;
//              double wy = ty + lx * sin + ly * cos;
//              BeadInstance b = new BeadInstance("b_" + UUID.randomUUID().toString() ,
//                      local.typeId , wx , wy);
//              b.rotation = local.rotation + rot;
//              double hole = mirror ? (Math.PI - local.rotation) : local.rotation;
//              b.rotation = hole + rot;
//              return b;
//       }
//
//
//       private static ThreadPath transformThread(ThreadPath lt ,
//               double tx , double ty ,
//               double rot , boolean mirror , double s) {
//              ThreadPath tp = new ThreadPath("t_" + UUID.randomUUID().toString() , lt.typeId);
//              // We rebuild passes by mapping point/exit through the same transform.
//              for ( ThreadPath.Pass p : lt.passes ) {
//                     Vec2 ep = xf(p.point , tx , ty , rot , mirror , s);
//                     Vec2 ex = xf(p.exit , tx , ty , rot , mirror , s);
//                     // beadId in the cell is local; remap is out-of-scope for v1 threads
//                     // (see "Cell internal threads" note). Keep null so they draw as free.
//                     tp.passes.add(new ThreadPath.Pass(null , ep , ex));
//              }
//              return tp;
//       }
//
//
//       private static Vec2 xf(Vec2 p , double tx , double ty , double rot , boolean mirror , double s) {
//              double lx = p.x * (mirror ? -1 : 1) * s;
//              double ly = p.y * s;
//              double cos = Math.cos(rot), sin = Math.sin(rot);
//              return new Vec2(tx + lx * cos - ly * sin , ty + lx * sin + ly * cos);
//       }
//
//}
