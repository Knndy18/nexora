package com.nexora.controller;

import com.nexora.auth.SesionActual;
import com.nexora.util.DatabaseConnection;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class ConfiguracionVencimientoController implements Initializable {
    public record Regla(int id, int dias, double porcentaje, boolean activa) {}

    @FXML private TableView<Regla> tblReglas;
    @FXML private TableColumn<Regla, Number> colDias;
    @FXML private TableColumn<Regla, Number> colPorcentaje;
    @FXML private TableColumn<Regla, String> colActiva;
    @FXML private Spinner<Integer> spnDias;
    @FXML private TextField txtPorcentaje;
    @FXML private CheckBox chkActiva;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (!SesionActual.esAdministrador()) throw new SecurityException("Acceso exclusivo de administrador.");
        spnDias.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, 30));
        colDias.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().dias()));
        colPorcentaje.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().porcentaje()));
        colActiva.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().activa() ? "Activa" : "Inactiva"));
        cargar();
    }

    private void cargar() {
        List<Regla> reglas = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id,dias_restantes,porcentaje,activa FROM regla_descuento_vencimiento ORDER BY dias_restantes DESC")) {
            while (rs.next()) reglas.add(new Regla(rs.getInt("id"), rs.getInt("dias_restantes"), rs.getDouble("porcentaje"), rs.getInt("activa") == 1));
        } catch (SQLException e) {
            throw new RuntimeException("Error al cargar reglas: " + e.getMessage(), e);
        }
        tblReglas.setItems(FXCollections.observableArrayList(reglas));
    }

    @FXML
    public void guardarRegla() {
        if (!SesionActual.esAdministrador()) throw new SecurityException("Acceso exclusivo de administrador.");
        int dias = spnDias.getValue();
        double porcentaje;
        try { porcentaje = Double.parseDouble(txtPorcentaje.getText().trim()); } catch (Exception e) {
            mostrar(Alert.AlertType.ERROR, "Porcentaje inválido", "Ingrese un valor numérico."); return;
        }
        if (porcentaje < 0 || porcentaje > 100) {
            mostrar(Alert.AlertType.ERROR, "Porcentaje inválido", "Debe estar entre 0 y 100."); return;
        }
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(
                "UPDATE regla_descuento_vencimiento SET porcentaje=?, activa=? WHERE dias_restantes=?")) {
            ps.setDouble(1, porcentaje); ps.setInt(2, chkActiva.isSelected() ? 1 : 0); ps.setInt(3, dias);
            int modificadas = ps.executeUpdate();
            if (modificadas == 0) {
                try (PreparedStatement insert = conn.prepareStatement("INSERT INTO regla_descuento_vencimiento(dias_restantes,porcentaje,activa) VALUES(?,?,?)")) {
                    insert.setInt(1, dias); insert.setDouble(2, porcentaje); insert.setInt(3, chkActiva.isSelected() ? 1 : 0); insert.executeUpdate();
                }
            }
            cargar();
            mostrar(Alert.AlertType.INFORMATION, "Configuración guardada", "La regla se actualizó correctamente.");
        } catch (SQLException e) {
            mostrar(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    private void mostrar(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo, mensaje, ButtonType.OK); alert.setTitle(titulo); alert.setHeaderText(null); alert.showAndWait();
    }
}
