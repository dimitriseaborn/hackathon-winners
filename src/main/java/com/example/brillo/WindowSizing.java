package com.example.brillo;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

public final class WindowSizing {
    private WindowSizing() {
    }

    public static void ajusterLargeurMinimale(Stage stage, Region contenu) {
        Platform.runLater(() -> {
            Scene scene = stage.getScene();
            if (scene == null || contenu.getScene() != scene) {
                return;
            }

            contenu.applyCss();
            contenu.layout();
            double largeurContenu = Math.max(contenu.minWidth(-1), contenu.prefWidth(-1));
            double largeurDecorations = Math.max(0, stage.getWidth() - scene.getWidth());
            stage.setMinWidth(Math.ceil(largeurContenu + largeurDecorations));
        });
    }
}