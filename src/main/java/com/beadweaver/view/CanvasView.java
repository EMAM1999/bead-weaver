package com.beadweaver.view;

import com.beadweaver.controller.CellTiler;
import com.beadweaver.controller.ThreadRouter;
import com.beadweaver.model.BaseCell;
import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.BeadType;
import com.beadweaver.model.CellInstance;
import com.beadweaver.model.Project;
import com.beadweaver.model.ThreadPath;
import com.beadweaver.model.ThreadType;
import com.beadweaver.model.TilingRule;
import com.beadweaver.model.Vec2;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CanvasView extends Pane {

       private final java.util.List<BeadInstance> multiSelected = new java.util.ArrayList<BeadInstance>();
       private javafx.scene.control.Label toast; // optional — simplest is a timed Label on the Pane
       private final Canvas canvas = new Canvas(900 , 700);
       private final Project project;
       private final Map<String , BeadType> typeById = new HashMap<>();
       private final Map<String , ThreadType> threadTypeById = new HashMap<>();
       private Runnable onChanged;
// multi-select support
       private final java.util.Set<String> multiSelect = new java.util.HashSet<>();

// in Select-tool press: shift-click toggles membership
       public enum Tool {
              SELECT, THREAD, ERASE
       }

       private Tool tool = Tool.SELECT;

       // selection / drag (bead move + rotate, as in M3)
       private BeadInstance selectedBead;

       private enum DragMode {
              NONE, MOVE_BEAD, ROTATE_BEAD
       }

       private DragMode dragMode = DragMode.NONE;
       private double dragOffsetX, dragOffsetY;
       private double dragStartAngle, dragStartBeadRotation, dragStartHoleAngle;
       private static final double HANDLE_DIST = 26;
       private static final double HANDLE_R = 6;

       // threading state
       private ThreadPath activeThread; // the one being built by clicks
       private String currentThreadTypeId = "tt_white";

       // track mode
       private boolean trackOn = false;
       private int trackPass = 0; // which pass index of which thread is "current"
       private ThreadPath trackThread;


       public CanvasView(Project project) {
              this.project = project;
              indexTypes();

              getChildren().add(canvas);
              setPrefSize(900 , 700);
              setStyle("-fx-background-color: #1e1e22;");

              widthProperty().addListener((o , a , b) -> {
                     canvas.setWidth(b.doubleValue());
                     redraw();
              });
              heightProperty().addListener((o , a , b) -> {
                     canvas.setHeight(b.doubleValue());
                     redraw();
              });

              // palette drop (unchanged)
              setOnDragOver((DragEvent e) -> {
                     if ( e.getDragboard().hasString() ) {
                            e.acceptTransferModes(TransferMode.COPY);
                     }
                     e.consume();
              });
              setOnDragDropped((DragEvent e) -> {
                     Dragboard db = e.getDragboard();
                     boolean ok = false;
                     if ( db.hasString() ) {
                            String payload = db.getString();
                            if ( payload.startsWith("bead:") ) {
                                   String typeId = payload.substring("bead:".length());
                                   BeadType t = typeById.get(typeId);
                                   if ( t != null ) {
                                          project.beads.add(new BeadInstance("b" + System.nanoTime() ,
                                                  typeId , e.getX() , e.getY()));
                                          ok = true;
                                   }
                            } else if ( payload.startsWith("cell:") ) {
                                   String cellId = payload.substring("cell:".length());
                                   BaseCell cell = findCell(cellId);
                                   if ( cell != null ) {
                                          CellInstance ci = CellTiler.instantiate(cell , e.getX() , e.getY());
                                          project.cellInstances.add(ci);
                                          flattenInstanceIntoProject(ci);
                                          ok = true;
                                   }
                            }
                            if ( ok ) {
                                   redraw();
                                   fireChanged();
                            }
                     }
                     e.setDropCompleted(ok);
                     e.consume();
              });

              setOnMousePressed(this::onPressed);
              setOnMouseDragged(this::onDragged);
              setOnMouseReleased(this::onReleased);

              redraw();
       }


       public void placeTiledCell(BaseCell cell , TilingRule rule , double originX , double originY) {
              List<CellInstance> list = CellTiler.tile(cell , rule , originX , originY);
              project.cellInstances.addAll(list);
              for ( CellInstance ci : list ) {
                     flattenInstanceIntoProject(ci);
              }
              redraw();
              fireChanged();
       }


       private BaseCell findCell(String id) {
              for ( BaseCell c : project.cells ) {
                     if ( c.id.equals(id) ) {
                            return c;
                     }
              }
              return null;
       }


       /**
        An instance stores its own bead copies, but we render from the project's
        flat bead list so hit-testing, threading, and selection all keep working.
        This copies the instance's beads + thread into the project.
        */
       private void flattenInstanceIntoProject(CellInstance ci) {
              project.beads.addAll(ci.beads);
              if ( ci.internalThread != null ) {
                     project.threads.add(ci.internalThread);
              }
       }


       private void indexTypes() {
              typeById.clear();
              for ( BeadType t : project.beadTypes ) {
                     typeById.put(t.id , t);
              }
              threadTypeById.clear();
              for ( ThreadType t : project.threadTypes ) {
                     threadTypeById.put(t.id , t);
              }
       }


       // ---- public API used by sidebar ----
       public void setTool(Tool t) {
              this.tool = t;
              redraw();
       }


       public Tool getTool() {
              return tool;
       }


       public void setOnChanged(Runnable r) {
              this.onChanged = r;
       }


       public void setThreadType(String id) {
              this.currentThreadTypeId = id;
       }


       private void fireChanged() {
              if ( onChanged != null ) {
                     onChanged.run();
              }
       }


       public void startNewThread() {
              finishThread(); // commit any in-progress thread (kept in project)
              this.tool = Tool.THREAD;
              this.activeThread = new ThreadPath("t" + System.nanoTime() , currentThreadTypeId);
              this.project.threads.add(activeThread); // saved immediately
              fireChanged();
              redraw();
       }


       public void finishThread() {
              if ( activeThread != null && activeThread.passes.isEmpty() ) {
                     project.threads.remove(activeThread); // drop empty threads
              }
              activeThread = null;
              fireChanged();
              redraw();
       }


       /** Resume editing an existing thread (e.g. from a list in the sidebar). */
       public void resumeThread(ThreadPath tp) {
              this.tool = Tool.THREAD;
              this.activeThread = tp;
              redraw();
       }


       public void setTrackMode(boolean on) {
              this.trackOn = on;
              if ( on ) {
                     this.trackThread = project.threads.isEmpty() ? null : project.threads.get(0);
                     this.trackPass = 0;
              }
              redraw();
       }


       public boolean isTrackMode() {
              return trackOn;
       }


       // ---- hit testing ----
       private BeadInstance beadAt(double x , double y) {
              // cell-instance beads first (they're above loose beads)
              for ( int ci = project.cellInstances.size() - 1 ; ci >= 0 ; ci-- ) {
                     java.util.List<BeadInstance> list = project.cellInstances.get(ci).beads;
                     for ( int i = list.size() - 1 ; i >= 0 ; i-- ) {
                            BeadInstance b = list.get(i);
                            BeadType t = typeById.get(b.typeId);
                            if ( t == null ) {
                                   continue;
                            }
                            double dx = x - b.x, dy = y - b.y;
                            if ( dx * dx + dy * dy <= t.size * t.size ) {
                                   return b;
                            }
                     }
              }
              for ( int i = project.beads.size() - 1 ; i >= 0 ; i-- ) {
                     BeadInstance b = project.beads.get(i);
                     BeadType t = typeById.get(b.typeId);
                     if ( t == null ) {
                            continue;
                     }
                     double dx = x - b.x, dy = y - b.y;
                     if ( dx * dx + dy * dy <= t.size * t.size ) {
                            return b;
                     }
              }
              return null;
       }


       // ---- mouse ----
       private void onPressed(MouseEvent e) {
              if ( trackOn ) {
                     if ( e.getButton() == MouseButton.PRIMARY ) {
                            trackClick(e.getX() , e.getY());
                     }
                     return;
              }
              if ( e.getButton() == MouseButton.SECONDARY ) {
                     if ( tool == Tool.THREAD && activeThread != null ) {
                            finishThread();
                     }
                     return;
              }
              if ( e.getButton() != MouseButton.PRIMARY ) {
                     return;
              }

              if ( tool == Tool.SELECT ) {
                     if ( selectedBead != null ) {
                            BeadType t = typeById.get(selectedBead.typeId);
                            if ( t != null ) {
                                   // Vec2 bh = beadRotateHandle(selectedBead , t);
                                   // if ( near(e.getX() , e.getY() , bh , HANDLE_R + 4) ) {
                                   //        dragMode = DragMode.ROTATE_BEAD;
                                   //        dragStartAngle = Math.atan2(e.getY() - selectedBead.y ,
                                   //                e.getX() - selectedBead.x);
                                   //        dragStartBeadRotation = selectedBead.rotation;
                                   //        return;
                                   // }
                                   Vec2 hh = holeRotateHandle(selectedBead , t);
                                   if ( near(e.getX() , e.getY() , hh , HANDLE_R + 4) ) {
                                          dragMode = DragMode.ROTATE_BEAD;
                                          dragStartAngle = Math.atan2(e.getY() - selectedBead.y ,
                                                  e.getX() - selectedBead.x);
                                          dragStartBeadRotation = selectedBead.rotation;
                                          return;
                                   }
                            }
                     }
                     BeadInstance hit = beadAt(e.getX() , e.getY());
                     if ( hit != null ) {
                            if ( e.isShiftDown() ) {
                                   if ( multiSelected.contains(hit) ) {
                                          multiSelected.remove(hit);
                                   } else {
                                          multiSelected.add(hit);
                                   }
                                   selectedBead = hit;
                                   redraw();
                                   return;
                            }
                            // normal single select — clear multi
                            multiSelected.clear();
                            selectedBead = hit;
                            dragMode = DragMode.MOVE_BEAD;
                            dragOffsetX = e.getX() - hit.x;
                            dragOffsetY = e.getY() - hit.y;
                            project.beads.remove(hit);
                            project.beads.add(hit);
                            redraw();
                     } else if ( !e.isShiftDown() ) {
                            selectedBead = null;
                            multiSelected.clear();
                            redraw();
                     }
                     return;
              }

              if ( tool == Tool.THREAD ) {
                     if ( activeThread == null ) {
                            startNewThread();
                     }
                     appendPass(e.getX() , e.getY() , e.isAltDown());
                     redraw();
                     return;
              }

              if ( tool == Tool.ERASE ) {
                     eraseAt(e.getX() , e.getY());
              }
       }


       public java.util.List<BeadInstance> getSelectedBeads() {
              if ( !multiSelected.isEmpty() ) {
                     return new java.util.ArrayList<BeadInstance>(multiSelected);
              }
              if ( selectedBead != null ) {
                     java.util.List<BeadInstance> one = new java.util.ArrayList<BeadInstance>();
                     one.add(selectedBead);
                     return one;
              }
              return new java.util.ArrayList<BeadInstance>();
       }


       public void clearMultiSelect() {
              multiSelected.clear();
              redraw();
       }


       public void showToast(String msg) {
              if ( toast == null ) {
                     toast = new javafx.scene.control.Label();
                     toast.setStyle("-fx-background-color: rgba(0,0,0,0.75); -fx-text-fill: white; "
                             + "-fx-padding: 6 10; -fx-background-radius: 6;");
                     getChildren().add(toast);
              }
              toast.setText(msg);
              toast.setVisible(true);
              final long token = System.nanoTime();
              final javafx.animation.PauseTransition pt
                      = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(2));
              pt.setOnFinished(ev -> toast.setVisible(false));
              pt.play();
       }


       private void bringToFront(BeadInstance hit) {
              if ( project.beads.remove(hit) ) {
                     project.beads.add(hit);
                     return;
              }
              for ( CellInstance ci : project.cellInstances ) {
                     if ( ci.beads.remove(hit) ) {
                            ci.beads.add(hit);
                            return;
                     }
              }
       }


       /**
        A click during threading: append a bead pass if on a bead, else a free
        waypoint.
        */
       private void appendPass(double x , double y , boolean altDown) {
              ThreadPath.Pass prev = activeThread.passes.isEmpty()
                      ? null
                      : activeThread.passes.get(activeThread.passes.size() - 1);
              Vec2 from = prev == null ? null : prev.exit;

              BeadInstance b = beadAt(x , y);
              if ( b != null ) {
                     BeadType t = typeById.get(b.typeId);
                     activeThread.passes.add(ThreadRouter.passThrough(b , t , from));
              } else if ( altDown ) {
                     Vec2 p = new Vec2(x , y);
                     activeThread.passes.add(new ThreadPath.Pass(null , p , p));
              }
              // else: ignore empty-space click
       }


       private void onDragged(MouseEvent e) {
              if ( trackOn ) {
                     return;
              }
              if ( tool == Tool.SELECT && dragMode != DragMode.NONE ) {
                     if ( selectedBead == null ) {
                            return;
                     }
                     switch ( dragMode ) {
                            case MOVE_BEAD:
                                   selectedBead.x = e.getX() - dragOffsetX;
                                   selectedBead.y = e.getY() - dragOffsetY;
                                   redraw();
                                   break;
                            case ROTATE_BEAD: {
                                   double a = Math.atan2(e.getY() - selectedBead.y , e.getX() - selectedBead.x);
                                   double delta = a - dragStartAngle;
                                   selectedBead.rotation = dragStartBeadRotation + delta;
//                                   selectedBead.holeAngle = dragStartHoleAngle + delta; // hole rotates WITH the bead
                                   redraw();
                                   break;
                            }
//                            case ROTATE_HOLE: {
//                            double a = Math.atan2(e.getY() - selectedBead.y, e.getX() - selectedBead.x);
//                            selectedBead.holeAngle = dragStartHoleAngle + (a - dragStartAngle);
//                            redraw();
//                            break;
//                            }
                     }
              } else if ( tool == Tool.ERASE ) {
                     eraseAt(e.getX() , e.getY());
              }
       }


       private void onReleased(MouseEvent e) {
              if ( trackOn ) {
                     return;
              }
              if ( tool == Tool.SELECT ) {
                     if ( dragMode == DragMode.MOVE_BEAD || dragMode == DragMode.ROTATE_BEAD ) {
                            rebuildBeadPasses(selectedBead);
                     }
                     dragMode = DragMode.NONE;
                     redraw();
                     fireChanged();
              }
       }


       /**
        When a bead moves or its hole rotates, update any pass that points to it:
        recompute entry/exit sides (keeping direction relative to neighbours).
        Recomputes from the *previous pass exit* so the entry side stays consistent.
        */
       private void rebuildBeadPasses(BeadInstance bead) {
              if ( bead == null ) {
                     return;
              }
              BeadType t = typeById.get(bead.typeId);
              if ( t == null ) {
                     return;
              }
              for ( ThreadPath tp : project.threads ) {
                     for ( int i = 0 ; i < tp.passes.size() ; i++ ) {
                            ThreadPath.Pass p = tp.passes.get(i);
                            if ( p.beadId == null || !p.beadId.equals(bead.id) ) {
                                   continue;
                            }

                            // find nearest previous BEAD pass (skip free waypoints)
                            Vec2 ref = null;
                            for ( int j = i - 1 ; j >= 0 ; j-- ) {
                                   ThreadPath.Pass q = tp.passes.get(j);
                                   if ( q.isBead() ) {
                                          ref = q.exit;
                                          break;
                                   }
                            }
                            // fallback: nearest next bead's entry
                            if ( ref == null ) {
                                   for ( int j = i + 1 ; j < tp.passes.size() ; j++ ) {
                                          ThreadPath.Pass q = tp.passes.get(j);
                                          if ( q.isBead() ) {
                                                 ref = q.point;
                                                 break;
                                          }
                                   }
                            }
                            ThreadPath.Pass fresh = ThreadRouter.passThrough(bead , t , ref);
                            p.point = fresh.point;
                            p.exit = fresh.exit;
                     }
              }
       }


       private void eraseAt(double x , double y) {
              double tol = 10;
              for ( int i = project.threads.size() - 1 ; i >= 0 ; i-- ) {
                     ThreadPath tp = project.threads.get(i);
                     if ( distToThread(tp , x , y) <= tol ) {
                            project.threads.remove(i);
                            redraw();
                            fireChanged();
                            return;
                     }
              }
       }


       private static double distToThread(ThreadPath tp , double x , double y) {
              double best = Double.MAX_VALUE;
              Vec2 cursor = null;
              for ( ThreadPath.Pass p : tp.passes ) {
                     if ( cursor != null ) {
                            best = Math.min(best , distToSeg(x , y , cursor.x , cursor.y , p.point.x , p.point.y));
                     }
                     // in-hole segment
                     best = Math.min(best , distToSeg(x , y , p.point.x , p.point.y , p.exit.x , p.exit.y));
                     cursor = p.exit;
              }
              return best;
       }


       private static double distToSeg(double px , double py , double ax , double ay ,
               double bx , double by) {
              double vx = bx - ax, vy = by - ay;
              double wx = px - ax, wy = py - ay;
              double L2 = vx * vx + vy * vy;
              if ( L2 == 0 ) {
                     return Math.hypot(px - ax , py - ay);
              }
              double t = Math.max(0 , Math.min(1 , (wx * vx + wy * vy) / L2));
              return Math.hypot(px - (ax + t * vx) , py - (ay + t * vy));
       }


       private static boolean near(double x , double y , Vec2 p , double r) {
              return Math.hypot(x - p.x , y - p.y) <= r;
       }


       private Vec2 beadRotateHandle(BeadInstance b , BeadType t) {
              double a = b.rotation - Math.PI / 2;
              return new Vec2(b.x + Math.cos(a) * (t.size + HANDLE_DIST) ,
                      b.y + Math.sin(a) * (t.size + HANDLE_DIST));
       }


       private Vec2 holeRotateHandle(BeadInstance b , BeadType t) {
              double a = b.rotation;
              return new Vec2(b.x + Math.cos(a) * (t.size + HANDLE_DIST) ,
                      b.y + Math.sin(a) * (t.size + HANDLE_DIST));
       }


       // ---- TRACK mode click: select a pass ----
       private void trackClick(double x , double y) {
              if ( trackThread == null ) {
                     return;
              }
              // click on a pass badge?
              for ( int i = 0 ; i < trackThread.passes.size() ; i++ ) {
                     ThreadPath.Pass p = trackThread.passes.get(i);
                     if ( Math.hypot(x - p.point.x , y - p.point.y) <= 14 ) {
                            trackPass = i;
                            redraw();
                            return;
                     }
              }
              // click on a bead -> jump to nearest pass of that bead
              BeadInstance b = beadAt(x , y);
              if ( b != null ) {
                     int bestI = -1;
                     double bestD = Double.MAX_VALUE;
                     for ( int i = 0 ; i < trackThread.passes.size() ; i++ ) {
                            ThreadPath.Pass p = trackThread.passes.get(i);
                            if ( b.id.equals(p.beadId) ) {
                                   double d = Math.hypot(x - b.x , y - b.y);
                                   if ( d < bestD ) {
                                          bestD = d;
                                          bestI = i;
                                   }
                            }
                     }
                     if ( bestI >= 0 ) {
                            trackPass = bestI;
                            redraw();
                     }
              }
       }


       // ---- rendering ----
       public void redraw() {
              GraphicsContext g = canvas.getGraphicsContext2D();
              g.setFill(Color.web("#1e1e22"));
              g.fillRect(0 , 0 , canvas.getWidth() , canvas.getHeight());

              g.setStroke(Color.web("#2a2a30"));
              g.setLineWidth(1);
              for ( double x = 0 ; x < canvas.getWidth() ; x += 40 ) {
                     g.strokeLine(x , 0 , x , canvas.getHeight());
              }
              for ( double y = 0 ; y < canvas.getHeight() ; y += 40 ) {
                     g.strokeLine(0 , y , canvas.getWidth() , y);
              }

              if ( trackOn ) {
                     drawTrackMode(g);
                     return;
              }

              if ( project.bulbOn ) {
                     // bead silhouettes (so you can see where beads are)
                     for ( BeadInstance b : project.beads ) {
                            BeadType t = typeById.get(b.typeId);
                            if ( t == null ) {
                                   continue;
                            }
                            g.setFill(Color.rgb(255 , 255 , 255 , 0.06));
                            g.fillOval(b.x - t.size , b.y - t.size , 2 * t.size , 2 * t.size);
                            g.setStroke(Color.rgb(255 , 255 , 255 , 0.22));
                            g.setLineWidth(1);
                            g.strokeOval(b.x - t.size , b.y - t.size , 2 * t.size , 2 * t.size);
                     }
                     for ( CellInstance ci : project.cellInstances ) {
                            // draw instance's internal threads first (under its beads)
                            for ( ThreadPath tp : project.threads ) {
                                   drawThread(g , tp , false);
                            }
                            for ( BeadInstance b : ci.beads ) {
                                   BeadType t = typeById.get(b.typeId);
                                   if ( t == null ) {
                                          continue;
                                   }
                                   BeadRenderer.draw(g , t , b.x , b.y , b.rotation , true);
                            }
                     }

                     // thread: ONLY the in-hole segments, thick + bright
                     project.threads.forEach((tp) -> {
                            ThreadType tt = threadTypeById.get(tp.typeId);
                            Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
                            double w = tt != null ? tt.thickness : 2;
                            g.setStroke(col);
                            g.setLineWidth(w + 3);
                            g.setLineCap(StrokeLineCap.ROUND);
                            tp.passes.stream().filter((p) -> !(!p.isBead())).map((p) -> {
                                   g.strokeLine(p.point.x , p.point.y , p.exit.x , p.exit.y);
                                   return p;
                            }).map((p) -> {
                                   // endpoint dots so the segment is visible even for tiny holes
                                   g.setFill(col);
                                   g.fillOval(p.point.x - 3 , p.point.y - 3 , 6 , 6);
                                   return p;
                            }).forEachOrdered((p) -> {
                                   g.fillOval(p.exit.x - 3 , p.exit.y - 3 , 6 , 6);
                            });
                     });
                     return;
              }

              // normal: threads first, then beads
              for ( ThreadPath tp : project.threads ) {
                     drawThread(g , tp , false);
              }

              for ( BeadInstance b : project.beads ) {
                     BeadType t = typeById.get(b.typeId);
                     if ( t == null ) {
                            continue;
                     }
                     BeadRenderer.draw(g , t , b.x , b.y , b.rotation , true);
              }
              for ( CellInstance ci : project.cellInstances ) {
                     // draw instance's internal threads first (under its beads)
                     for ( ThreadPath tp : project.threads ) {
                            drawThread(g , tp , false);
                     }
                     for ( BeadInstance b : ci.beads ) {
                            BeadType t = typeById.get(b.typeId);
                            if ( t == null ) {
                                   continue;
                            }
                            BeadRenderer.draw(g , t , b.x , b.y , b.rotation , true);
                     }
              }
              // selection + handles (Select tool)
              if ( selectedBead != null && tool == Tool.SELECT ) {
                     drawHandles(g , selectedBead);
              }
              for ( BeadInstance b : multiSelected ) {
                     BeadType t = typeById.get(b.typeId);
                     if ( t == null ) {
                            continue;
                     }
                     g.setStroke(Color.web("#2ecc71"));
                     g.setLineWidth(2);
                     g.strokeOval(b.x - t.size - 4 , b.y - t.size - 4 , 2 * t.size + 8 , 2 * t.size + 8);
              }
       }


       private void drawThread(GraphicsContext g , ThreadPath tp , boolean highlight) {
              ThreadType tt = threadTypeById.get(tp.typeId);
              Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
              double w = tt != null ? tt.thickness : 2;
              g.setStroke(col);
              g.setLineWidth(highlight ? w + 1 : w);
              g.setLineCap(StrokeLineCap.ROUND);
              g.setLineJoin(StrokeLineJoin.ROUND);

              Vec2 cursor = null;
              for ( ThreadPath.Pass p : tp.passes ) {
                     if ( cursor != null ) {
                            g.strokeLine(cursor.x , cursor.y , p.point.x , p.point.y); // external
                     }
                     if ( p.isBead() ) {
                            g.strokeLine(p.point.x , p.point.y , p.exit.x , p.exit.y); // in-hole
                     }
                     cursor = p.exit;
              }
       }


       private void drawHandles(GraphicsContext g , BeadInstance b) {
              BeadType t = typeById.get(b.typeId);
              if ( t == null ) {
                     return;
              }
              g.setStroke(Color.web("#ffd54a"));
              g.setLineWidth(2);
              g.setLineDashes(4 , 4);
              g.strokeOval(b.x - t.size - 6 , b.y - t.size - 6 , 2 * t.size + 12 , 2 * t.size + 12);
              g.setLineDashes(null);

              // hole axis indicator (read-only, no handle)
              double hx = Math.cos(b.rotation), hy = Math.sin(b.rotation);
              double hl = t.size + HANDLE_DIST;
              g.setStroke(Color.web("#4aa3ff"));
              g.setLineWidth(1.5);
              g.strokeLine(b.x - hx * t.size , b.y - hy * t.size , b.x + hx * hl , b.y + hy * hl);

              // // hole-rotate handle (top)
              Vec2 hh = holeRotateHandle(b , t);
              g.setFill(Color.web("#4aa3ff"));
              g.fillOval(hh.x - HANDLE_R , hh.y - HANDLE_R , 2 * HANDLE_R , 2 * HANDLE_R);

              // // bead-rotate handle (top)
              // Vec2 bh = beadRotateHandle(b, t);
              // g.setFill(Color.web("#ffd54a"));
              // g.fillOval(bh.x - HANDLE_R, bh.y - HANDLE_R, 2 * HANDLE_R, 2 * HANDLE_R);
       }


       // ---- TRACK: only the selected pass->next segment is solid; numbered badges
       // ----
       private void drawTrackMode(GraphicsContext g) {
              // faint bead silhouettes so you know where beads are
              for ( BeadInstance b : project.beads ) {
                     BeadType t = typeById.get(b.typeId);
                     if ( t == null ) {
                            continue;
                     }
                     g.setStroke(Color.rgb(255 , 255 , 255 , 0.18));
                     g.setLineWidth(1);
                     g.strokeOval(b.x - t.size , b.y - t.size , 2 * t.size , 2 * t.size);
              }

              if ( trackThread == null || trackThread.passes.isEmpty() ) {
                     drawText(g , "No thread. Draw one first." , 24 , 32 , Color.web("#9a9aae"));
                     return;
              }

              ThreadType tt = threadTypeById.get(trackThread.typeId);
              Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
              double w = tt != null ? tt.thickness : 2;

              // start marker
              ThreadPath.Pass start = trackThread.passes.get(0);
              g.setFill(Color.web("#2ecc71"));
              g.fillOval(start.point.x - 6 , start.point.y - 6 , 12 , 12);
              drawText(g , "START" , start.point.x + 10 , start.point.y - 8 , Color.web("#2ecc71"));

              // current pass and next pass
              int cur = Math.max(0 , Math.min(trackPass , trackThread.passes.size() - 1));
              int nxt = Math.min(cur + 1 , trackThread.passes.size() - 1);

              ThreadPath.Pass cp = trackThread.passes.get(cur);
              ThreadPath.Pass np = trackThread.passes.get(nxt);

              // solid ONLY between current pass exit and next pass entry,
              // plus the in-hole segment of the next pass so you see it go through.
              g.setStroke(col);
              g.setLineWidth(w + 1.5);
              g.setLineCap(StrokeLineCap.ROUND);
              g.strokeLine(cp.exit.x , cp.exit.y , np.point.x , np.point.y);
              if ( np.isBead() ) {
                     g.strokeLine(np.point.x , np.point.y , np.exit.x , np.exit.y);
              }

              // numbered badges for ALL passes (order = thread order)
              for ( int i = 0 ; i < trackThread.passes.size() ; i++ ) {
                     ThreadPath.Pass p = trackThread.passes.get(i);
                     Color bg;
                     if ( i == cur ) {
                            bg = Color.web("#ffd54a"); // current
                     } else if ( i == nxt ) {
                            bg = Color.web("#4aa3ff"); // next
                     } else {
                            bg = Color.rgb(255 , 255 , 255 , 0.22);
                     }
                     g.setFill(bg);
                     g.fillOval(p.point.x - 10 , p.point.y - 10 , 20 , 20);
                     g.setFill(Color.web("#1e1e22"));
                     drawTextCentered(g , String.valueOf(i + 1) , p.point.x , p.point.y , 12 , FontWeight.BOLD);
              }

              // prev/next hint near the current pass
              drawText(g , "pass " + (cur + 1) + " -> " + (nxt + 1) ,
                      cp.point.x + 14 , cp.point.y + 18 , Color.web("#ffd54a"));
       }


       private static void drawText(GraphicsContext g , String s , double x , double y , Color c) {
              g.setFill(c);
              g.setFont(Font.font("Segoe UI" , FontWeight.NORMAL , 12));
              g.fillText(s , x , y);
       }


       private static void drawTextCentered(GraphicsContext g , String s , double cx , double cy ,
               double size , FontWeight weight) {
              g.setFont(Font.font("Segoe UI" , weight , size));
              double w = s.length() * size * 0.6;
              g.fillText(s , cx - w / 2 , cy + size * 0.35);
       }

}
