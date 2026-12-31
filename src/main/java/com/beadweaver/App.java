package com.beadweaver;

import com.beadweaver.controller.History;
import com.beadweaver.io.ProjectIO;
import com.beadweaver.model.Project;
import com.beadweaver.model.ProjectFactory;
import com.beadweaver.view.CanvasView;
import com.beadweaver.view.MinimapView;
import com.beadweaver.view.SidebarView;
import com.beadweaver.view.ToolbarView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;

public class App extends Application {

       private Project project;
       private File currentFile;
       private CanvasView canvas;
       private MinimapView minimap;
       private Stage stage;

       @Override
       public void start(Stage stage) {
              this.stage = stage;
              this.project = ProjectFactory.newDefault();

              canvas = new CanvasView(project);
              SidebarView sidebar = new SidebarView(project, canvas);
              minimap = new MinimapView(project, canvas);
              ToolbarView toolbar = new ToolbarView(canvas);

              History history = new History(project);
              canvas.attachHistory(history);

              canvas.setOnChanged(() -> {
                     canvas.redraw();
                     minimap.refresh();
              });

              StackPane center = new StackPane(canvas, toolbar);
              StackPane.setAlignment(toolbar, Pos.BOTTOM_CENTER);

              BorderPane root = new BorderPane();
              root.setLeft(sidebar);
              root.setCenter(center);
              root.setRight(minimap);
              root.setTop(buildMenuBar());

              Scene scene = new Scene(root, 1200, 760);
              scene.getStylesheets().add(
                            App.class.getResource("/com/beadweaver/style.css").toExternalForm());

              // Ctrl+Z / Ctrl+Y (event filter so it fires before node handlers)
              scene.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
                     if (e.isControlDown() && e.getCode() == KeyCode.Z) {
                            canvas.doUndo();
                            e.consume();
                     } else if (e.isControlDown() && e.getCode() == KeyCode.Y) {
                            canvas.doRedo();
                            e.consume();
                     }
              });

              stage.setTitle("BeadWeaver");
              stage.setScene(scene);
              stage.show();

              Platform.runLater(() -> {
                     canvas.redraw();
                     minimap.refresh();
              });
              stage.setOnCloseRequest(ev -> {
                     if (!confirmDiscard()) {
                            ev.consume();
                     }
              });
       }

       private MenuBar buildMenuBar() {
              Menu file = new Menu("File");

              MenuItem newItem = new MenuItem("New");
              newItem.setOnAction(e -> {
                     if (!confirmDiscard())
                            return;
                     project = ProjectFactory.newDefault();
                     canvas.replaceProject(project);
                     minimap.refresh();
                     currentFile = null;
                     stage.setTitle("BeadWeaver");
              });

              MenuItem open = new MenuItem("Open…");
              open.setOnAction(e -> {
                     FileChooser fc = new FileChooser();
                     fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                                   "BeadWeaver project (*.beadproj)", "*.beadproj"));
                     File f = fc.showOpenDialog(stage);
                     if (f == null)
                            return;
                     try {
                            Project loaded = ProjectIO.load(f);
                            project = loaded;
                            canvas.replaceProject(loaded);
                            minimap.refresh();
                            currentFile = f;
                            stage.setTitle("BeadWeaver — " + f.getName());
                     } catch (Exception ex) {
                            canvas.showToast("Failed to open: " + ex.getMessage());
                     }
              });

              MenuItem save = new MenuItem("Save");
              save.setOnAction(e -> {
                     if (currentFile == null)
                            saveAs();
                     else
                            saveTo(currentFile);
              });

              MenuItem saveAs = new MenuItem("Save As…");
              saveAs.setOnAction(e -> saveAs());

              file.getItems().addAll(newItem, open, save, saveAs);

              // ---- Export menu ----
              Menu export = new Menu("Export");

              MenuItem asPng = new MenuItem("As PNG…");
              asPng.setOnAction(e -> {
                     FileChooser fc = new FileChooser();
                     fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG image (*.png)", "*.png"));
                     fc.setInitialFileName("beadweaver.png");
                     File f = fc.showSaveDialog(stage);
                     if (f == null)
                            return;
                     if (!f.getName().toLowerCase().endsWith(".png")) {
                            f = new File(f.getAbsolutePath() + ".png");
                     }
                     try {
                            // canvasView exposes its Canvas — see CanvasView.exportCanvas()
                            com.beadweaver.io.Exporter.exportPng(canvas.exportCanvas(), f);
                            canvas.showToast("PNG saved: " + f.getName());
                     } catch (Exception ex) {
                            canvas.showToast("PNG export failed: " + ex.getMessage());
                     }
              });

              MenuItem asDetails = new MenuItem("Component details…");
              asDetails.setOnAction(e -> {
                     String text = com.beadweaver.io.Exporter.buildDetailsText(project);
                     com.beadweaver.view.DetailsDialog.show(text);
              });

              export.getItems().addAll(asPng, asDetails);

              // ---- Help menu ----
              Menu help = new Menu("Help");
              MenuItem guide = new MenuItem("User guide…");
              guide.setOnAction(e -> com.beadweaver.view.HelpDialog.show());
              help.getItems().add(guide);

              return new MenuBar(file, export, help);
       }

       private boolean confirmDiscard() {
              Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                            "Discard current project? Unsaved changes will be lost.",
                            ButtonType.OK, ButtonType.CANCEL);
              return a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
       }

       private void saveAs() {
              FileChooser fc = new FileChooser();
              fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                            "BeadWeaver project (*.beadproj)", "*.beadproj"));
              File f = fc.showSaveDialog(stage);
              if (f == null) {
                     return;
              }
              if (!f.getName().endsWith(".beadproj")) {
                     f = new File(f.getAbsolutePath() + ".beadproj");
              }
              saveTo(f);
       }

       private void saveTo(File f) {
              try {
                     ProjectIO.save(project, f);
                     currentFile = f;
                     stage.setTitle("BeadWeaver — " + f.getName());
              } catch (IOException ex) {
                     canvas.showToast("Save failed: " + ex.getMessage());
              }
       }

       public static void main(String[] args) {
              launch(args);
       }

}
