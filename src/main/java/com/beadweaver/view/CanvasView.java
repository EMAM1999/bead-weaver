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
import javafx.animation.PauseTransition;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CanvasView extends Pane {

       private boolean marqueeAdditive = false;
       private BeadInstance connectFirst; // first endpoint bead (in cell A)
       private String connectFirstThreadId; // thread id we'll append to
       private com.beadweaver.controller.History history;
       private double marqueeStartScreenX = 0, marqueeStartScreenY = 0;
       private double marqueeCurScreenX = 0, marqueeCurScreenY = 0;
       private boolean marqueeActive = false;

       public void attachHistory(com.beadweaver.controller.History h) {
              this.history = h;
       }

       private void commitHistory() {
              if (history != null) {
                     history.commit(project);
              }
       }

       public void doUndo() {
              if (history == null || !history.canUndo()) {
                     return;
              }
              history.undo(project);
              afterHistoryChange();
       }

       public void doRedo() {
              if (history == null || !history.canRedo()) {
                     return;
              }
              history.redo(project);
              afterHistoryChange();
       }

       private void afterHistoryChange() {
              multiSelected.clear();
              selectedBead = null;
              activeThread = null;
              connectFirst = null;
              connectFirstThreadId = null;
              if (trackOn) {
                     setTrackMode(true); // re-pick first thread, or null
              }
              recomputeGroupCenter();
              indexTypes();
              redraw();
              fireChanged();
       }

       private void fresh() {
              redraw();
              fireChanged();
              commitHistory();
       }

       private boolean isAltDown(MouseEvent e) {
              return e.isAltDown();
              // return e.getButton() != MouseButton.SECONDARY;
       }

       // ---------- enums ----------
       public enum Tool {
              SELECT, THREAD, ERASE, HAND, CONNECT
       }

       private enum DragMode {
              NONE, MOVE_BEAD, ROTATE_BEAD, ROTATE_GROUP, PAN, MARQUEE
       }

       // ---------- constants ----------
       private static final double MIN_ZOOM = 0.10;
       private static final double MAX_ZOOM = 2.00;
       private static final double HANDLE_DIST = 26;
       private static final double HANDLE_R = 6;
       private static final double GROUP_GAP = 8;
       private static final double GROUP_HANDLE = 18;

       // ---------- model / lookup ----------
       private final Canvas canvas = new Canvas(900, 700);
       private final Project project;
       private final Map<String, BeadType> typeById = new HashMap<>();
       private final Map<String, ThreadType> threadTypeById = new HashMap<>();

       // ---------- camera ----------
       private double zoom = 1.0;
       private double panX = 0, panY = 0;

       // ---------- selection / drag ----------
       private Tool tool = Tool.SELECT;
       private DragMode dragMode = DragMode.NONE;

       private BeadInstance selectedBead;
       private final List<BeadInstance> multiSelected = new ArrayList<>();

       private double dragOffsetX, dragOffsetY;
       private double dragStartAngle;
       private double dragStartBeadRotation;
       private double dragStartHoleAngle;

       private final Map<BeadInstance, Vec2> dragGroupOffsets = new HashMap<>();
       private final Map<BeadInstance, Vec2> groupOrigPositions = new HashMap<>();
       // private final Map<BeadInstance , Double> groupOrigHoleAngles = new
       // HashMap<>();
       private final Map<BeadInstance, Double> groupOrigRotations = new HashMap<>();
       private Vec2 groupCenter;
       private double groupDragStartAngle;

       // ---------- threading ----------
       private ThreadPath activeThread;
       private String currentThreadTypeId = "tt_white";

       // ---------- track mode ----------
       private boolean trackOn = false;
       private int trackPass = 0;
       private ThreadPath trackThread;

       // ---------- misc ----------
       private Runnable onChanged;
       private Label toast;

       public CanvasView(Project project) {
              this.project = project;
              indexTypes();

              getChildren().add(canvas);
              setPrefSize(900, 700);
              setStyle("-fx-background-color: #1e1e22;");
              setFocusTraversable(true);

              widthProperty().addListener((o, a, b) -> {
                     canvas.setWidth(b.doubleValue());
                     redraw();
              });
              heightProperty().addListener((o, a, b) -> {
                     canvas.setHeight(b.doubleValue());
                     redraw();
              });

              installDropHandlers();
              installMouseHandlers();
              installScrollHandler();
              installKeyHandler();

              redraw();
       }

       // ======================================================================
       // Installation helpers
       // ======================================================================
       private void installDropHandlers() {
              setOnDragOver((DragEvent e) -> {
                     if (e.getDragboard().hasString()) {
                            e.acceptTransferModes(TransferMode.COPY);
                     }
                     e.consume();
              });
              setOnDragDropped((DragEvent e) -> {
                     Dragboard db = e.getDragboard();
                     boolean ok = false;
                     if (db.hasString()) {
                            Vec2 w = toWorld(e.getX(), e.getY());
                            String payload = db.getString();
                            if (payload.startsWith("bead:")) {
                                   ok = dropBead(payload.substring(5), w);
                            } else if (payload.startsWith("cell:")) {
                                   ok = dropCell(payload.substring(5), w);
                            }
                     }
                     e.setDropCompleted(ok);
                     e.consume();
              });
       }

       private void installMouseHandlers() {
              setOnMousePressed(this::onPressed);
              setOnMouseDragged(this::onDragged);
              setOnMouseReleased(this::onReleased);
       }

       private void installScrollHandler() {
              setOnScroll((ScrollEvent e) -> {
                     double factor = e.getDeltaY() > 0 ? 1.1 : 1.0 / 1.1;
                     zoomAt(e.getX(), e.getY(), zoom * factor);
                     e.consume();
              });
       }

       private void installKeyHandler() {
              setOnKeyPressed(e -> {
                     if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                            deleteSelectedBeads();
                            e.consume();
                     }
              });
       }

       public boolean confirmDiscard() {
              javafx.scene.control.Alert a = new javafx.scene.control.Alert(
                            javafx.scene.control.Alert.AlertType.CONFIRMATION,
                            "Discard current project? Unsaved changes will be lost.",
                            javafx.scene.control.ButtonType.OK, javafx.scene.control.ButtonType.CANCEL);
              return a.showAndWait()
                            .orElse(javafx.scene.control.ButtonType.CANCEL) == javafx.scene.control.ButtonType.OK;
       }

       public void replaceProject(Project fresh) {
              this.project.beadTypes.clear();
              this.project.beadTypes.addAll(fresh.beadTypes);
              this.project.threadTypes.clear();
              this.project.threadTypes.addAll(fresh.threadTypes);
              this.project.beads.clear();
              this.project.beads.addAll(fresh.beads);
              this.project.threads.clear();
              this.project.threads.addAll(fresh.threads);
              this.project.cells.clear();
              this.project.cells.addAll(fresh.cells);
              this.project.cellInstances.clear();
              this.project.cellInstances.addAll(fresh.cellInstances);
              this.project.bulbOn = fresh.bulbOn;

              multiSelected.clear();
              selectedBead = null;
              activeThread = null;
              trackThread = null;
              trackOn = false;
              dragMode = DragMode.NONE;
              connectFirst = null;
              connectFirstThreadId = null;
              panX = panY = 0;
              zoom = 1.0;
              indexTypes();
              recomputeGroupCenter();
              redraw();
              fireChanged();
              if (history != null) {
                     history.reset(this.project); // baseline = current state, no commit
              }
       }

       // ======================================================================
       // Public API
       // ======================================================================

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

       public double getZoom() {
              return zoom;
       }

       public boolean isTrackMode() {
              return trackOn;
       }

       public void setZoom(double z) {
              zoom = clamp(z, MIN_ZOOM, MAX_ZOOM);
              redraw();
       }

       public void startNewThread() {
              finishThread();
              this.tool = Tool.THREAD;
              this.activeThread = new ThreadPath("t" + System.nanoTime(), currentThreadTypeId);
              project.threads.add(activeThread);
       }

       public void finishThread() {
              if (activeThread != null && activeThread.passes.isEmpty()) {
                     project.threads.remove(activeThread);
              }
              activeThread = null;
              fresh();
       }

       public Canvas exportCanvas() {
              return canvas;
       }

       public void resumeThread(ThreadPath tp) {
              this.tool = Tool.THREAD;
              this.activeThread = tp;
              redraw();
       }

       public void setTrackMode(boolean on) {
              this.trackOn = on;
              if (on) {
                     this.trackThread = project.threads.isEmpty() ? null : project.threads.get(0);
                     this.trackPass = 0;
              }
              redraw();
       }

       public List<BeadInstance> getSelectedBeads() {
              if (!multiSelected.isEmpty()) {
                     return new ArrayList<>(multiSelected);
              }
              if (selectedBead != null) {
                     List<BeadInstance> one = new ArrayList<>();
                     one.add(selectedBead);
                     return one;
              }
              return new ArrayList<>();
       }

       public void clearMultiSelect() {
              multiSelected.clear();
              recomputeGroupCenter();
              redraw();
       }

       public void showToast(String msg) {
              if (toast == null) {
                     toast = new Label();
                     toast.setStyle("-fx-background-color: rgba(0,0,0,0.75); -fx-text-fill: white; "
                                   + "-fx-padding: 6 10; -fx-background-radius: 6;");
                     getChildren().add(toast);
              }
              toast.setText(msg);
              toast.setVisible(true);
              PauseTransition pt = new PauseTransition(Duration.seconds(2));
              pt.setOnFinished(ev -> toast.setVisible(false));
              pt.play();
       }

       public void placeTiledCell(BaseCell cell, TilingRule rule, double originX, double originY) {
              List<CellInstance> list = CellTiler.tile(cell, rule, originX, originY);
              project.cellInstances.addAll(list);
              for (CellInstance ci : list) {
                     flattenInstanceIntoProject(ci);
              }
              fresh();
       }

       /** Zoom toward a screen point (keeps that world point under the cursor). */
       public void zoomAt(double screenX, double screenY, double newZoom) {
              newZoom = clamp(newZoom, MIN_ZOOM, MAX_ZOOM);
              Vec2 before = toWorld(screenX, screenY);
              zoom = newZoom;
              Vec2 after = toWorld(screenX, screenY);
              panX += (after.x - before.x) * zoom;
              panY += (after.y - before.y) * zoom;
              redraw();
       }

       public void panBy(double dxScreen, double dyScreen) {
              panX += dxScreen;
              panY += dyScreen;
              redraw();
       }

       /** World-space viewport: [minX, minY, maxX, maxY]. */
       public double[] viewportWorld() {
              Vec2 tl = toWorld(0, 0);
              Vec2 br = toWorld(canvas.getWidth(), canvas.getHeight());
              return new double[] { tl.x, tl.y, br.x, br.y };
       }

       /** Pan the main view so that world point is centered. */
       public void centerOnWorld(double wx, double wy) {
              panX = canvas.getWidth() / 2 - wx * zoom;
              panY = canvas.getHeight() / 2 - wy * zoom;
              redraw();
       }

       public void deleteSelectedBeads() {
              List<BeadInstance> toDelete = new ArrayList<>();
              if (!multiSelected.isEmpty()) {
                     toDelete.addAll(multiSelected);
              } else if (selectedBead != null) {
                     toDelete.add(selectedBead);
              }
              if (toDelete.isEmpty()) {
                     return;
              }

              java.util.Set<String> deletedIds = new java.util.HashSet<>();
              for (BeadInstance b : toDelete) {
                     deletedIds.add(b.id);
                     project.beads.remove(b);
                     for (CellInstance ci : project.cellInstances) {
                            ci.beads.remove(b);
                     }
              }

              for (int ti = project.threads.size() - 1; ti >= 0; ti--) {
                     ThreadPath tp = project.threads.get(ti);
                     for (int pi = tp.passes.size() - 1; pi >= 0; pi--) {
                            ThreadPath.Pass p = tp.passes.get(pi);
                            if (p.beadId != null && deletedIds.contains(p.beadId)) {
                                   tp.passes.remove(pi);
                            }
                     }
                     reorientPasses(tp);
                     if (tp.passes.isEmpty()) {
                            project.threads.remove(ti);
                     }
              }
              // remove any cell instance whose beads are all gone
              for (int i = project.cellInstances.size() - 1; i >= 0; i--) {
                     CellInstance ci = project.cellInstances.get(i);
                     ci.beads.removeAll(toDelete);
                     if (ci.beads.isEmpty()) {
                            project.cellInstances.remove(i);
                     }
              }

              multiSelected.clear();
              selectedBead = null;
              recomputeGroupCenter();
              fresh();
       }

       // ======================================================================
       // Mouse handlers
       // ======================================================================
       private void onPressed(MouseEvent e) {
              requestFocus();
              Vec2 w = toWorld(e.getX(), e.getY());

              if (tool == Tool.HAND) {
                     dragMode = DragMode.PAN;
                     dragOffsetX = e.getX();
                     dragOffsetY = e.getY();
                     return;
              }
              if (trackOn) {
                     if (e.getButton() == MouseButton.PRIMARY) {
                            trackClick(w.x, w.y);
                     }
                     return;
              }
              if (e.getButton() == MouseButton.SECONDARY) {
                     if (tool == Tool.THREAD && activeThread != null) {
                            finishThread();
                     }
                     e.consume();
                     return;
              }
              if (e.getButton() != MouseButton.PRIMARY) {
                     return;
              }

              if (null == tool) {
                     return;
              }
              switch (tool) {
                     case CONNECT:
                            handleConnectClick(w);
                            break;
                     case SELECT:
                            handleSelectPress(e, w);
                            break;
                     case THREAD:
                            // Alt+click empty space = free waypoint; normal click must hit a bead.
                            boolean onBead = beadAt(w.x, w.y) != null;
                            boolean altWaypoint = e.isAltDown() && !onBead;
                            if (!onBead && !altWaypoint)
                                   return; // ignore plain empty click

                            if (activeThread == null)
                                   startNewThread();
                            appendPass(w.x, w.y, altWaypoint);
                            break;
                     case ERASE:
                            eraseAt(w.x, w.y);
                            break;
                     default:
                            break;

              }
       }

       private void handleConnectClick(Vec2 w) {
              BeadInstance hit = beadAt(w.x, w.y);
              if (hit == null) {
                     connectFirst = null;
                     return;
              }

              if (connectFirst == null) {
                     connectFirst = hit;
                     connectFirstThreadId = findThreadThrough(hit, null);
                     showToast(connectFirstThreadId == null
                                   ? "Pick a bead that belongs to a thread"
                                   : "Now click a bead in the other cell");
                     return;
              }

              if (hit == connectFirst) {
                     return;
              }

              // find a thread containing the second bead
              String thread2 = findThreadThrough(hit, connectFirstThreadId);
              if (thread2 == null) {
                     showToast("Second bead has no thread");
                     return;
              }

              ThreadPath tp1 = findThread(connectFirstThreadId);
              ThreadPath tp2 = findThread(thread2);
              if (tp1 == null || tp2 == null) {
                     connectFirst = null;
                     return;
              }

              // append the second thread's passes onto the first (connector = full splice)
              for (ThreadPath.Pass p : tp2.passes) {
                     tp1.passes.add(p);
              }
              project.threads.remove(tp2);

              connectFirst = null;
              connectFirstThreadId = null;
              fresh();
              showToast("Cells connected");
       }

       private String findThreadThrough(BeadInstance bead, String excludeThreadId) {
              for (ThreadPath tp : project.threads) {
                     if (excludeThreadId != null && tp.id.equals(excludeThreadId)) {
                            continue;
                     }
                     for (ThreadPath.Pass p : tp.passes) {
                            if (bead.id.equals(p.beadId)) {
                                   return tp.id;
                            }
                     }
              }
              return null;
       }

       private ThreadPath findThread(String id) {
              for (ThreadPath tp : project.threads) {
                     if (tp.id.equals(id)) {
                            return tp;
                     }
              }
              return null;
       }

       private void handleSelectPress(MouseEvent e, Vec2 w) {
              // 1) group-rotate handle
              if (multiSelected.size() >= 2 && isOnGroupHandle(e.getX(), e.getY())) {
                     beginGroupRotate(e);
                     return;
              }

              // 2) per-bead rotate handle (only when exactly one bead is selected)
              if (selectedBead != null && isOnBeadHandle(e.getX(), e.getY())) {
                     dragMode = DragMode.ROTATE_BEAD;
                     BeadInstance b = selectedBead;
                     dragStartAngle = Math.atan2(w.y - b.y, w.x - b.x);
                     dragStartBeadRotation = b.rotation;
                     // dragStartHoleAngle = b.holeAngle;
                     return;
              }

              // 3) bead hit
              BeadInstance hit = beadAt(w.x, w.y);
              if (hit == null) {
                     // start rubber-band selection
                     marqueeActive = true;
                     marqueeStartScreenX = e.getX();
                     marqueeStartScreenY = e.getY();
                     marqueeCurScreenX = e.getX();
                     marqueeCurScreenY = e.getY();
                     dragMode = DragMode.MARQUEE;
                     if (!e.isControlDown()) {
                            selectedBead = null;
                            multiSelected.clear();
                            recomputeGroupCenter();
                     }
                     redraw();
                     return;
              }

              // Ctrl+click: toggle individual bead in multi-selection (works for any bead,
              // including instance beads — lets you refine a selection one by one)
              if (e.isControlDown()) {
                     if (multiSelected.contains(hit)) {
                            multiSelected.remove(hit);
                     } else {
                            multiSelected.add(hit);
                     }
                     selectedBead = hit;
                     recomputeGroupCenter();
                     redraw();
                     return;
              }

              // Plain click on a bead that belongs to a cell instance → select the whole
              // instance
              CellInstance ci = instanceOf(hit);
              if (ci != null) {
                     selectInstance(ci);
                     // start a group move immediately (drag right after click moves the group)
                     dragMode = DragMode.MOVE_BEAD;
                     dragGroupOffsets.clear();
                     for (BeadInstance b : multiSelected) {
                            dragGroupOffsets.put(b, new Vec2(w.x - b.x, w.y - b.y));
                     }
                     return;
              }

              // Plain click on a bead that is already in the multi-selection → group move
              if (multiSelected.contains(hit)) {
                     selectedBead = hit;
                     dragMode = DragMode.MOVE_BEAD;
                     dragGroupOffsets.clear();
                     for (BeadInstance b : multiSelected) {
                            dragGroupOffsets.put(b, new Vec2(w.x - b.x, w.y - b.y));
                     }
                     return;
              }

              // Plain click on a loose bead → single select + move
              multiSelected.clear();
              selectedBead = hit;
              recomputeGroupCenter();
              dragMode = DragMode.MOVE_BEAD;
              dragOffsetX = w.x - hit.x;
              dragOffsetY = w.y - hit.y;
              bringToFront(hit);
              redraw();
       }

       private void beginGroupRotate(MouseEvent e) {
              recomputeGroupCenter();
              dragMode = DragMode.ROTATE_GROUP;
              groupOrigPositions.clear();
              // groupOrigHoleAngles.clear();
              groupOrigRotations.clear();
              for (BeadInstance b : multiSelected) {
                     groupOrigPositions.put(b, new Vec2(b.x, b.y));
                     // groupOrigHoleAngles.put(b , b.holeAngle);
                     groupOrigRotations.put(b, b.rotation);
              }
              groupDragStartAngle = Math.atan2(
                            e.getY() - sY(groupCenter.y),
                            e.getX() - sX(groupCenter.x));
       }

       private void onDragged(MouseEvent e) {
              Vec2 w = toWorld(e.getX(), e.getY());

              if (tool == Tool.HAND && dragMode == DragMode.PAN) {
                     panBy(e.getX() - dragOffsetX, e.getY() - dragOffsetY);
                     dragOffsetX = e.getX();
                     dragOffsetY = e.getY();
                     return;
              }
              if (trackOn) {
                     return;
              }

              if (tool == Tool.SELECT) {
                     switch (dragMode) {
                            case MOVE_BEAD:
                                   if (!dragGroupOffsets.isEmpty()) {
                                          for (Map.Entry<BeadInstance, Vec2> en : dragGroupOffsets.entrySet()) {
                                                 BeadInstance b = en.getKey();
                                                 b.x = w.x - en.getValue().x;
                                                 b.y = w.y - en.getValue().y;
                                          }
                                   } else if (selectedBead != null) {
                                          selectedBead.x = w.x - dragOffsetX;
                                          selectedBead.y = w.y - dragOffsetY;
                                   }
                                   redraw();
                                   break;

                            case ROTATE_BEAD: {
                                   if (selectedBead == null) {
                                          break;
                                   }
                                   double a = Math.atan2(w.y - selectedBead.y, w.x - selectedBead.x);
                                   double delta = a - dragStartAngle;
                                   selectedBead.rotation = dragStartBeadRotation + delta;
                                   // selectedBead.holeAngle = dragStartHoleAngle + delta;
                                   redraw();
                                   break;
                            }

                            case ROTATE_GROUP: {
                                   if (groupCenter == null) {
                                          break;
                                   }
                                   double cx = sX(groupCenter.x), cy = sY(groupCenter.y);
                                   double a = Math.atan2(e.getY() - cy, e.getX() - cx);
                                   double delta = a - groupDragStartAngle;
                                   double cos = Math.cos(delta), sin = Math.sin(delta);
                                   for (BeadInstance b : multiSelected) {
                                          Vec2 o = groupOrigPositions.get(b);
                                          if (o == null) {
                                                 continue;
                                          }
                                          double dx = o.x - groupCenter.x, dy = o.y - groupCenter.y;
                                          b.x = groupCenter.x + dx * cos - dy * sin;
                                          b.y = groupCenter.y + dx * sin + dy * cos;
                                          b.rotation = groupOrigRotations.get(b) + delta;
                                          // b.holeAngle = groupOrigHoleAngles.get(b) + delta;
                                   }
                                   redraw();
                                   break;
                            }
                            case MARQUEE:
                                   marqueeCurScreenX = e.getX();
                                   marqueeCurScreenY = e.getY();
                                   marqueeAdditive = e.isControlDown();
                                   redraw();
                                   break;
                            default:
                                   break;
                     }
              } else if (tool == Tool.ERASE) {
                     eraseAt(w.x, w.y);
              }
       }

       private void onReleased(MouseEvent e) {
              if (tool == Tool.HAND) {
                     dragMode = DragMode.NONE;
                     return;
              }
              if (trackOn) {
                     return;
              }

              if (tool == Tool.SELECT && dragMode != DragMode.NONE) {
                     switch (dragMode) {
                            case MOVE_BEAD:
                                   if (!dragGroupOffsets.isEmpty()) {
                                          for (BeadInstance b : dragGroupOffsets.keySet()) {
                                                 rebuildBeadPasses(b);
                                          }
                                          dragGroupOffsets.clear();
                                   } else {
                                          rebuildBeadPasses(selectedBead);
                                   }
                                   break;
                            case ROTATE_BEAD:
                                   rebuildBeadPasses(selectedBead);
                                   break;
                            case ROTATE_GROUP:
                                   for (BeadInstance b : multiSelected) {
                                          rebuildBeadPasses(b);
                                   }
                                   groupOrigPositions.clear();
                                   // groupOrigHoleAngles.clear();
                                   groupOrigRotations.clear();
                                   break;
                            case MARQUEE: {
                                   marqueeActive = false;

                                   // screen-space rectangle → world-space rectangle
                                   double x1 = Math.min(marqueeStartScreenX, marqueeCurScreenX);
                                   double y1 = Math.min(marqueeStartScreenY, marqueeCurScreenY);
                                   double x2 = Math.max(marqueeStartScreenX, marqueeCurScreenX);
                                   double y2 = Math.max(marqueeStartScreenY, marqueeCurScreenY);

                                   Vec2 tl = toWorld(x1, y1);
                                   Vec2 br = toWorld(x2, y2);
                                   double wx1 = Math.min(tl.x, br.x), wy1 = Math.min(tl.y, br.y);
                                   double wx2 = Math.max(tl.x, br.x), wy2 = Math.max(tl.y, br.y);

                                   // If it was just a click (tiny drag), treat as deselect (already done on press)
                                   boolean tiny = Math.abs(marqueeCurScreenX - marqueeStartScreenX) < 3
                                                 && Math.abs(marqueeCurScreenY - marqueeStartScreenY) < 3;
                                   if (!tiny) {
                                          java.util.Set<BeadInstance> added = new java.util.HashSet<>();
                                          for (BeadInstance b : project.beads) {
                                                 if (b.x >= wx1 && b.x <= wx2 && b.y >= wy1 && b.y <= wy2) {
                                                        added.add(b);
                                                 }
                                          }
                                          // replace or add based on Ctrl (Ctrl state is not available here,
                                          // so we use: if the current multiSelected is empty we replace anyway)
                                          // For a "replace" vs "add" behaviour we store it on press:
                                          if (!marqueeAdditive) {
                                                 multiSelected.clear();
                                          }
                                          multiSelected.addAll(added);
                                          recomputeGroupCenter();
                                          if (!multiSelected.isEmpty()) {
                                                 selectedBead = multiSelected.get(0);
                                          }
                                   }
                                   redraw();
                                   break;
                            }
                            default:
                                   break;
                     }
                     dragMode = DragMode.NONE;
                     fresh();
              }
       }

       // ======================================================================
       // Geometry helpers — the single source of truth for handles
       // ======================================================================
       /**
        * Thread thickness derived from the smallest physical hole RADIUS among the
        * beads this thread passes through. A thread must fit through every hole it
        * enters, so diameter(thread) <= diameter(hole) = 2 * holeRadius.
        * Uses 80% of the largest possible diameter to leave clearance.
        * Falls back to the thread type's stored thickness when the thread has no
        * bead passes (a decorative line between waypoints only).
        */
       private double derivedThreadThickness(ThreadPath tp) {
              double minHoleRadius = Double.MAX_VALUE;
              for (ThreadPath.Pass p : tp.passes) {
                     if (!p.isBead())
                            continue;
                     BeadInstance b = findBead(p.beadId);
                     if (b == null)
                            continue;
                     BeadType t = typeById.get(b.typeId);
                     if (t == null)
                            continue;
                     double r = t.effectiveHoleRadius();
                     if (r < minHoleRadius)
                            minHoleRadius = r;
              }
              if (minHoleRadius == Double.MAX_VALUE) {
                     ThreadType tt = threadTypeById.get(tp.typeId);
                     return tt != null ? tt.thickness : 2;
              }
              return (2 * minHoleRadius) * 0.8;
       }

       /** Screen-space centre of the per-bead rotate handle. */
       private Vec2 beadHandleScreen(BeadInstance b, BeadType t) {
              double sx = sX(b.x), sy = sY(b.y);
              double r = t.size * zoom;
              double a = b.rotation; // hole rotates with bead, both aligned
              double len = r + HANDLE_DIST;
              return new Vec2(sx + Math.cos(a) * len, sy + Math.sin(a) * len);
       }

       /** Screen-space centre of the group rotate handle. */
       private Vec2 groupHandleScreen() {
              if (groupCenter == null) {
                     return null;
              }
              double minY = Double.MAX_VALUE;
              for (BeadInstance b : multiSelected) {
                     BeadType t = typeById.get(b.typeId);
                     if (t == null) {
                            continue;
                     }
                     minY = Math.min(minY, b.y - t.size);
              }
              if (minY == Double.MAX_VALUE) {
                     return null;
              }
              double gsx = sX(groupCenter.x);
              double gsy1 = sY(minY) - GROUP_GAP;
              return new Vec2(gsx, gsy1 - GROUP_HANDLE);
       }

       private boolean isOnBeadHandle(double sx, double sy) {
              BeadType t = typeById.get(selectedBead.typeId);
              if (t == null) {
                     return false;
              }
              Vec2 h = beadHandleScreen(selectedBead, t);
              return Math.hypot(sx - h.x, sy - h.y) <= HANDLE_R + 4;
       }

       private boolean isOnGroupHandle(double sx, double sy) {
              Vec2 h = groupHandleScreen();
              return h != null && Math.hypot(sx - h.x, sy - h.y) <= HANDLE_R + 4;
       }

       private void recomputeGroupCenter() {
              if (multiSelected.size() < 2) {
                     groupCenter = null;
                     return;
              }
              double cx = 0, cy = 0;
              for (BeadInstance b : multiSelected) {
                     cx += b.x;
                     cy += b.y;
              }
              groupCenter = new Vec2(cx / multiSelected.size(), cy / multiSelected.size());
       }

       private Vec2 toWorld(double sx, double sy) {
              return new Vec2((sx - panX) / zoom, (sy - panY) / zoom);
       }

       private double sX(double wx) {
              return wx * zoom + panX;
       }

       private double sY(double wy) {
              return wy * zoom + panY;
       }

       private static double clamp(double v, double lo, double hi) {
              return v < lo ? lo : (v > hi ? hi : v);
       }

       private CellInstance instanceOf(BeadInstance b) {
              for (CellInstance ci : project.cellInstances) {
                     if (ci.beads.contains(b)) {
                            return ci;
                     }
              }
              return null;
       }

       private void selectInstance(CellInstance ci) {
              multiSelected.clear();
              multiSelected.addAll(ci.beads);
              selectedBead = ci.beads.isEmpty() ? null : ci.beads.get(0);
              recomputeGroupCenter();
              redraw();
       }

       // ======================================================================
       // Dropping
       // ======================================================================

       private boolean dropBead(String typeId, Vec2 w) {
              BeadType t = typeById.get(typeId);
              if (t == null) {
                     return false;
              }
              project.beads.add(new BeadInstance("b" + System.nanoTime(), typeId, w.x, w.y));
              fresh();
              return true;
       }

       private boolean dropCell(String cellId, Vec2 w) {
              BaseCell cell = findCell(cellId);
              if (cell == null) {
                     return false;
              }
              CellInstance ci = CellTiler.instantiate(cell, w.x, w.y);
              project.cellInstances.add(ci);
              flattenInstanceIntoProject(ci);
              fresh();
              return true;
       }

       private BaseCell findCell(String id) {
              for (BaseCell c : project.cells) {
                     if (c.id.equals(id)) {
                            return c;
                     }
              }
              return null;
       }

       private void flattenInstanceIntoProject(CellInstance ci) {
              project.beads.addAll(ci.beads);
              if (ci.internalThread != null) {
                     project.threads.add(ci.internalThread);
              }
       }

       private void indexTypes() {
              typeById.clear();
              for (BeadType t : project.beadTypes) {
                     typeById.put(t.id, t);
              }
              threadTypeById.clear();
              for (ThreadType t : project.threadTypes) {
                     threadTypeById.put(t.id, t);
              }
       }

       // ======================================================================
       // Hit-testing / threading
       // ======================================================================

       private BeadInstance beadAt(double wx, double wy) {
              for (int i = project.beads.size() - 1; i >= 0; i--) {
                     BeadInstance b = project.beads.get(i);
                     BeadType t = typeById.get(b.typeId);
                     if (t == null) {
                            continue;
                     }
                     double dx = wx - b.x, dy = wy - b.y;
                     if (dx * dx + dy * dy <= t.size * t.size) {
                            return b;
                     }
              }
              return null;
       }

       private void bringToFront(BeadInstance hit) {
              if (project.beads.remove(hit)) {
                     project.beads.add(hit);
                     return;
              }
              for (CellInstance ci : project.cellInstances) {
                     if (ci.beads.remove(hit)) {
                            ci.beads.add(hit);
                            return;
                     }
              }
       }

       private void appendPass(double x, double y, boolean finish) {
              ThreadPath.Pass prev = activeThread.passes.isEmpty()
                            ? null
                            : activeThread.passes.get(activeThread.passes.size() - 1);
              Vec2 from = prev == null ? null : prev.exit;

              BeadInstance b = beadAt(x, y);
              if (b != null) {
                     BeadType t = typeById.get(b.typeId);
                     activeThread.passes.add(ThreadRouter.passThrough(b, t, from));
              } else if (finish) {
                     Vec2 p = new Vec2(x, y);
                     activeThread.passes.add(new ThreadPath.Pass(null, p, p));
              }
              fresh();
       }

       private void rebuildBeadPasses(BeadInstance bead) {
              if (bead == null) {
                     return;
              }
              BeadType t = typeById.get(bead.typeId);
              if (t == null) {
                     return;
              }
              for (ThreadPath tp : project.threads) {
                     for (int i = 0; i < tp.passes.size(); i++) {
                            ThreadPath.Pass p = tp.passes.get(i);
                            if (p.beadId == null || !p.beadId.equals(bead.id)) {
                                   continue;
                            }
                            Vec2 ref = previousBeadExit(tp, i);
                            if (ref == null) {
                                   ref = nextBeadEntry(tp, i);
                            }
                            ThreadPath.Pass fresh = ThreadRouter.passThrough(bead, t, ref);
                            p.point = fresh.point;
                            p.exit = fresh.exit;
                     }
              }
       }

       private void reorientPasses(ThreadPath tp) {
              for (int i = 0; i < tp.passes.size(); i++) {
                     ThreadPath.Pass p = tp.passes.get(i);
                     if (!p.isBead()) {
                            continue;
                     }
                     BeadInstance b = findBead(p.beadId);
                     if (b == null) {
                            continue;
                     }
                     BeadType t = typeById.get(b.typeId);
                     if (t == null) {
                            continue;
                     }
                     Vec2 ref = previousBeadExit(tp, i);
                     if (ref == null) {
                            ref = nextBeadEntry(tp, i);
                     }
                     ThreadPath.Pass fresh = ThreadRouter.passThrough(b, t, ref);
                     p.point = fresh.point;
                     p.exit = fresh.exit;
              }
       }

       private Vec2 previousBeadExit(ThreadPath tp, int index) {
              for (int j = index - 1; j >= 0; j--) {
                     ThreadPath.Pass q = tp.passes.get(j);
                     if (q.isBead()) {
                            return q.exit;
                     }
              }
              return null;
       }

       private Vec2 nextBeadEntry(ThreadPath tp, int index) {
              for (int j = index + 1; j < tp.passes.size(); j++) {
                     ThreadPath.Pass q = tp.passes.get(j);
                     if (q.isBead()) {
                            return q.point;
                     }
              }
              return null;
       }

       private BeadInstance findBead(String id) {
              for (BeadInstance b : project.beads) {
                     if (b.id.equals(id)) {
                            return b;
                     }
              }
              return null;
       }

       private void eraseAt(double wx, double wy) {
              double tol = 10 / zoom;
              for (int i = project.threads.size() - 1; i >= 0; i--) {
                     ThreadPath tp = project.threads.get(i);
                     if (distToThread(tp, wx, wy) <= tol) {
                            project.threads.remove(i);
                            fresh();
                            return;
                     }
              }
       }

       private static double distToThread(ThreadPath tp, double x, double y) {
              double best = Double.MAX_VALUE;
              Vec2 cursor = null;
              for (ThreadPath.Pass p : tp.passes) {
                     if (cursor != null) {
                            best = Math.min(best, distToSeg(x, y, cursor.x, cursor.y, p.point.x, p.point.y));
                     }
                     best = Math.min(best, distToSeg(x, y, p.point.x, p.point.y, p.exit.x, p.exit.y));
                     cursor = p.exit;
              }
              return best;
       }

       private static double distToSeg(double px, double py, double ax, double ay, double bx, double by) {
              double vx = bx - ax, vy = by - ay, wx = px - ax, wy = py - ay;
              double L2 = vx * vx + vy * vy;
              if (L2 == 0) {
                     return Math.hypot(px - ax, py - ay);
              }
              double t = Math.max(0, Math.min(1, (wx * vx + wy * vy) / L2));
              return Math.hypot(px - (ax + t * vx), py - (ay + t * vy));
       }

       private void trackClick(double wx, double wy) {
              if (trackThread == null) {
                     return;
              }
              for (int i = 0; i < trackThread.passes.size(); i++) {
                     ThreadPath.Pass p = trackThread.passes.get(i);
                     if (Math.hypot(wx - p.point.x, wy - p.point.y) <= 14 / zoom) {
                            trackPass = i;
                            redraw();
                            return;
                     }
              }
              BeadInstance b = beadAt(wx, wy);
              if (b == null) {
                     return;
              }
              int bestI = -1;
              double bestD = Double.MAX_VALUE;
              for (int i = 0; i < trackThread.passes.size(); i++) {
                     ThreadPath.Pass p = trackThread.passes.get(i);
                     if (b.id.equals(p.beadId)) {
                            double d = Math.hypot(wx - b.x, wy - b.y);
                            if (d < bestD) {
                                   bestD = d;
                                   bestI = i;
                            }
                     }
              }
              if (bestI >= 0) {
                     trackPass = bestI;
                     redraw();
              }
       }

       private void fireChanged() {
              if (onChanged != null) {
                     onChanged.run();
              }
       }

       // ======================================================================
       // Rendering (screen-space only; no g.scale for the camera)
       // ======================================================================

       public void redraw() {
              GraphicsContext g = canvas.getGraphicsContext2D();
              double W = canvas.getWidth(), H = canvas.getHeight();

              g.setFill(Color.web("#1e1e22"));
              g.fillRect(0, 0, W, H);

              g.setStroke(Color.web("#2a2a30"));
              g.setLineWidth(1);
              for (double x = 0; x < W; x += 40) {
                     g.strokeLine(x, 0, x, H);
              }
              for (double y = 0; y < H; y += 40) {
                     g.strokeLine(0, y, W, y);
              }

              if (trackOn) {
                     drawTrackMode(g);
              } else if (project.bulbOn) {
                     drawBulbMode(g);
              } else {
                     drawNormalMode(g);
              }
       }

       private void drawNormalMode(GraphicsContext g) {
              for (ThreadPath tp : project.threads) {
                     drawThread(g, tp, false);
              }
              for (BeadInstance b : project.beads) {
                     BeadType t = typeById.get(b.typeId);
                     if (t != null) {
                            drawBeadAt(g, t, b);
                     }
              }
              for (BeadInstance b : multiSelected) {
                     drawRing(g, b, Color.web("#2ecc71"));
              }

              if (multiSelected.size() >= 2) {
                     drawGroupBounding(g);
              }
              if (selectedBead != null && tool == Tool.SELECT) {
                     drawHandles(g, selectedBead);
              }
              if (marqueeActive) {
                     double x1 = Math.min(marqueeStartScreenX, marqueeCurScreenX);
                     double y1 = Math.min(marqueeStartScreenY, marqueeCurScreenY);
                     double w = Math.abs(marqueeCurScreenX - marqueeStartScreenX);
                     double h = Math.abs(marqueeCurScreenY - marqueeStartScreenY);
                     g.setStroke(Color.web("#4aa3ff"));
                     g.setLineWidth(1.5);
                     g.setLineDashes(6, 6);
                     g.setFill(Color.web("#4aa3ff", 0.10));
                     g.fillRect(x1, y1, w, h);
                     g.strokeRect(x1, y1, w, h);
                     g.setLineDashes(null);
              }
       }

       private void drawGroupBounding(GraphicsContext g) {
              recomputeGroupCenter();
              double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
              for (BeadInstance b : multiSelected) {
                     BeadType t = typeById.get(b.typeId);
                     if (t == null) {
                            continue;
                     }
                     minX = Math.min(minX, b.x - t.size);
                     minY = Math.min(minY, b.y - t.size);
                     maxX = Math.max(maxX, b.x + t.size);
                     maxY = Math.max(maxY, b.y + t.size);
              }
              double sx1 = sX(minX), sy1 = sY(minY), sx2 = sX(maxX), sy2 = sY(maxY);
              g.setStroke(Color.web("#2ecc71"));
              g.setLineWidth(1.5);
              g.setLineDashes(6, 6);
              g.strokeRect(sx1 - GROUP_GAP, sy1 - GROUP_GAP,
                            (sx2 - sx1) + 2 * GROUP_GAP, (sy2 - sy1) + 2 * GROUP_GAP);
              g.setLineDashes(null);

              Vec2 h = groupHandleScreen();
              if (h == null) {
                     return;
              }
              g.setStroke(Color.web("#2ecc71"));
              g.strokeLine(h.x, h.y, h.x, sy1 - GROUP_GAP);
              g.setFill(Color.web("#2ecc71"));
              g.fillOval(h.x - HANDLE_R, h.y - HANDLE_R, 2 * HANDLE_R, 2 * HANDLE_R);
       }

       private void drawBeadAt(GraphicsContext g, BeadType t, BeadInstance b) {
              double sx = sX(b.x), sy = sY(b.y);
              double r = t.size * zoom;

              g.save();
              g.translate(sx, sy);
              g.rotate(Math.toDegrees(b.rotation));

              Color base = Color.web(t.color).deriveColor(0, 1, 0.5 + t.brightness * 0.7, 1);
              double spec = "metallic".equals(t.finish) ? 1.0 : ("glossy".equals(t.finish) ? 0.85 : 0.55);
              RadialGradient grad = new RadialGradient(
                            0, 0, 0.35, 0.35, 0.75, true, CycleMethod.NO_CYCLE,
                            new Stop(0.0, base.interpolate(Color.WHITE, spec)),
                            new Stop(0.7, base),
                            new Stop(1.0, base.deriveColor(0, 1, 0.55, 1)));
              g.setFill(grad);
              g.setStroke(base.deriveColor(0, 1, 0.45, 1));
              g.setLineWidth(1.2);

              switch (t.shape) {
                     case "cube":
                            g.fillRoundRect(-r, -r, 2 * r, 2 * r, r * 0.25, r * 0.25);
                            g.strokeRoundRect(-r, -r, 2 * r, 2 * r, r * 0.25, r * 0.25);
                            break;
                     case "tube":
                            g.fillRoundRect(-r, -r * 0.6, 2 * r, 1.2 * r, r * 0.5, r * 0.5);
                            g.strokeRoundRect(-r, -r * 0.6, 2 * r, 1.2 * r, r * 0.5, r * 0.5);
                            break;
                     case "oval":
                            g.fillOval(-r, -r * 0.7, 2 * r, 1.4 * r);
                            g.strokeOval(-r, -r * 0.7, 2 * r, 1.4 * r);
                            break;
                     default:
                            g.fillOval(-r, -r, 2 * r, 2 * r);
                            g.strokeOval(-r, -r, 2 * r, 2 * r);
              }

              // hole slot — relative to bead body
              g.save();
              // g.rotate(Math.toDegrees(b.holeAngle - b.rotation));
              g.setStroke(Color.rgb(0, 0, 0, 0.55));
              g.setLineWidth(Math.max(2, r * 0.18));
              g.strokeLine(-r * 0.55, 0, r * 0.55, 0);
              g.restore();

              g.restore();
       }

       private void drawThread(GraphicsContext g, ThreadPath tp, boolean highlight) {
              ThreadType tt = threadTypeById.get(tp.typeId);
              Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
              double w = derivedThreadThickness(tp);

              g.setStroke(col);
              g.setLineWidth(highlight ? w + 1 : w);
              g.setLineCap(StrokeLineCap.ROUND);
              g.setLineJoin(StrokeLineJoin.ROUND);

              Vec2 cursor = null;
              for (ThreadPath.Pass p : tp.passes) {
                     double px = sX(p.point.x), py = sY(p.point.y);
                     double ex = sX(p.exit.x), ey = sY(p.exit.y);
                     if (cursor != null) {
                            g.strokeLine(cursor.x, cursor.y, px, py);
                     }
                     if (p.isBead()) {
                            g.strokeLine(px, py, ex, ey);
                     }
                     cursor = new Vec2(ex, ey);
              }
       }

       private void drawRing(GraphicsContext g, BeadInstance b, Color c) {
              BeadType t = typeById.get(b.typeId);
              if (t == null) {
                     return;
              }
              double sx = sX(b.x), sy = sY(b.y), r = t.size * zoom + 4;
              g.setStroke(c);
              g.setLineWidth(2);
              g.strokeOval(sx - r, sy - r, 2 * r, 2 * r);
       }

       private void drawHandles(GraphicsContext g, BeadInstance b) {
              BeadType t = typeById.get(b.typeId);
              if (t == null) {
                     return;
              }
              double sx = sX(b.x), sy = sY(b.y), r = t.size * zoom;

              // selection ring
              g.setStroke(Color.web("#ffd54a"));
              g.setLineWidth(2);
              g.setLineDashes(4, 4);
              g.strokeOval(sx - r - 6, sy - r - 6, 2 * r + 12, 2 * r + 12);
              g.setLineDashes(null);

              // handle line + dot, drawn along the same axis the hit-test uses
              double a = b.rotation;
              double len = r + HANDLE_DIST;
              double hx = sx + Math.cos(a) * len;
              double hy = sy + Math.sin(a) * len;

              g.setStroke(Color.web("#4aa3ff"));
              g.setLineWidth(1.5);
              g.strokeLine(sx + Math.cos(a) * r, sy + Math.sin(a) * r, hx, hy);

              g.setFill(Color.web("#4aa3ff"));
              g.fillOval(hx - HANDLE_R, hy - HANDLE_R, 2 * HANDLE_R, 2 * HANDLE_R);
       }

       private void drawBulbMode(GraphicsContext g) {
              for (BeadInstance b : project.beads) {
                     BeadType t = typeById.get(b.typeId);
                     if (t == null) {
                            continue;
                     }
                     double sx = sX(b.x), sy = sY(b.y), r = t.size * zoom;
                     g.setFill(Color.rgb(255, 255, 255, 0.06));
                     g.fillOval(sx - r, sy - r, 2 * r, 2 * r);
                     g.setStroke(Color.rgb(255, 255, 255, 0.22));
                     g.setLineWidth(1);
                     g.strokeOval(sx - r, sy - r, 2 * r, 2 * r);
              }
              for (ThreadPath tp : project.threads) {
                     ThreadType tt = threadTypeById.get(tp.typeId);
                     Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
                     g.setStroke(col);
                     g.setLineWidth(derivedThreadThickness(tp) + 3);
                     g.setLineCap(StrokeLineCap.ROUND);
                     g.setFill(col);
                     for (ThreadPath.Pass p : tp.passes) {
                            if (!p.isBead()) {
                                   continue;
                            }
                            double px = sX(p.point.x), py = sY(p.point.y);
                            double ex = sX(p.exit.x), ey = sY(p.exit.y);
                            g.strokeLine(px, py, ex, ey);
                            g.fillOval(px - 3, py - 3, 6, 6);
                            g.fillOval(ex - 3, ey - 3, 6, 6);
                     }
              }
       }

       private void drawTrackMode(GraphicsContext g) {
              for (BeadInstance b : project.beads) {
                     BeadType t = typeById.get(b.typeId);
                     if (t == null) {
                            continue;
                     }
                     double sx = sX(b.x), sy = sY(b.y), r = t.size * zoom;
                     g.setStroke(Color.rgb(255, 255, 255, 0.18));
                     g.setLineWidth(1);
                     g.strokeOval(sx - r, sy - r, 2 * r, 2 * r);
              }
              if (trackThread == null || trackThread.passes.isEmpty()) {
                     return;
              }

              ThreadType tt = threadTypeById.get(trackThread.typeId);
              Color col = tt != null ? Color.web(tt.color) : Color.WHITE;
              double w = derivedThreadThickness(trackThread);

              ThreadPath.Pass start = trackThread.passes.get(0);
              double ssx = sX(start.point.x), ssy = sY(start.point.y);
              g.setFill(Color.web("#2ecc71"));
              g.fillOval(ssx - 6, ssy - 6, 12, 12);

              int cur = Math.max(0, Math.min(trackPass, trackThread.passes.size() - 1));
              int nxt = Math.min(cur + 1, trackThread.passes.size() - 1);
              ThreadPath.Pass cp = trackThread.passes.get(cur);
              ThreadPath.Pass np = trackThread.passes.get(nxt);

              double cex = sX(cp.exit.x), cey = sY(cp.exit.y);
              double npx = sX(np.point.x), npy = sY(np.point.y);
              g.setStroke(col);
              g.setLineWidth(w + 1.5);
              g.strokeLine(cex, cey, npx, npy);
              if (np.isBead()) {
                     g.strokeLine(npx, npy, sX(np.exit.x), sY(np.exit.y));
              }

              for (int i = 0; i < trackThread.passes.size(); i++) {
                     ThreadPath.Pass p = trackThread.passes.get(i);
                     double px = sX(p.point.x), py = sY(p.point.y);
                     Color bg = (i == cur) ? Color.web("#ffd54a")
                                   : (i == nxt) ? Color.web("#4aa3ff")
                                                 : Color.rgb(255, 255, 255, 0.22);
                     g.setFill(bg);
                     g.fillOval(px - 10, py - 10, 20, 20);
                     g.setFill(Color.web("#1e1e22"));
                     g.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
                     String s = String.valueOf(i + 1);
                     g.fillText(s, px - s.length() * 3.6, py + 4);
              }
       }

}
