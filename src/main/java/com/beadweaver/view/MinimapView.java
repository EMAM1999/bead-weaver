package com.beadweaver.view;

import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.BeadType;
import com.beadweaver.model.Project;
import com.beadweaver.model.ThreadPath;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

import java.util.HashMap;
import java.util.Map;

public class MinimapView extends Pane {

       private final Canvas canvas = new Canvas(180 , 140);
       private final Project project;
       private final CanvasView main;
       private final Map<String , BeadType> typeById = new HashMap<String , BeadType>();

       private double minWX, minWY, worldW, worldH; // last world bounds
       private double scale, offsetX, offsetY;


       public MinimapView(Project project , CanvasView main) {
              this.project = project;
              this.main = main;
              for ( BeadType t : project.beadTypes ) {
                     typeById.put(t.id , t);
              }

              getChildren().add(canvas);
              setStyle("-fx-background-color: #16161a; -fx-border-color: #3a3a46;");
              setPrefSize(180 , 140);
              setMinSize(180 , 140);
              setMaxSize(180 , 140);

              // click the minimap to jump the main view there
              canvas.setOnMouseClicked(e -> {
                     double wx = minWX + (e.getX() - offsetX) / scale;
                     double wy = minWY + (e.getY() - offsetY) / scale;
                     main.centerOnWorld(wx , wy);
              });
       }


       public void refresh() {
              GraphicsContext g = canvas.getGraphicsContext2D();
              double W = canvas.getWidth(), H = canvas.getHeight();
              g.setFill(Color.web("#16161a"));
              g.fillRect(0 , 0 , W , H);

              // 1. world bounding box of all beads (fallback to main viewport)
              double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
              double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
              boolean any = false;
              for ( BeadInstance b : project.beads ) {
                     BeadType t = typeById.get(b.typeId);
                     if ( t == null ) {
                            continue;
                     }
                     minX = Math.min(minX , b.x - t.size);
                     minY = Math.min(minY , b.y - t.size);
                     maxX = Math.max(maxX , b.x + t.size);
                     maxY = Math.max(maxY , b.y + t.size);
                     any = true;
              }
              if ( !any ) {
                     double[] vp = main.viewportWorld();
                     minX = vp[0];
                     minY = vp[1];
                     maxX = vp[2];
                     maxY = vp[3];
              }
              // include current viewport in bounds so the yellow frame is always visible
              double[] vp = main.viewportWorld();
              minX = Math.min(minX , vp[0]);
              minY = Math.min(minY , vp[1]);
              maxX = Math.max(maxX , vp[2]);
              maxY = Math.max(maxY , vp[3]);

              // padding
              double padW = (maxX - minX) * 0.1 + 20;
              double padH = (maxY - minY) * 0.1 + 20;
              minX -= padW;
              minY -= padH;
              maxX += padW;
              maxY += padH;

              worldW = maxX - minX;
              worldH = maxY - minY;
              minWX = minX;
              minWY = minY;
              scale = Math.min(W / worldW , H / worldH);
              offsetX = (W - worldW * scale) / 2;
              offsetY = (H - worldH * scale) / 2;

              // 2. beads as dots
              g.setFill(Color.web("#cfcfe0"));
              for ( BeadInstance b : project.beads ) {
                     BeadType t = typeById.get(b.typeId);
                     if ( t == null ) {
                            continue;
                     }
                     double x = offsetX + (b.x - minX) * scale;
                     double y = offsetY + (b.y - minY) * scale;
                     double r = Math.max(1.5 , t.size * scale);
                     g.fillOval(x - r , y - r , 2 * r , 2 * r);
              }

              // 3. threads as thin lines
              g.setStroke(Color.web("#7a7a8a"));
              g.setLineWidth(1);
 for ( ThreadPath tp : project.threads ) {
                     double prevX = 0, prevY = 0;
                     boolean has = false;
                     for ( ThreadPath.Pass p : tp.passes ) {
                            double x = offsetX + (p.point.x - minX) * scale;
                            double y = offsetY + (p.point.y - minY) * scale;
                            if ( has ) {
                                   g.strokeLine(prevX , prevY , x , y);
                            }
                            prevX = x;
                            prevY = y;
                            has = true;
                     }
              }

              // 4. yellow viewport frame
              double vx1 = offsetX + (vp[0] - minX) * scale;
              double vy1 = offsetY + (vp[1] - minY) * scale;
              double vx2 = offsetX + (vp[2] - minX) * scale;
              double vy2 = offsetY + (vp[3] - minY) * scale;
              g.setStroke(Color.web("#ffd54a"));
              g.setLineWidth(2);
              g.strokeRect(vx1 , vy1 , vx2 - vx1 , vy2 - vy1);
       }

}
