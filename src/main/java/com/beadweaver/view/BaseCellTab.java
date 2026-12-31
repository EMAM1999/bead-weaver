package com.beadweaver.view;

import com.beadweaver.model.BaseCell;
import com.beadweaver.model.BeadInstance;
import com.beadweaver.model.BeadType;
import com.beadweaver.model.Project;
import com.beadweaver.model.ThreadPath;
import com.beadweaver.model.TilingRule;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BaseCellTab extends VBox {
    private final Project project;
    private final CanvasView canvasView;
    private final Map<String, BeadType> typeById = new HashMap<String, BeadType>();

    private final ListView<BaseCell> cellList = new ListView<BaseCell>();

    // tiling rule fields
    private final RadioButton rbGrid = new RadioButton("Grid");
    private final RadioButton rbRadial = new RadioButton("Radial");
    private final TextField tfRows = new TextField("2");
    private final TextField tfCols = new TextField("2");
    private final TextField tfSpacingX = new TextField("80");
    private final TextField tfSpacingY = new TextField("80");
    private final TextField tfCount = new TextField("6");
    private final TextField tfRadius = new TextField("120");
    private final javafx.scene.control.CheckBox cbMirror = new javafx.scene.control.CheckBox("Mirror alternate cells");

    public BaseCellTab(Project project, CanvasView canvasView) {
        this.project = project;
        this.canvasView = canvasView;
        for (BeadType t : project.beadTypes)
            typeById.put(t.id, t);

        setSpacing(10);
        setPadding(new Insets(10));

        // ---- Create cell ----
        Label createLabel = new Label("Create a cell");
        createLabel.getStyleClass().add("section-label");
        getChildren().add(createLabel);

        Label hint = new Label(
                "Select tool: Ctrl+click beads to multi-select, then press Create. " +
                        "The cell's beads are stored relative to their center.");
        hint.setWrapText(true);
        hint.getStyleClass().add("hint");
        getChildren().add(hint);

        Button createBtn = new Button("＋  Create cell from selected beads");
        createBtn.setMaxWidth(Double.MAX_VALUE);
        createBtn.getStyleClass().add("tool-btn");
        createBtn.setOnAction(e -> createCellFromSelection());
        getChildren().add(createBtn);

        // ---- Cell library ----
        Label libLabel = new Label("Cell library");
        libLabel.getStyleClass().add("section-label");
        getChildren().add(libLabel);

        cellList.setPrefHeight(140);
        cellList.setCellFactory(lv -> new javafx.scene.control.ListCell<BaseCell>() {
            @Override
            protected void updateItem(BaseCell c, boolean empty) {
                super.updateItem(c, empty);
                if (empty || c == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                setText(c.name + "  (" + c.beads.size() + " beads)");
                // drag source: drag the cell onto the canvas to instantiate it
                setOnDragDetected(ev -> {
                    Dragboard db = startDragAndDrop(TransferMode.COPY);
                    ClipboardContent cc = new ClipboardContent();
                    cc.putString("cell:" + c.id);
                    db.setContent(cc);
                    ev.consume();
                });
            }
        });
        getChildren().add(cellList);

        Button deleteBtn = new Button("Delete selected cell");
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.getStyleClass().add("tool-btn");
        deleteBtn.setOnAction(e -> {
            BaseCell sel = cellList.getSelectionModel().getSelectedItem();
            if (sel != null) {
                project.cells.remove(sel);
                refreshCellList();
            }
        });
        getChildren().add(deleteBtn);

        // ---- Tiling rule ----
        Label tileLabel = new Label("Tiling rule (place on canvas)");
        tileLabel.getStyleClass().add("section-label");
        getChildren().add(tileLabel);

        ToggleGroup tg = new ToggleGroup();
        rbGrid.setToggleGroup(tg);
        rbRadial.setToggleGroup(tg);
        rbGrid.setSelected(true);
        getChildren().add(new HBox(12, rbGrid, rbRadial));

        GridPane gp = new GridPane();
        gp.setHgap(8);
        gp.setVgap(6);
        gp.setPadding(new Insets(4, 0, 0, 0));
        gp.add(new Label("Rows"), 0, 0);
        gp.add(tfRows, 1, 0);
        gp.add(new Label("Cols"), 0, 1);
        gp.add(tfCols, 1, 1);
        gp.add(new Label("Spacing X"), 0, 2);
        gp.add(tfSpacingX, 1, 2);
        gp.add(new Label("Spacing Y"), 0, 3);
        gp.add(tfSpacingY, 1, 3);
        gp.add(new Label("Count"), 0, 4);
        gp.add(tfCount, 1, 4);
        gp.add(new Label("Radius"), 0, 5);
        gp.add(tfRadius, 1, 5);
        gp.add(cbMirror, 0, 6, 2, 1);
        getChildren().add(gp);

        Button placeBtn = new Button("Place tiled cell at canvas center");
        placeBtn.setMaxWidth(Double.MAX_VALUE);
        placeBtn.getStyleClass().add("tool-btn");
        placeBtn.setOnAction(e -> placeTiledSelected());
        getChildren().add(placeBtn);

        refreshCellList();
    }

    private void refreshCellList() {
        cellList.getItems().setAll(project.cells);
    }

    private void createCellFromSelection() {
        List<BeadInstance> selected = canvasView.getSelectedBeads();
        if (selected.isEmpty()) {
            canvasView.showToast("Select beads first (Ctrl+click).");
            return;
        }
        // center of selection
        double cx = 0, cy = 0;
        for (BeadInstance b : selected) {
            cx += b.x;
            cy += b.y;
        }
        cx /= selected.size();
        cy /= selected.size();

        BaseCell cell = new BaseCell("c" + System.nanoTime(),
                "Cell " + (project.cells.size() + 1));
        for (BeadInstance b : selected) {
            BeadInstance nb = new BeadInstance("b" + System.nanoTime(),
                    b.typeId, b.x - cx, b.y - cy);
            nb.rotation = b.rotation;
            // nb.holeAngle = b.holeAngle;
            cell.beads.add(nb);
        }
        // copy any thread whose passes all lie within the selected beads
        // FIX selection thread
        // cell.thread = extractInternalThread(selected, cx, cy);

        project.cells.add(cell);
        refreshCellList();
        cellList.getSelectionModel().select(cell);
    }

    /**
     * If a project thread goes only through selected beads, copy it into the cell.
     */
    private ThreadPath extractInternalThread(List<BeadInstance> selected,
            double cx, double cy) {
        java.util.Set<String> ids = new java.util.HashSet<String>();
        for (BeadInstance b : selected)
            ids.add(b.id);

        for (ThreadPath tp : project.threads) {
            if (tp.passes.isEmpty())
                continue;
            boolean allInside = true;
            for (ThreadPath.Pass p : tp.passes) {
                if (p.beadId == null || !ids.contains(p.beadId)) {
                    allInside = false;
                    break;
                }
            }
            if (!allInside)
                continue;

            ThreadPath copy = new ThreadPath("t" + System.nanoTime(), tp.typeId);
            for (ThreadPath.Pass p : tp.passes) {
                copy.passes.add(new ThreadPath.Pass(
                        p.beadId,
                        new com.beadweaver.model.Vec2(p.point.x - cx, p.point.y - cy),
                        new com.beadweaver.model.Vec2(p.exit.x - cx, p.exit.y - cy)));
            }
            return copy;
        }
        return null;
    }

    private void placeTiledSelected() {
        BaseCell cell = cellList.getSelectionModel().getSelectedItem();
        if (cell == null) {
            canvasView.showToast("Select a cell first.");
            return;
        }
        TilingRule rule = new TilingRule();
        rule.type = rbRadial.isSelected() ? "radial" : "grid";
        try {
            rule.rows = Integer.parseInt(tfRows.getText().trim());
            rule.cols = Integer.parseInt(tfCols.getText().trim());
            rule.spacingX = Double.parseDouble(tfSpacingX.getText().trim());
            rule.spacingY = Double.parseDouble(tfSpacingY.getText().trim());
            rule.count = Integer.parseInt(tfCount.getText().trim());
            rule.radius = Double.parseDouble(tfRadius.getText().trim());
        } catch (NumberFormatException ex) {
            canvasView.showToast("Bad number in tiling fields.");
            return;
        }
        rule.mirror = cbMirror.isSelected();

        double ox = canvasView.getWidth() / 2;
        double oy = canvasView.getHeight() / 2;
        canvasView.placeTiledCell(cell, rule, ox, oy);
    }
}