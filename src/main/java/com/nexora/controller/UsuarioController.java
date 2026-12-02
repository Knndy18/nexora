package com.nexora.controller;

import com.nexora.model.RolUsuario;
import com.nexora.model.Usuario;
import com.nexora.service.AuditoriaService;
import com.nexora.service.UsuarioService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class UsuarioController implements Initializable {
    @FXML private TableView<Usuario> tblUsuarios;
    @FXML private TableColumn<Usuario, String> colNombreUsuario;
    @FXML private TableColumn<Usuario, String> colNombreCompleto;
    @FXML private TableColumn<Usuario, String> colRol;
    @FXML private TableColumn<Usuario, String> colEstado;
    @FXML private TableColumn<Usuario, String> colUltimoAcceso;

    @FXML private Label lblTitulo;
    @FXML private TextField txtNombres;
    @FXML private TextField txtApellidos;
    @FXML private TextField txtNombreUsuario;
    @FXML private PasswordField txtPasswordInicial;
    @FXML private ComboBox<RolUsuario> cmbRol;
    @FXML private CheckBox chkActivo;
    @FXML private VBox boxPasswordInicial;
    @FXML private Button btnDesactivar;

    private final UsuarioService usuarioService = new UsuarioService();
    private final AuditoriaService auditoriaService = new AuditoriaService();
    private Usuario seleccionado;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colNombreUsuario.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombreUsuario()));
        colNombreCompleto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombreCompleto()));
        colRol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRol().name()));
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isActivo() ? "Activo" : "Inactivo"));
        colUltimoAcceso.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUltimoAcceso() != null
                ? d.getValue().getUltimoAcceso().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) : "Nunca"));
        cmbRol.setItems(FXCollections.observableArrayList(RolUsuario.values()));
        nuevoUsuario();
        cargarUsuarios();
    }

    public void cargarUsuarios() {
        try {
            tblUsuarios.setItems(FXCollections.observableArrayList(usuarioService.listarUsuarios()));
        } catch (SecurityException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Acceso denegado", e.getMessage());
        }
    }

    @FXML
    public void nuevoUsuario() {
        seleccionado = null;
        lblTitulo.setText("Nuevo usuario");
        txtNombres.clear(); txtApellidos.clear(); txtNombreUsuario.clear(); txtPasswordInicial.clear();
        cmbRol.getSelectionModel().select(RolUsuario.EMPLEADO);
        chkActivo.setSelected(true);
        boxPasswordInicial.setVisible(true); boxPasswordInicial.setManaged(true);
        btnDesactivar.setDisable(true);
    }

    @FXML
    public void seleccionarUsuario() {
        seleccionado = tblUsuarios.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;
        lblTitulo.setText("Editar usuario");
        txtNombres.setText(seleccionado.getNombres());
        txtApellidos.setText(seleccionado.getApellidos());
        txtNombreUsuario.setText(seleccionado.getNombreUsuario());
        cmbRol.setValue(seleccionado.getRol());
        chkActivo.setSelected(seleccionado.isActivo());
        boxPasswordInicial.setVisible(false); boxPasswordInicial.setManaged(false);
        btnDesactivar.setDisable(!seleccionado.isActivo());
    }

    @FXML
    public void guardarUsuario() {
        try {
            Usuario usuario = seleccionado != null ? seleccionado : new Usuario();
            usuario.setNombres(txtNombres.getText().trim());
            usuario.setApellidos(txtApellidos.getText().trim());
            usuario.setNombreUsuario(txtNombreUsuario.getText().trim());
            usuario.setRol(cmbRol.getValue());
            usuario.setActivo(chkActivo.isSelected());

            if (seleccionado == null) {
                usuarioService.registrarUsuario(usuario, txtPasswordInicial.getText());
                auditoriaService.registrar("CREAR", "usuario", usuario.getId(), "Usuario creado");
            } else {
                usuarioService.actualizarUsuario(usuario);
                auditoriaService.registrar("ACTUALIZAR", "usuario", usuario.getId(), "Usuario actualizado");
            }
            mostrarAlerta(Alert.AlertType.INFORMATION, "Usuario guardado", "Los cambios se realizaron correctamente.");
            nuevoUsuario(); cargarUsuarios();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "No se pudo guardar", e.getMessage());
        }
    }

    @FXML
    public void desactivarUsuario() {
        if (seleccionado == null) return;
        try {
            usuarioService.desactivarUsuario(seleccionado.getId());
            auditoriaService.registrar("DESACTIVAR", "usuario", seleccionado.getId(), "Cuenta desactivada");
            nuevoUsuario(); cargarUsuarios();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "No se pudo desactivar", e.getMessage());
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo, mensaje, ButtonType.OK);
        alert.setTitle(titulo); alert.setHeaderText(null); alert.showAndWait();
    }
}
