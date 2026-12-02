package com.nexora.controller;

import com.nexora.model.AlertaVencimiento;
import com.nexora.model.Producto;
import com.nexora.observer.AlertaStockBajo;
import com.nexora.service.AlertaVencimientoService;
import com.nexora.service.ReporteService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class DashboardController implements Initializable {

    private static final DateTimeFormatter FECHA_CORTA =
            DateTimeFormatter.ofPattern("dd MMM", Locale.of("es", "PE"));

    @FXML private Label lblVentasHoy;
    @FXML private Label lblVentasHoyCantidad;
    @FXML private Label lblProductosTotal;
    @FXML private Label lblStockBajo;
    @FXML private Label lblAgotados;
    @FXML private Label lblProximosVencer;
    @FXML private Label lblVencidos;
    @FXML private Label lblValorInventario;
    @FXML private Label lblTotalPeriodo;
    @FXML private Label lblGananciaPeriodo;
    @FXML private Label lblConteoCriticos;

    @FXML private AreaChart<String, Number> chartVentas;
    @FXML private CategoryAxis xAxisDias;
    @FXML private NumberAxis yAxisMontos;

    @FXML private TableView<Producto> tblStockCritico;
    @FXML private TableColumn<Producto, String> colCodigoCritico;
    @FXML private TableColumn<Producto, String> colNombreCritico;
    @FXML private TableColumn<Producto, Number> colStockActual;
    @FXML private TableColumn<Producto, Number> colStockMinimo;

    @FXML private ListView<String> lstBitacoraObserver;
    @FXML private ListView<String> lstRequierenAtencion;

    private final ReporteService reporteService = new ReporteService();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarEjesGrafico();
        configurarTablaStockCritico();
        configurarListas();
        cargarDatosDashboard();
    }

    private void configurarEjesGrafico() {
        yAxisMontos.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                if (value == null) return "";
                return String.format("S/. %.0f", value.doubleValue());
            }

            @Override
            public Number fromString(String string) {
                return 0;
            }
        });
    }

    private void configurarTablaStockCritico() {
        colCodigoCritico.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodigo()));
        colNombreCritico.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombre()));
        colStockActual.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getStock()));
        colStockMinimo.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getStockMinimo()));

        colStockActual.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                int stock = item.intValue();
                Label badge = new Label(String.valueOf(stock));
                badge.getStyleClass().add(stock == 0 ? "badge-danger" : "badge-warning");
                setGraphic(badge);
                setText(null);
                setAlignment(Pos.CENTER);
            }
        });

        colStockMinimo.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                setText(String.valueOf(item.intValue()));
                setAlignment(Pos.CENTER);
                setStyle("-fx-text-fill: #64748B; -fx-font-weight: 600;");
            }
        });
    }

    private void configurarListas() {
        configurarEstiloLista(lstBitacoraObserver, "#0052D4");
        configurarEstiloLista(lstRequierenAtencion, "#D97706");
    }

    private void configurarEstiloLista(ListView<String> lista, String accentColor) {
        lista.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label dot = new Label("●");
                dot.setStyle("-fx-text-fill: " + accentColor + "; -fx-font-size: 9px;");
                Label text = new Label(item);
                text.setWrapText(true);
                text.setStyle("-fx-text-fill: #1E293B; -fx-font-size: 12px; -fx-font-weight: 500;");

                javafx.scene.layout.HBox row = new javafx.scene.layout.HBox(8.0, dot, text);
                row.setAlignment(Pos.CENTER_LEFT);
                setGraphic(row);
                setText(null);
            }
        });
    }

    @FXML
    public void cargarDatosDashboard() {
        ReporteService.DashboardResumenDTO resumen = reporteService.obtenerResumenDashboard();

        lblVentasHoy.setText(String.format("S/. %.2f", resumen.getTotalVentasHoy()));
        lblVentasHoyCantidad.setText(String.valueOf(resumen.getVentasHoyCantidad()));
        lblProductosTotal.setText(String.valueOf(resumen.getTotalProductosActivos()));
        lblStockBajo.setText(String.valueOf(resumen.getAlertasStockBajo()));
        lblAgotados.setText(String.valueOf(resumen.getProductosAgotados()));
        lblProximosVencer.setText(String.valueOf(resumen.getProductosProximosVencer()));
        lblVencidos.setText(String.valueOf(resumen.getProductosVencidos()));
        lblValorInventario.setText(String.format("S/. %.2f", resumen.getValorInventario()));

        cargarGraficoVentas(resumen.getVentasDias());

        // Tabla de productos en nivel crítico
        List<Producto> criticos = resumen.getProductosCriticos();
        if (criticos != null) {
            tblStockCritico.setItems(FXCollections.observableArrayList(criticos));
            lblConteoCriticos.setText(criticos.size() + (criticos.size() == 1 ? " ítem" : " ítems"));
        } else {
            tblStockCritico.setItems(FXCollections.observableArrayList());
            lblConteoCriticos.setText("0 ítems");
        }

        // Bitácora del patrón Observer
        ObservableList<String> alertas = FXCollections.observableArrayList();
        List<AlertaStockBajo.RegistroAlerta> lista = AlertaStockBajo.getInstancia().getAlertasActivas();
        if (lista.isEmpty()) {
            alertas.add("No hay alertas recientes generadas por el sistema.");
        } else {
            for (AlertaStockBajo.RegistroAlerta reg : lista) {
                alertas.add(reg.getMensaje());
            }
        }
        lstBitacoraObserver.setItems(alertas);

        // Alertas de vencimiento
        List<AlertaVencimiento> incidencias = new AlertaVencimientoService().listarIncidencias();
        ObservableList<String> requeridas = FXCollections.observableArrayList();
        incidencias.stream().limit(8).forEach(a -> requeridas.add(a.getNombreProducto()
                + " — Lote " + a.getCodigoLote()
                + " — " + a.getCantidadDisponible() + " unidades"
                + " — " + a.getDiasRestantes() + " días"));
        if (requeridas.isEmpty()) {
            requeridas.add("No existen vencimientos ni promociones pendientes.");
        }
        lstRequierenAtencion.setItems(requeridas);
    }

    private void cargarGraficoVentas(List<ReporteService.VentaDiaDTO> dias) {
        chartVentas.getData().clear();

        XYChart.Series<String, Number> serieVentas = new XYChart.Series<>();
        serieVentas.setName("Ventas totales (S/.)");

        XYChart.Series<String, Number> serieGanancia = new XYChart.Series<>();
        serieGanancia.setName("Ganancia diaria (S/.)");

        double totalPeriodo = 0.0;
        double gananciaPeriodo = 0.0;

        if (dias != null) {
            for (ReporteService.VentaDiaDTO v : dias) {
                String etiqueta = formatearFechaCorta(v.getFecha());
                XYChart.Data<String, Number> dVenta = new XYChart.Data<>(etiqueta, v.getTotal());
                XYChart.Data<String, Number> dGanancia = new XYChart.Data<>(etiqueta, v.getGanancia());
                dVenta.setExtraValue(v);
                dGanancia.setExtraValue(v);

                serieVentas.getData().add(dVenta);
                serieGanancia.getData().add(dGanancia);

                totalPeriodo += v.getTotal();
                gananciaPeriodo += v.getGanancia();
            }
        }

        lblTotalPeriodo.setText(String.format("S/. %.2f", totalPeriodo));
        lblGananciaPeriodo.setText(String.format("S/. %.2f", gananciaPeriodo));

        chartVentas.getData().add(serieVentas);
        chartVentas.getData().add(serieGanancia);

        instalarTooltips(serieVentas);
        instalarTooltips(serieGanancia);
    }

    private void instalarTooltips(XYChart.Series<String, Number> serie) {
        for (XYChart.Data<String, Number> data : serie.getData()) {
            Node node = data.getNode();
            if (node == null) continue;
            Object extra = data.getExtraValue();
            if (!(extra instanceof ReporteService.VentaDiaDTO dto)) continue;

            String texto = String.format(
                    "%s\nVentas: S/. %.2f (%d %s)\nGanancia: S/. %.2f",
                    dto.getFecha(),
                    dto.getTotal(),
                    dto.getOperaciones(),
                    dto.getOperaciones() == 1 ? "operación" : "operaciones",
                    dto.getGanancia()
            );
            Tooltip tooltip = new Tooltip(texto);
            tooltip.setShowDelay(Duration.millis(80));
            tooltip.setStyle("-fx-background-color: #0A2463; -fx-text-fill: #FFFFFF; "
                    + "-fx-font-size: 12px; -fx-padding: 8 10 8 10; -fx-background-radius: 8;");
            Tooltip.install(node, tooltip);
        }
    }

    private String formatearFechaCorta(String fechaIso) {
        if (fechaIso == null || fechaIso.isBlank()) return "";
        try {
            return LocalDate.parse(fechaIso.substring(0, 10)).format(FECHA_CORTA);
        } catch (Exception e) {
            return fechaIso;
        }
    }

    @FXML
    public void abrirAlertas() {
        MainLayoutController.abrirCentroAlertas();
    }
}
