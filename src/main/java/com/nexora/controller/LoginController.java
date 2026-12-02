package com.nexora.controller;

import com.nexora.auth.SesionActual;
import com.nexora.model.Usuario;
import com.nexora.service.AuditoriaService;
import com.nexora.service.UsuarioService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {
    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtPassword;
    @FXML private TextField txtPasswordVisible;
    @FXML private Button btnMostrarPassword;
    @FXML private Label lblError;

    private final UsuarioService usuarioService = new UsuarioService();
    private final AuditoriaService auditoriaService = new AuditoriaService();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        txtUsuario.requestFocus();
    }

    @FXML
    public void iniciarSesion() {
        lblError.setVisible(false);
        lblError.setManaged(false);

        try {
            String password = txtPassword.isVisible()
                    ? txtPassword.getText()
                    : txtPasswordVisible.getText();
            Usuario usuario = usuarioService.iniciarSesion(txtUsuario.getText(), password);
            SesionActual.iniciar(usuario);
            auditoriaService.registrar("INICIO_SESION", "usuario", usuario.getId(), "Inicio de sesión exitoso");

            Stage stage = (Stage) txtUsuario.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/main_layout.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root, 1200, 750);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle("NEXORA — Gestión comercial");
            stage.setMinWidth(960);
            stage.setMinHeight(640);
        } catch (Exception e) {
            lblError.setText(e.getMessage());
            lblError.setVisible(true);
            lblError.setManaged(true);
        }
    }

    @FXML
    public void alternarPassword() {
        boolean mostrar = txtPassword.isVisible();
        if (mostrar) {
            txtPasswordVisible.setText(txtPassword.getText());
            txtPasswordVisible.setVisible(true);
            txtPasswordVisible.setManaged(true);
            txtPassword.setVisible(false);
            txtPassword.setManaged(false);
            btnMostrarPassword.setText("Ocultar");
        } else {
            txtPassword.setText(txtPasswordVisible.getText());
            txtPassword.setVisible(true);
            txtPassword.setManaged(true);
            txtPasswordVisible.setVisible(false);
            txtPasswordVisible.setManaged(false);
            btnMostrarPassword.setText("Mostrar");
        }
    }
}
