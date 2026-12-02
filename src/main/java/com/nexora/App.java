package com.nexora;

import com.nexora.util.DatabaseConnection;
import com.nexora.util.DatabaseInitializer;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Inicializar base de datos SQLite y seed inicial
            DatabaseInitializer.initialize();

            javafx.scene.text.Font.loadFont(getClass().getResourceAsStream("/fonts/Montserrat.ttf"), 12);
            // Cargar layout de inicio de sesión
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/login.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 1200, 750);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            primaryStage.setTitle("NEXORA — Gestión de inventario y ventas");
            primaryStage.getIcons().add(new javafx.scene.image.Image(getClass().getResourceAsStream("/images/logo.png")));
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(720);
            primaryStage.setMinHeight(620);

            primaryStage.setOnCloseRequest(e -> {
                DatabaseConnection.closeConnection();
            });

            primaryStage.show();
        } catch (Exception e) {
            System.err.println("Error al iniciar la aplicación NEXORA: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
