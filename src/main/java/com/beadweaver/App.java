package com.beadweaver;

import com.beadweaver.model.Project;
import com.beadweaver.model.ProjectFactory;
import com.beadweaver.view.CanvasView;
import com.beadweaver.view.SidebarView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

public class App extends Application {
    @Override
    public void start(Stage stage) {
        Project project = ProjectFactory.newDefault();

        CanvasView canvas = new CanvasView(project);
        SidebarView sidebar = new SidebarView(project, canvas);
        canvas.setOnChanged(canvas::redraw);

        BorderPane root = new BorderPane();
        root.setLeft(sidebar);
        root.setCenter(canvas);

        Scene scene = new Scene(root, 1200, 760);
        scene.getStylesheets().add(
                App.class.getResource("/com/beadweaver/style.css").toExternalForm());

        stage.setTitle("BeadWeaver");
        stage.setScene(scene);
        stage.show();

        // center the canvas in the available area
//        canvas.widthProperty().bind(
//                javafx.beans.binding.Bindings.createDoubleBinding(
//                        () -> scene.getWidth() - sidebar.getWidth(),
//                        scene.widthProperty(), sidebar.widthProperty()));
//        canvas.heightProperty().bind(scene.heightProperty());
    }

    public static void main(String[] args) {
        launch(args);
    }
}