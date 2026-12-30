package com.beadweaver.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

public class ToolbarView extends StackPane {

       private final CanvasView canvas;

       private final ToggleButton pen = new ToggleButton("\u270F");
       private final ToggleButton eraser = new ToggleButton("\u232B");
       private final ToggleButton select = new ToggleButton("\u2196");
       private final ToggleButton hand = new ToggleButton("\u270B");
       ToggleButton connect = new ToggleButton("🔗");

       private final Slider zoomSlider = new Slider(10 , 200 , 100);


       public ToolbarView(CanvasView canvas) {
              this.canvas = canvas;
              setPickOnBounds(false);
              setPrefHeight(56);
              setAlignment(Pos.BOTTOM_CENTER);
              setPadding(new Insets(0 , 0 , 16 , 0));
              setMouseTransparent(false);

              HBox bar = new HBox(6);
              bar.setAlignment(Pos.CENTER);
              bar.setPadding(new Insets(8 , 12 , 8 , 12));
              bar.getStyleClass().add("footer-bar");
              bar.setMaxWidth(HBox.USE_PREF_SIZE);
              bar.setMaxHeight(HBox.USE_PREF_SIZE);

              ToggleGroup tg = new ToggleGroup();
              for ( ToggleButton b : new ToggleButton[] { pen , eraser , select , connect , hand } ) {
                     b.setToggleGroup(tg);
                     b.getStyleClass().add("footer-btn");
                     b.setFocusTraversable(false);
              }
              select.setSelected(true);

              pen.setTooltip(new javafx.scene.control.Tooltip("Thread (pen)"));
              eraser.setTooltip(new javafx.scene.control.Tooltip("Erase thread"));
              select.setTooltip(new javafx.scene.control.Tooltip("Select / move beads"));
              connect.setTooltip(new javafx.scene.control.Tooltip("Connect / connect beads"));
              hand.setTooltip(new javafx.scene.control.Tooltip("Pan the canvas"));

              pen.setOnAction(e -> canvas.setTool(CanvasView.Tool.THREAD));
              eraser.setOnAction(e -> canvas.setTool(CanvasView.Tool.ERASE));
              select.setOnAction(e -> canvas.setTool(CanvasView.Tool.SELECT));
              connect.setOnAction(e -> canvas.setTool(CanvasView.Tool.CONNECT));
              hand.setOnAction(e -> canvas.setTool(CanvasView.Tool.HAND));

              // clicking the selected pen starts a new thread (nice shortcut)
              pen.setOnMouseClicked(e -> {
                     if ( pen.isSelected() ) {
                            canvas.startNewThread();
                     }
              });

              zoomSlider.getStyleClass().add("zoom-slider");
              zoomSlider.setPrefWidth(140);
              zoomSlider.setFocusTraversable(false);
              zoomSlider.valueProperty().addListener((obs , o , n)
                      -> canvas.setZoom(n.doubleValue() / 100.0));

              Label zoomLabel = new Label("100%");
              zoomLabel.getStyleClass().add("zoom-label");
              zoomLabel.setMinWidth(44);
              zoomSlider.valueProperty().addListener((obs , o , n)
                      -> zoomLabel.setText(String.format("%.0f%%" , n.doubleValue())));

              bar.getChildren().addAll(pen , eraser , select , connect , hand , zoomSlider , zoomLabel);
              getChildren().add(bar);
       }

}
