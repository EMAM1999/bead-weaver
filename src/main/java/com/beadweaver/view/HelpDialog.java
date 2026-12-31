package com.beadweaver.view;

import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

public final class HelpDialog {
    private HelpDialog() {
    }

    public static void show() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("BeadWeaver — User Guide");
        dialog.setHeaderText("Quick guide");

        TextArea ta = new TextArea(HELP_TEXT);
        ta.setEditable(false);
        ta.setWrapText(true);
        ta.setPrefColumnCount(60);
        ta.setPrefRowCount(24);

        ScrollPane sp = new ScrollPane(ta);
        sp.setFitToWidth(true);
        sp.setFitToHeight(true);
        sp.setPrefSize(620, 480);

        dialog.getDialogPane().setContent(sp);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private static final String HELP_TEXT = "BEADWEAVER — USER GUIDE\n" +
            "========================\n\n" +
            "TOOLS (footer bar + sidebar tabs)\n" +
            "  Pen (✏)      Thread tool. Click beads in order to thread them.\n" +
            "  Eraser (⌫)   Click/drag near a thread to delete it.\n" +
            "  Select (↖)   Click a bead to select/move. Ctrl+click toggles multi-select.\n" +
            "               Drag on empty canvas for rubber-band selection.\n" +
            "               Click a cell-instance bead to select the whole instance.\n" +
            "  Hand (✋)     Drag to pan. Scroll wheel zooms (10%–200%).\n" +
            "  Connect (🔗)  Click a bead in thread A, then a bead in thread B — merges them.\n\n" +
            "THREADING\n" +
            "  1. Thread tab → pick a thread type (color).\n" +
            "  2. Click beads in the order the thread should visit them.\n" +
            "  3. Alt+click on empty canvas adds a free waypoint (bend).\n" +
            "  4. Right-click anywhere, or click Finish, to end the thread.\n" +
            "  • A bead can be threaded multiple times (passes are numbered).\n" +
            "  • Moving/rotating a bead re-routes its passes through the hole.\n\n" +
            "BEADS\n" +
            "  • Drag a bead chip from the Beads tab onto the canvas.\n" +
            "  • Select a bead → drag the blue handle to rotate it (hole follows).\n" +
            "  • Ctrl+click toggles individual beads; drag any selected bead to move\n" +
            "    the whole group rigidly.\n" +
            "  • Delete key removes selected beads and splices the thread: prev bead\n" +
            "    connects directly to next bead.\n\n" +
            "BASE CELLS & TILING\n" +
            "  • Select beads (Ctrl+click, or rubber-band) → Cell tab → Create cell.\n" +
            "  • Drag a cell from the library onto the canvas to place one instance.\n" +
            "  • Or use Grid / Radial tiling with the current selection.\n" +
            "  • A cell's internal thread is copied into each instance, rewired to\n" +
            "    the instance's beads.\n\n" +
            "VIEWS\n" +
            "  💡 Show thread only — x-ray: only thread segments inside bead holes.\n" +
            "  🔎 Track thread       — step through passes; only current→next is solid,\n" +
            "                           pass numbers shown on every pass.\n" +
            "  Minimap (right)       — yellow frame shows the main view's viewport.\n" +
            "                           Click inside the minimap to jump there.\n\n" +
            "FILE\n" +
            "  File → New / Open / Save / Save As…  (.beadproj JSON)\n" +
            "  Ctrl+Z undo, Ctrl+Y redo (up to 50 steps).\n\n" +
            "EXTRACT\n" +
            "  Export → As PNG            — snapshot of the current canvas.\n" +
            "  Export → Component details — list of bead/thread types, counts,\n" +
            "                               and the derived thread thickness.\n\n" +
            "THREAD THICKNESS\n" +
            "  Threads no longer carry a fixed thickness. The exported details\n" +
            "  derive the thickness from the smallest bead hole in use — the\n" +
            "  thread must fit through every hole it passes.\n";
}