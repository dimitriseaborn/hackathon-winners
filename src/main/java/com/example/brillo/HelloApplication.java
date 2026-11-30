package com.example.brillo;

import com.example.brillo.brioAPI.API;
import com.example.brillo.brioAPI.APIWithDummyEvaluation;
import com.example.brillo.brioAPI.AuthHandler;
import com.example.brillo.brioAPI.BrioAPI;
import com.example.brillo.brioAPI.CachedAPI;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        try (AuthHandler authHandler = new AuthHandler()) {
            authHandler.askUserForAuthToken();
            //BrioAPI api = new APIWithDummyEvaluation(new API(authHandler.getToken()));
            BrioAPI api = new CachedAPI(new API(authHandler.getToken()));

            FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("espace_etudiant.fxml"));
            Scene scene = new Scene(fxmlLoader.load(), 1240, 820);
            HelloController controller = fxmlLoader.getController();
            controller.setApi(api);
            controller.init_controlleur();

            stage.setTitle("Study Flow");
            stage.setScene(scene);
            stage.setMinHeight(820);
            stage.show();
            controller.ajusterLargeurMinimale();
        }
    }
}
