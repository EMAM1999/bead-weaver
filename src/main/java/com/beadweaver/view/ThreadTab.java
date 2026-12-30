package com.beadweaver.view;

import com.beadweaver.model.Project;
import com.beadweaver.model.ThreadType;
import javafx.geometry.Insets;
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

    public ThreadTab(Project project, CanvasView canvas) {
        this.project = project;
        this.canvas = canvas;
        setSpacing(10);
        setPadding(new Insets(10));

        Label typeLabel = new Label("Thread type");
        typeLabel.getStyleClass().add("section-label");
        getChildren().add(typeLabel);

        VBox typeList = new VBox(6);
        ToggleGroup tg = new ToggleGroup();
        for (final ThreadType t : project.threadTypes) {
            ToggleButton btn = new ToggleButton();
            Circle dot = new Circle(7, Color.web(t.color));
            dot.setStroke(Color.web("#888"));
            Label name = new Label(t.color + "  (" + t.thickness + "px)");
            name.getStyleClass().add("thread-label");
            btn.setGraphic(new HBox(8, dot, name));
            btn.setToggleGroup(tg);
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.getStyleClass().add("thread-btn");
            btn.setOnAction(e -> {
                canvas.currentThreadTypeId = t.id;
                canvas.setTool(CanvasView.Tool.DRAW_THREAD);
            });
            typeList.getChildren().add(btn);
        }
        getChildren().add(typeList);

        Label toolsLabel = new Label("Tool");
        toolsLabel.getStyleClass().add("section-label");
        getChildren().add(toolsLabel);

        ToggleGroup toolGroup = new ToggleGroup();
        ToggleButton draw = new ToggleButton("✏  Draw thread");
        ToggleButton erase = new ToggleButton("⌫  Erase thread");
        ToggleButton select = new ToggleButton("↖  Select / Move bead");
        for (ToggleButton b : new ToggleButton[]{draw, erase, select}) {
            b.setToggleGroup(toolGroup);
            b.setMaxWidth(Double.MAX_VALUE);
            b.getStyleClass().add("tool-btn");
        }
        select.setSelected(true);
        draw.setOnAction(e -> canvas.setTool(CanvasView.Tool.DRAW_THREAD));
        erase.setOnAction(e -> canvas.setTool(CanvasView.Tool.ERASE));
        select.setOnAction(e -> canvas.setTool(CanvasView.Tool.SELECT));
        getChildren().addAll(draw, erase, select);

        Label hint = new Label("Hold Alt while drawing to skip snapping.");
        hint.setWrapText(true);
        hint.getStyleClass().add("hint");
        getChildren().add(hint);
    }
}