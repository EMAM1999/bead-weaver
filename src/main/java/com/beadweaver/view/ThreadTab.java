package com.beadweaver.view;

import com.beadweaver.model.Project;
import com.beadweaver.model.ThreadType;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class ThreadTab extends VBox {

       private final Project project;
       private final CanvasView canvas;


       public ThreadTab(Project project , CanvasView canvas) {
              this.project = project;
              this.canvas = canvas;
              setSpacing(10);
              setPadding(new Insets(10));

              Label typeLabel = new Label("Thread type");
              typeLabel.getStyleClass().add("section-label");
              getChildren().add(typeLabel);

              VBox typeList = new VBox(6);
              ToggleGroup tg = new ToggleGroup();
              for ( final ThreadType t : project.threadTypes ) {
                     ToggleButton btn = new ToggleButton();
                     Circle dot = new Circle(7 , Color.web(t.color));
                     dot.setStroke(Color.web("#888"));
                     Label name = new Label(t.color + "  (" + t.thickness + "px)");
                     name.getStyleClass().add("thread-label");
                     btn.setGraphic(new HBox(8 , dot , name));
                     btn.setToggleGroup(tg);
                     btn.setMaxWidth(Double.MAX_VALUE);
                     btn.getStyleClass().add("thread-btn");
                     btn.setOnAction(e -> canvas.setThreadType(t.id));
                     typeList.getChildren().add(btn);
              }
              getChildren().add(typeList);

              Label how = new Label(
                      "Click New Thread, then click beads (or empty space) in order. "
                      + "Right-click or Finish to end. Alt+click empty space to place a free bend.");
              how.setWrapText(true);
              how.getStyleClass().add("hint");
              getChildren().add(how);

              Button newThread = new Button("＋  New thread");
              Button finish = new Button("■  Finish thread");
              newThread.setMaxWidth(Double.MAX_VALUE);
              finish.setMaxWidth(Double.MAX_VALUE);
              newThread.getStyleClass().add("tool-btn");
              finish.getStyleClass().add("tool-btn");
              newThread.setOnAction(e -> canvas.startNewThread());
              finish.setOnAction(e -> canvas.finishThread());
              getChildren().addAll(newThread , finish);

              ToggleGroup toolGroup = new ToggleGroup();
              ToggleButton select = new ToggleButton("↖  Select / Move bead");
              ToggleButton erase = new ToggleButton("⌫  Erase thread");
              select.setToggleGroup(toolGroup);
              erase.setToggleGroup(toolGroup);
              select.setSelected(true);
              select.setMaxWidth(Double.MAX_VALUE);
              erase.setMaxWidth(Double.MAX_VALUE);
              select.getStyleClass().add("tool-btn");
              erase.getStyleClass().add("tool-btn");
              select.setOnAction(e -> canvas.setTool(CanvasView.Tool.SELECT));
              erase.setOnAction(e -> canvas.setTool(CanvasView.Tool.ERASE));
              getChildren().addAll(select , erase);

              ToggleButton connect = new ToggleButton("🔗  Connect cells");
              connect.setToggleGroup(toolGroup);
              connect.setMaxWidth(Double.MAX_VALUE);
              connect.getStyleClass().add("tool-btn");
              connect.setOnAction(e -> canvas.setTool(CanvasView.Tool.CONNECT));
              getChildren().add(connect);
       }

}
