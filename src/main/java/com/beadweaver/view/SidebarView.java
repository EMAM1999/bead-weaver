package com.beadweaver.view;

import com.beadweaver.model.BeadType;
import com.beadweaver.model.Project;
import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class SidebarView extends VBox {
    private final Project project;
    private final CanvasView canvasView;
    private final ToggleButton bulb = new ToggleButton("\uD83D\uDCA1  Show thread only");
    private final ToggleButton track = new ToggleButton("\uD83D\uDD0E  Track thread");

    public SidebarView(Project project, CanvasView canvasView) {
        this.project = project;
        this.canvasView = canvasView;

        setPrefWidth(300);
        setMinWidth(300);
        setMaxWidth(300);
        setSpacing(10);
        setPadding(new Insets(12));
        getStyleClass().add("sidebar");

        bulb.setMaxWidth(Double.MAX_VALUE);
        bulb.getStyleClass().add("bulb-toggle");
        bulb.setSelected(project.bulbOn);
        bulb.setOnAction(e -> {
            if (bulb.isSelected()) {
                track.setSelected(false);
                canvasView.setTrackMode(false);
            }
            project.bulbOn = bulb.isSelected();
            canvasView.redraw();
        });

        track.setMaxWidth(Double.MAX_VALUE);
        track.getStyleClass().add("bulb-toggle");
        track.setOnAction(e -> {
            if (track.isSelected()) {
                bulb.setSelected(false);
                project.bulbOn = false;
            }
            canvasView.setTrackMode(track.isSelected());
        });
        getChildren().addAll(bulb, track);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        Tab beadsTab = new Tab("Beads", buildBeadsTab());
        Tab threadTab = new Tab("Thread", new ThreadTab(project, canvasView));
        Tab cellTab = new Tab("Cell", new BaseCellTab(project, canvasView));

        tabs.getTabs().addAll(beadsTab, threadTab, cellTab);
        getChildren().add(tabs);
    }

    private ScrollPane buildBeadsTab() {
        FlowPane flow = new FlowPane(10, 10);
        flow.setPadding(new Insets(10));
        for (final BeadType t : project.beadTypes) {
            flow.getChildren().add(makeBeadChip(t));
        }
        ScrollPane sp = new ScrollPane(flow);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        return sp;
    }

    private StackPane makeBeadChip(final BeadType t) {
        VBox box = new VBox(4);
        box.setPadding(new Insets(6));
        box.getStyleClass().add("bead-chip");
        double size = 64;
        Canvas c = new Canvas(size, size);
        GraphicsContext g = c.getGraphicsContext2D();
        BeadRenderer.draw(g, t, size / 2, size / 2, 0, true);
        Label name = new Label(t.name + "_" + t.effectiveHoleRadius());
        name.getStyleClass().add("bead-chip-label");
        box.getChildren().addAll(c, name);
        box.setOnDragDetected(e -> {
            Dragboard db = box.startDragAndDrop(TransferMode.COPY);
            ClipboardContent cc = new ClipboardContent();
            cc.putString("bead:" + t.id); // <-- prefix required by CanvasView.onDragDropped
            db.setContent(cc);
            e.consume();
        });
        return new StackPane(box);
    }

    private VBox placeholder(String text) {
        VBox v = new VBox(new Label(text));
        v.setPadding(new Insets(16));
        return v;
    }
}