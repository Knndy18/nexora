package com.nexora.controller;

import com.nexora.auth.SesionActual;
import com.nexora.model.AlertaVencimiento;
import com.nexora.model.EstadoVencimiento;
import com.nexora.service.AlertaVencimientoService;
import com.nexora.service.MermaService;
import com.nexora.util.UiHelper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class AlertaVencimientoController implements Initializable {
    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cmbFiltro;
    @FXML private TableView<AlertaVencimiento> tblAlertas;
    @FXML private TableColumn<AlertaVencimiento, String> colProducto;
    @FXML private TableColumn<AlertaVencimiento, String> colCodigo;
    @FXML private TableColumn<AlertaVencimiento, String> colLote;
    @FXML private TableColumn<AlertaVencimiento, Number> colCantidad;
    @FXML private TableColumn<AlertaVencimiento, String> colVencimiento;
    @FXML private TableColumn<AlertaVencimiento, Number> colDias;
    @FXML private TableColumn<AlertaVencimiento, String> colEstado;
    @FXML private TableColumn<AlertaVencimiento, Number> colDescuento;
    @FXML private TableColumn<AlertaVencimiento, Number> colOriginal;
    @FXML private TableColumn<AlertaVencimiento, Number> colPromocional;
    @FXML private Label lblProximos;
    @FXML private Label lblHoy;
    @FXML private Label lblVencidos;
    @FXML private Label lblPromociones;

    private final AlertaVencimientoService service = new AlertaVencimientoService();
    private final ObservableList<AlertaVencimiento> datos = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cmbFiltro.setItems(FXCollections.observableArrayList("Todos", "Vencen hoy", "Próximos a vencer", "Vencidos", "En promoción"));
        cmbFiltro.getSelectionModel().selectFirst();
        configurarTabla();
        cargarAlertas();
    }

    private void configurarTabla() {
        colProducto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombreProducto()));
        colCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodigoProducto()));
        colLote.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodigoLote()));
        colCantidad.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getCantidadDisponible()));
        colVencimiento.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFechaVencimiento().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
        colDias.setCellValueFactory(d -> new SimpleLongProperty(d.getValue().getDiasRestantes()));
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(nombreEstado(d.getValue().getEstado())));
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label badge = new Label(item);
                String cls = switch (item) {
                    case "Vencido" -> "badge-danger";
                    case "Vence hoy", "Próximo a vencer" -> "badge-warning";
                    default -> "badge-success";
                };
                badge.getStyleClass().add(cls);
                setGraphic(badge);
                setText(null);
                setAlignment(Pos.CENTER);
            }
        });
        colDescuento.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getPorcentajeDescuento()));
        colOriginal.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getPrecioOriginal()));
        colPromocional.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getPrecioPromocional()));
        UiHelper.configurarColumnaMoneda(colOriginal);
        UiHelper.configurarColumnaMoneda(colPromocional);
        tblAlertas.setItems(datos);
    }

    @FXML
    public void cargarAlertas() {
        List<AlertaVencimiento> lista = service.listarIncidencias();
        datos.setAll(lista);
        lblProximos.setText(String.valueOf(lista.stream().filter(a -> a.getEstado() == EstadoVencimiento.PROXIMO_A_VENCER).count()));
        lblHoy.setText(String.valueOf(lista.stream().filter(a -> a.getEstado() == EstadoVencimiento.VENCE_HOY).count()));
        lblVencidos.setText(String.valueOf(lista.stream().filter(a -> a.getEstado() == EstadoVencimiento.VENCIDO).count()));
        lblPromociones.setText(String.valueOf(lista.stream().filter(a -> a.getPorcentajeDescuento() > 0).count()));
        filtrarTabla();
    }

    @FXML public void filtrarTabla() {
        String texto = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase();
        String filtro = cmbFiltro.getValue() == null ? "Todos" : cmbFiltro.getValue();
        datos.setAll(service.listarIncidencias().stream().filter(a -> {
            boolean coincideTexto = texto.isEmpty() ||
                    a.getNombreProducto().toLowerCase().contains(texto) ||
                    a.getCodigoProducto().toLowerCase().contains(texto) ||
                    a.getCodigoLote().toLowerCase().contains(texto);

            boolean coincideFiltro = switch (filtro) {
                case "Vencen hoy" -> a.getEstado() == EstadoVencimiento.VENCE_HOY;
                case "Próximos a vencer" -> a.getEstado() == EstadoVencimiento.PROXIMO_A_VENCER;
                case "Vencidos" -> a.getEstado() == EstadoVencimiento.VENCIDO;
                case "En promoción" -> a.getPorcentajeDescuento() > 0;
                default -> true;
            };
            return coincideTexto && coincideFiltro;
        }).toList());
    }

    @FXML public void filtrarHoy() { cmbFiltro.setValue("Vencen hoy"); filtrarTabla(); }
    @FXML public void filtrarProximos() { cmbFiltro.setValue("Próximos a vencer"); filtrarTabla(); }
    @FXML public void filtrarVencidos() { cmbFiltro.setValue("Vencidos"); filtrarTabla(); }
    @FXML public void filtrarPromociones() { cmbFiltro.setValue("En promoción"); filtrarTabla(); }

    private String nombreEstado(EstadoVencimiento estado) {
        return switch (estado) {
            case VIGENTE -> "Vigente";
            case PROXIMO_A_VENCER -> "Próximo a vencer";
            case VENCE_HOY -> "Vence hoy";
            case VENCIDO -> "Vencido";
        };
    }

    @FXML
    public void registrarMerma() {
        if (!SesionActual.esAdministrador()) {
            mostrarMerma(Alert.AlertType.ERROR, "Acceso denegado", "Solo un administrador puede retirar lotes vencidos.");
            return;
        }
        AlertaVencimiento alerta = tblAlertas.getSelectionModel().getSelectedItem();
        if (alerta == null || alerta.getEstado() != EstadoVencimiento.VENCIDO) {
            mostrarMerma(Alert.AlertType.WARNING, "Selección requerida", "Seleccione un lote vencido.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Registrar retiro");
        dialog.setHeaderText("Retiro del lote " + alerta.getCodigoLote());
        dialog.setContentText("Cantidad a retirar:");
        dialog.showAndWait().ifPresent(cantidadTexto -> {
            TextInputDialog motivoDialog = new TextInputDialog();
            motivoDialog.setTitle("Motivo del retiro");
            motivoDialog.setHeaderText(null);
            motivoDialog.setContentText("Motivo:");
            motivoDialog.showAndWait().ifPresent(motivo -> {
                try {
                    int cantidad = Integer.parseInt(cantidadTexto.trim());
                    new MermaService().registrarRetiro(alerta.getIdLote(), cantidad, motivo);
                    cargarAlertas();
                    mostrarMerma(Alert.AlertType.INFORMATION, "Retiro registrado", "El lote y el inventario se actualizaron correctamente.");
                } catch (Exception e) {
                    mostrarMerma(Alert.AlertType.ERROR, "No se pudo retirar", e.getMessage());
                }
            });
        });
    }

    private void mostrarMerma(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo, mensaje, ButtonType.OK);
        alert.setTitle(titulo); alert.setHeaderText(null); alert.showAndWait();
    }
}
