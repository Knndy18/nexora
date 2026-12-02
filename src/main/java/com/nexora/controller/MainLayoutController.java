package com.nexora.controller;

import com.nexora.auth.SesionActual;
import com.nexora.model.Usuario;
import com.nexora.service.AuditoriaService;
import com.nexora.service.UsuarioService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;

public class MainLayoutController implements Initializable {

    @FXML private StackPane contentArea;
    @FXML private Label lblUsuario;
    @FXML private Label lblRol;
    @FXML private Button btnDashboard;
    @FXML private Button btnPos;
    @FXML private Button btnProductos;
    @FXML private Button btnCategorias;
    @FXML private Button btnCompras;
    @FXML private Button btnProveedores;
    @FXML private Button btnInventario;
    @FXML private Button btnReportes;
    @FXML private Button btnUsuarios;
    @FXML private Button btnAlertas;
    @FXML private Button btnConfiguracion;
    @FXML private Button btnCampana;

    private Button botonActivo;
    private final Map<String, Node> vistasCacheadas = new HashMap<>();
    private final UsuarioService usuarioService = new UsuarioService();
    private final AuditoriaService auditoriaService = new AuditoriaService();

    private static MainLayoutController instancia;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        instancia = this;

        Usuario usuario = SesionActual.getUsuario().orElse(null);
        if (usuario == null) {
            cerrarSesion();
            return;
        }

        lblUsuario.setText(usuario.getNombreCompleto());
        lblRol.setText(usuario.getRol().name());

        configurarPermisos(usuario);
        mostrarDashboard();
        actualizarCampana();
    }

    private void configurarPermisos(Usuario usuario) {
        boolean admin = usuario.esAdministrador();
        btnUsuarios.setVisible(admin);
        btnUsuarios.setManaged(admin);
        btnCategorias.setVisible(admin);
        btnCategorias.setManaged(admin);
        btnCompras.setVisible(admin);
        btnCompras.setManaged(admin);
        btnProveedores.setVisible(admin);
        btnProveedores.setManaged(admin);
        btnInventario.setVisible(admin);
        btnInventario.setManaged(admin);
        btnReportes.setVisible(admin);
        btnReportes.setManaged(admin);
        btnProductos.setDisable(!admin && !usuario.esAdministrador());
        btnAlertas.setVisible(true);
        btnAlertas.setManaged(true);
        btnConfiguracion.setVisible(admin);
        btnConfiguracion.setManaged(admin);
    }

    @FXML public void mostrarDashboard() { cargarVistaRecargando("/views/dashboard.fxml", btnDashboard); }
    @FXML public void mostrarPOS() { cargarVistaRecargando("/views/pos.fxml", btnPos); }
    @FXML public void mostrarProductos() { exigirAdministrador(); cargarVistaRecargando("/views/productos.fxml", btnProductos); }
    @FXML public void mostrarCategorias() { exigirAdministrador(); cargarVistaRecargando("/views/categorias.fxml", btnCategorias); }
    @FXML public void mostrarCompras() { exigirAdministrador(); cargarVistaRecargando("/views/compras.fxml", btnCompras); }
    @FXML public void mostrarProveedores() { exigirAdministrador(); cargarVistaRecargando("/views/proveedores.fxml", btnProveedores); }
    @FXML public void mostrarInventario() { exigirAdministrador(); cargarVistaRecargando("/views/inventario.fxml", btnInventario); }
    @FXML public void mostrarReportes() { exigirAdministrador(); cargarVistaRecargando("/views/reportes.fxml", btnReportes); }
    @FXML public void mostrarUsuarios() { exigirAdministrador(); cargarVistaRecargando("/views/usuarios.fxml", btnUsuarios); }
    @FXML public void mostrarAlertas() { cargarVistaRecargando("/views/alertas.fxml", btnAlertas); }
    @FXML public void mostrarConfiguracion() { exigirAdministrador(); cargarVistaRecargando("/views/configuracion.fxml", btnConfiguracion); }

    @FXML
    public void cambiarPassword() {
        Usuario usuario = SesionActual.getUsuario().orElseThrow();
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Cambiar contraseña");
        dialog.setHeaderText(null);

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(18));
        PasswordField actual = new PasswordField();
        PasswordField nueva = new PasswordField();
        PasswordField confirmar = new PasswordField();
        grid.addRow(0, new Label("Contraseña actual:"), actual);
        grid.addRow(1, new Label("Nueva contraseña:"), nueva);
        grid.addRow(2, new Label("Confirmar:"), confirmar);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(resultado -> {
            if (resultado == ButtonType.OK) {
                try {
                    if (!nueva.getText().equals(confirmar.getText())) {
                        throw new IllegalArgumentException("Las contraseñas nuevas no coinciden.");
                    }
                    usuarioService.cambiarPassword(usuario.getId(), actual.getText(), nueva.getText());
                    auditoriaService.registrar("CAMBIAR_PASSWORD", "usuario", usuario.getId(), "Contraseña cambiada");
                    mostrarMensaje(Alert.AlertType.INFORMATION, "Contraseña actualizada", "La contraseña se cambió correctamente.");
                } catch (Exception e) {
                    mostrarMensaje(Alert.AlertType.ERROR, "No se pudo cambiar", e.getMessage());
                }
            }
        });
    }

    @FXML
    public void cerrarSesion() {
        SesionActual.getUsuario().ifPresent(usuario ->
                auditoriaService.registrar("CIERRE_SESION", "usuario", usuario.getId(), "Cierre de sesión"));
        SesionActual.cerrar();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) contentArea.getScene().getWindow();
            Scene scene = new Scene(root, 1200, 750);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);
            stage.setMinWidth(720);
            stage.setMinHeight(620);
        } catch (IOException e) {
            throw new RuntimeException("No se pudo cerrar la sesión: " + e.getMessage(), e);
        }
    }

    private void exigirAdministrador() {
        if (!SesionActual.esAdministrador()) {
            throw new SecurityException("Se requieren permisos de administrador.");
        }
    }

    private void cargarVistaRecargando(String fxmlPath, Button navBtn) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Node vista = loader.load();
            vistasCacheadas.put(fxmlPath, vista);
            contentArea.getChildren().setAll(vista);
            actualizarEstiloBoton(navBtn);
        } catch (IOException e) {
            throw new RuntimeException("No se pudo cargar la vista: " + fxmlPath, e);
        }
    }

    private void actualizarEstiloBoton(Button navBtn) {
        if (botonActivo != null) botonActivo.getStyleClass().remove("nav-button-active");
        if (navBtn != null) {
            navBtn.getStyleClass().add("nav-button-active");
            botonActivo = navBtn;
        }
    }

    private void mostrarMensaje(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo, mensaje, ButtonType.OK);
        alert.setTitle(titulo); alert.setHeaderText(null); alert.showAndWait();
    }

    @FXML public void mostrarPanelAlertas() {
        actualizarCampana();
        mostrarAlertas();
    }

    private void actualizarCampana() {
        int total = new com.nexora.service.AlertaVencimientoService().listarIncidencias().size();
        btnCampana.setText("Alertas: " + total);
    }

    public static MainLayoutController getInstancia() {
        return instancia;
    }

    public static void setInstancia(MainLayoutController instancia) {
        MainLayoutController.instancia = instancia;
    }

    public static void abrirCentroAlertas() {
        if (instancia != null) instancia.mostrarAlertas();
    }
}
