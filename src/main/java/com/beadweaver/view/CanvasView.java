package com.beadweaver.view;

import com.beadweaver.controller.ThreadRouter;
import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.BeadType;
import com.beadweaver.model.Project;
import com.beadweaver.model.ThreadPath;
import com.beadweaver.model.ThreadType;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CanvasView extends Pane {
// add near other fields

       private BeadInstance selectedBead;

       private enum DragMode {
              NONE, MOVE_BEAD, ROTATE_BEAD, ROTATE_HOLE
       }
       private DragMode dragMode = DragMode.NONE;
       private double dragStartAngle;
       private double dragStartBeadRotation;
       private double dragStartHoleAngle;
       private static final double HANDLE_DIST = 26;   // px from bead center to handle
       private static final double HANDLE_R = 6;       // handle radius

       private final Canvas canvas = new Canvas(900 , 700);
       private final Project project;
       private final Map<String , BeadType> typeById = new HashMap<String , BeadType>();
       private final Map<String , ThreadType> threadTypeById = new HashMap<String , ThreadType>();
       private Runnable onChanged;

       // tools / interaction state
       public enum Tool {
              SELECT, DRAW_THREAD, ERASE
       }
       private Tool tool = Tool.SELECT;

       private BeadInstance draggingBead;
       private double dragOffsetX, dragOffsetY;

       private List<Vec2> rawDraw;
       private ThreadPath activeThread;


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

              // drop bead from palette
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
                            BeadType t = typeById.get(db.getString());
                            if ( t != null ) {
                                   BeadInstance b = new BeadInstance("b" + System.nanoTime() ,
                                           db.getString() , e.getX() , e.getY());
                                   project.beads.add(b);
                                   redraw();
                                   fireChanged();
                                   ok = true;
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


       public void setTool(Tool t) {
              this.tool = t;
       }


       public Tool getTool() {
              return tool;
       }


       public void setOnChanged(Runnable r) {
              this.onChanged = r;
       }


       public void setActiveThreadType(String id) {
              /* stored by ThreadTab; read on draw */ }


       private void fireChanged() {
              if ( onChanged != null ) {
                     onChanged.run();
              }
       }


       /** Bead under (x,y), or null. Topmost = last in list. */
       private BeadInstance beadAt(double x , double y) {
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


       private void onPressed(MouseEvent e) {
              if ( e.getButton() != MouseButton.PRIMARY ) {
                     return;
              }

              if ( tool == Tool.SELECT ) {
                     // 1) handle check first (only if a bead is selected)
                     if ( selectedBead != null ) {
                            BeadType t = typeById.get(selectedBead.typeId);
                            if ( t != null ) {
                                   Vec2 beadHandle = beadRotateHandle(selectedBead , t);
                                   Vec2 holeHandle = holeRotateHandle(selectedBead , t);
                                   if ( near(e.getX() , e.getY() , beadHandle , HANDLE_R + 4) ) {
                                          dragMode = DragMode.ROTATE_BEAD;
                                          dragStartAngle = Math.atan2(e.getY() - selectedBead.y , e.getX() - selectedBead.x);
                                          dragStartBeadRotation = selectedBead.rotation;
                                          return;
                                   }
                                   if ( near(e.getX() , e.getY() , holeHandle , HANDLE_R + 4) ) {
                                          dragMode = DragMode.ROTATE_HOLE;
                                          dragStartAngle = Math.atan2(e.getY() - selectedBead.y , e.getX() - selectedBead.x);
                                          dragStartHoleAngle = selectedBead.holeAngle;
                                          return;
                                   }
                            }
                     }

                     // 2) bead under cursor?
                     BeadInstance hit = beadAt(e.getX() , e.getY());
                     if ( hit != null ) {
                            selectedBead = hit;
                            dragMode = DragMode.MOVE_BEAD;
                            dragOffsetX = e.getX() - hit.x;
                            dragOffsetY = e.getY() - hit.y;
                            project.beads.remove(hit);
                            project.beads.add(hit);
                            redraw();
                     } else {
                            selectedBead = null;
                            redraw();
                     }
                     return;
              }

              if ( tool == Tool.DRAW_THREAD ) {
                     rawDraw = new ArrayList<Vec2>();
                     rawDraw.add(new Vec2(e.getX() , e.getY()));
              } else if ( tool == Tool.ERASE ) {
                     eraseAt(e.getX() , e.getY());
              }
       }


       private void onDragged(MouseEvent e) {
              if ( tool == Tool.SELECT && dragMode != DragMode.NONE ) {
                     switch ( dragMode ) {
                            case MOVE_BEAD:
                                   if ( selectedBead != null ) {
                                          selectedBead.x = e.getX() - dragOffsetX;
                                          selectedBead.y = e.getY() - dragOffsetY;
                                          redraw();
                                   }
                                   break;
                            case ROTATE_BEAD:
                                   if ( selectedBead != null ) {
                                          double a = Math.atan2(e.getY() - selectedBead.y , e.getX() - selectedBead.x);
                                          selectedBead.rotation = dragStartBeadRotation + (a - dragStartAngle);
                                          redraw();
                                   }
                                   break;
                            case ROTATE_HOLE:
                                   if ( selectedBead != null ) {
                                          double a = Math.atan2(e.getY() - selectedBead.y , e.getX() - selectedBead.x);
                                          selectedBead.holeAngle = dragStartHoleAngle + (a - dragStartAngle);
                                          redraw();
                                   }
                                   break;
                     }
              } else if ( tool == Tool.DRAW_THREAD && rawDraw != null ) {
                     rawDraw.add(new Vec2(e.getX() , e.getY()));
                     redraw();
              } else if ( tool == Tool.ERASE ) {
                     eraseAt(e.getX() , e.getY());
              }
       }


       private void onReleased(MouseEvent e) {
              if ( tool == Tool.SELECT ) {
                     if ( dragMode == DragMode.MOVE_BEAD || dragMode == DragMode.ROTATE_HOLE ) {
                            rerouteThreadsFor(selectedBead);
                     }
                     dragMode = DragMode.NONE;
                     redraw();
                     fireChanged();
              } else if ( tool == Tool.DRAW_THREAD && rawDraw != null ) {
                     if ( rawDraw.size() >= 2 ) {
                            ThreadPath tp;
                            if ( e.isAltDown() ) {
                                   tp = new ThreadPath("t" + System.nanoTime() , currentThreadTypeId);
                                   tp.rawPoints.addAll(rawDraw);
                                   tp.points.addAll(rawDraw);
                            } else {
                                   tp = ThreadRouter.snap(rawDraw , project.beads , typeById , currentThreadTypeId);
                            }
                            project.threads.add(tp);
                     }
                     rawDraw = null;
                     redraw();
                     fireChanged();
              }
       }
       /** Thread tab sets this when the user picks a thread type. */
       public String currentThreadTypeId = "tt_white";


       private void eraseAt(double x , double y) {
              double tol = 8;
              for ( int i = project.threads.size() - 1 ; i >= 0 ; i-- ) {
                     ThreadPath tp = project.threads.get(i);
                     if ( distToPolyline(tp.points , x , y) <= tol ) {
                            project.threads.remove(i);
                            redraw();
                            fireChanged();
                            return;
                     }
              }
       }


       private static double distToPolyline(List<Vec2> pts , double x , double y) {
              double best = Double.MAX_VALUE;
              for ( int i = 0 ; i < pts.size() - 1 ; i++ ) {
                     double d = distToSeg(x , y , pts.get(i).x , pts.get(i).y ,
                             pts.get(i + 1).x , pts.get(i + 1).y);
                     if ( d < best ) {
                            best = d;
                     }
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
              double cx = ax + t * vx, cy = ay + t * vy;
              return Math.hypot(px - cx , py - cy);
       }


       public void redraw() {
              GraphicsContext g = canvas.getGraphicsContext2D();
              g.setFill(Color.web("#1e1e22"));
              g.fillRect(0 , 0 , canvas.getWidth() , canvas.getHeight());

              // grid
              g.setStroke(Color.web("#2a2a30"));
              g.setLineWidth(1);
              for ( double x = 0 ; x < canvas.getWidth() ; x += 40 ) {
                     g.strokeLine(x , 0 , x , canvas.getHeight());
              }
              for ( double y = 0 ; y < canvas.getHeight() ; y += 40 ) {
                     g.strokeLine(0 , y , canvas.getWidth() , y);
              }

              if ( project.bulbOn ) {
                     // ---- X-RAY: only thread inside holes ----
                     for ( ThreadPath tp : project.threads ) {
                            ThreadType tt = threadTypeById.get(tp.typeId);
                            Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
                            double w = tt != null ? tt.thickness : 2;

                            // faint dashed external connectors
                            g.setStroke(col.deriveColor(0 , 1 , 1 , 0.35));
                            g.setLineWidth(Math.max(1 , w * 0.6));
                            g.setLineDashes(6 , 6);
                            drawPolyline(g , tp.points);

                            // solid in-hole segments
                            g.setLineDashes(null);
                            g.setStroke(col);
                            g.setLineWidth(w + 1.5);
                            for ( ThreadPath.HoleSegment hs : tp.holeSegments ) {
                                   g.strokeLine(hs.entry.x , hs.entry.y , hs.exit.x , hs.exit.y);
                            }
                     }
                     // hole markers (so you can see bead positions)
                     for ( BeadInstance b : project.beads ) {
                            BeadType t = typeById.get(b.typeId);
                            if ( t == null ) {
                                   continue;
                            }
                            g.setFill(Color.rgb(255 , 255 , 255 , 0.10));
                            g.fillOval(b.x - t.size , b.y - t.size , 2 * t.size , 2 * t.size);
                            g.setStroke(Color.rgb(255 , 255 , 255 , 0.25));
                            g.setLineWidth(1);
                            g.strokeOval(b.x - t.size , b.y - t.size , 2 * t.size , 2 * t.size);
                     }
              } else {
                     // ---- NORMAL: beads + full threads ----
                     for ( ThreadPath tp : project.threads ) {
                            ThreadType tt = threadTypeById.get(tp.typeId);
                            Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
                            double w = tt != null ? tt.thickness : 2;
                            g.setStroke(col);
                            g.setLineWidth(w);
                            drawPolyline(g , tp.points);
                     }
                     for ( BeadInstance b : project.beads ) {
                            BeadType t = typeById.get(b.typeId);
                            if ( t == null ) {
                                   continue;
                            }
                            BeadRenderer.draw(g , t , b.x , b.y , b.rotation , b.holeAngle , true);
                     }
                     // selection + handles
                     if ( selectedBead != null && tool == Tool.SELECT ) {
                            BeadType t = typeById.get(selectedBead.typeId);
                            if ( t != null ) {
                                   // selection ring
                                   g.setStroke(Color.web("#ffd54a"));
                                   g.setLineWidth(2);
                                   g.setLineDashes(4 , 4);
                                   g.strokeOval(selectedBead.x - t.size - 6 , selectedBead.y - t.size - 6 ,
                                           2 * t.size + 12 , 2 * t.size + 12);
                                   g.setLineDashes(null);

                                   // hole axis line (full through center)
                                   double hx = Math.cos(selectedBead.holeAngle), hy = Math.sin(selectedBead.holeAngle);
                                   double hl = t.size + HANDLE_DIST;
                                   g.setStroke(Color.web("#4aa3ff"));
                                   g.setLineWidth(1.5);
                                   g.strokeLine(selectedBead.x - hx * t.size , selectedBead.y - hy * t.size ,
                                           selectedBead.x + hx * hl , selectedBead.y + hy * hl);

                                   // bead-rotate handle (top)
                                   Vec2 bh = beadRotateHandle(selectedBead , t);
                                   g.setFill(Color.web("#ffd54a"));
                                   g.fillOval(bh.x - HANDLE_R , bh.y - HANDLE_R , 2 * HANDLE_R , 2 * HANDLE_R);

                                   // hole-rotate handle (along axis)
                                   Vec2 hh = holeRotateHandle(selectedBead , t);
                                   g.setFill(Color.web("#4aa3ff"));
                                   g.fillOval(hh.x - HANDLE_R , hh.y - HANDLE_R , 2 * HANDLE_R , 2 * HANDLE_R);
                            }
                     }
              }

              // live draw preview
              if ( rawDraw != null && rawDraw.size() >= 2 ) {
                     ThreadType tt = threadTypeById.get(currentThreadTypeId);
                     Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
                     g.setStroke(col.deriveColor(0 , 1 , 1 , 0.7));
                     g.setLineWidth(tt != null ? tt.thickness : 2);
                     g.setLineDashes(4 , 4);
                     drawPolyline(g , rawDraw);
                     g.setLineDashes(null);
              }
       }


       private static void drawPolyline(GraphicsContext g , List<Vec2> pts) {
              if ( pts.size() < 2 ) {
                     return;
              }
              g.setLineCap(StrokeLineCap.ROUND);
              g.setLineJoin(StrokeLineJoin.ROUND);
              g.beginPath();
              g.moveTo(pts.get(0).x , pts.get(0).y);
              for ( int i = 1 ; i < pts.size() ; i++ ) {
                     g.lineTo(pts.get(i).x , pts.get(i).y);
              }
              g.stroke();
       }


       /** Re-route every thread that passes through the given bead. */
       private void rerouteThreadsFor(BeadInstance bead) {
              if ( bead == null ) {
                     return;
              }
              for ( ThreadPath tp : project.threads ) {
                     if ( tp.beadIds.contains(bead.id) ) {
                            ThreadRouter.reroute(tp , project.beads , typeById);
                     }
              }
       }


       private static boolean near(double x , double y , Vec2 p , double r) {
              return Math.hypot(x - p.x , y - p.y) <= r;
       }


       /** Top handle — rotates the bead body. */
       private Vec2 beadRotateHandle(BeadInstance b , BeadType t) {
              double a = b.rotation - Math.PI / 2; // above the bead
              return new Vec2(b.x + Math.cos(a) * (t.size + HANDLE_DIST) ,
                      b.y + Math.sin(a) * (t.size + HANDLE_DIST));
       }


       /** Right handle — rotates the hole axis. */
       private Vec2 holeRotateHandle(BeadInstance b , BeadType t) {
              double a = b.holeAngle; // along the hole axis
              return new Vec2(b.x + Math.cos(a) * (t.size + HANDLE_DIST) ,
                      b.y + Math.sin(a) * (t.size + HANDLE_DIST));
       }

}
