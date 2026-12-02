package com.nexora.controller;

import com.nexora.model.Categoria;
import com.nexora.model.DetalleVenta;
import com.nexora.model.Producto;
import com.nexora.model.TipoProducto;
import com.nexora.model.Venta;
import com.nexora.service.CategoriaService;
import com.nexora.service.ProductoService;
import com.nexora.service.VentaService;
import com.nexora.strategy.*;
import com.nexora.util.StockInsuficienteException;
import com.nexora.util.UiHelper;
import com.nexora.util.ValidationException;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class POSController implements Initializable {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Catálogo
    @FXML private TextField txtBuscarProducto;
    @FXML private ComboBox<Categoria> cmbFiltroCategoria;
    @FXML private ComboBox<String> cmbFiltroTipo;
    @FXML private TableView<Producto> tblCatalogoPOS;
    @FXML private TableColumn<Producto, String> colCatCodigo;
    @FXML private TableColumn<Producto, String> colCatNombre;
    @FXML private TableColumn<Producto, String> colCatTipo;
    @FXML private TableColumn<Producto, Number> colCatStock;
    @FXML private TableColumn<Producto, Number> colCatPrecio;
    @FXML private Spinner<Integer> spnCantidadAgregar;

    // Carrito
    @FXML private Label lblModoCorreccion;
    @FXML private TableView<DetalleVenta> tblCarrito;
    @FXML private TableColumn<DetalleVenta, String> colCarNombre;
    @FXML private TableColumn<DetalleVenta, Number> colCarPrecio;
    @FXML private TableColumn<DetalleVenta, Number> colCarCantidad;
    @FXML private TableColumn<DetalleVenta, Number> colCarSubtotal;

    // Descuentos y Totales
    @FXML private ComboBox<DescuentoStrategy> cmbEstrategiaDescuento;
    @FXML private Label lblSubtotal;
    @FXML private Label lblDescuento;
    @FXML private Label lblTotal;

    private final ProductoService productoService = new ProductoService();
    private final CategoriaService categoriaService = new CategoriaService();
    private final VentaService ventaService = new VentaService();

    private final ObservableList<Producto> listaProductosCatalogo = FXCollections.observableArrayList();
    private final ObservableList<DetalleVenta> listaCarrito = FXCollections.observableArrayList();
    private final Venta ventaActual = new Venta();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTablas();
        configurarEstrategiasDescuento();
        configurarSpinner();
        cargarCategorias();
        cargarFiltroTipos();
        cargarProductos();
    }

    private void configurarTablas() {
        // Catálogo
        colCatCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodigo()));
        colCatNombre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombre()));
        colCatTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo().name()));
        colCatStock.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getStock()));
        colCatPrecio.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().calcularPrecio()));

        UiHelper.configurarColumnaTipo(colCatTipo);
        UiHelper.configurarColumnaStock(colCatStock, Producto::getStockMinimo);
        UiHelper.configurarColumnaMoneda(colCatPrecio);

        // Carrito
        colCarNombre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProducto().getNombre()));
        colCarNombre.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                DetalleVenta det = getTableRow().getItem();
                boolean perecible = det.getProducto() != null
                        && det.getProducto().getTipo() == TipoProducto.PERECIBLE;
                if (!perecible) {
                    setGraphic(null);
                    setText(item);
                    return;
                }
                Label nombre = new Label(item);
                nombre.setStyle("-fx-text-fill: #0F172A; -fx-font-weight: 600;");
                Label badge = new Label("PERECIBLE");
                badge.getStyleClass().add("badge-perishable");
                badge.setMinWidth(Region.USE_PREF_SIZE);
                HBox box = new HBox(6.0, nombre, badge);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
                setText(null);
            }
        });

        colCarPrecio.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getPrecioUnitario()));
        colCarCantidad.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getCantidad()));
        colCarSubtotal.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getSubtotal()));

        UiHelper.configurarColumnaMoneda(colCarPrecio);
        UiHelper.configurarColumnaMoneda(colCarSubtotal);
        colCarCantidad.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.valueOf(item.intValue()));
                setAlignment(Pos.CENTER);
                setStyle("-fx-font-weight: 700; -fx-text-fill: #081B4B;");
            }
        });

        tblCarrito.setItems(listaCarrito);
        tblCarrito.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && tblCarrito.getSelectionModel().getSelectedItem() != null) {
                editarCantidadCarrito();
            }
        });
    }

    private void configurarEstrategiasDescuento() {
        ObservableList<DescuentoStrategy> estrategias = FXCollections.observableArrayList(
                new SinDescuento(),
                new DescuentoPorcentaje(5.0),
                new DescuentoPorcentaje(10.0),
                new DescuentoPorVolumen(5, 10.0)
        );
        cmbEstrategiaDescuento.setItems(estrategias);
        cmbEstrategiaDescuento.getSelectionModel().selectFirst();
    }

    private void configurarSpinner() {
        spnCantidadAgregar.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 999, 1));
    }

    private void cargarCategorias() {
        List<Categoria> cats = new ArrayList<>();
        cats.add(new Categoria(null, "Todas las categorías", ""));
        cats.addAll(categoriaService.listarTodas());
        cmbFiltroCategoria.setItems(FXCollections.observableArrayList(cats));
        cmbFiltroCategoria.getSelectionModel().selectFirst();
    }

    private void cargarFiltroTipos() {
        cmbFiltroTipo.setItems(FXCollections.observableArrayList("Todos", "Perecibles", "Unitarios"));
        cmbFiltroTipo.getSelectionModel().selectFirst();
    }

    public void cargarProductos() {
        listaProductosCatalogo.setAll(productoService.listarActivos());
        filtrarProductos();
    }

    @FXML
    public void filtrarProductos() {
        String texto = txtBuscarProducto.getText() != null ? txtBuscarProducto.getText().trim().toLowerCase() : "";
        Categoria catSeleccionada = cmbFiltroCategoria.getValue();
        String tipoFiltro = cmbFiltroTipo.getValue();

        List<Producto> filtrados = listaProductosCatalogo.stream()
                .filter(p -> {
                    boolean coincideTexto = texto.isEmpty()
                            || p.getNombre().toLowerCase().contains(texto)
                            || p.getCodigo().toLowerCase().contains(texto);

                    boolean coincideCat = catSeleccionada == null || catSeleccionada.getId() == null
                            || p.getIdCategoria().equals(catSeleccionada.getId());

                    boolean coincideTipo = tipoFiltro == null || "Todos".equals(tipoFiltro)
                            || ("Perecibles".equals(tipoFiltro) && p.getTipo() == TipoProducto.PERECIBLE)
                            || ("Unitarios".equals(tipoFiltro) && p.getTipo() == TipoProducto.UNITARIO);

                    return coincideTexto && coincideCat && coincideTipo;
                })
                .toList();

        tblCatalogoPOS.setItems(FXCollections.observableArrayList(filtrados));
    }

    @FXML
    public void agregarAlCarrito() {
        Producto seleccionado = tblCatalogoPOS.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida",
                    "Por favor seleccione un producto del catálogo para agregar.");
            return;
        }

        int cantidad = spnCantidadAgregar.getValue();
        agregarProductoACarrito(seleccionado, cantidad);
        spnCantidadAgregar.getValueFactory().setValue(1);
    }

    private void agregarProductoACarrito(Producto producto, int cantidad) {
        DetalleVenta existente = null;
        for (DetalleVenta d : listaCarrito) {
            if (d.getProducto().getId().equals(producto.getId())) {
                existente = d;
                break;
            }
        }

        int cantidadTotal = cantidad + (existente != null ? existente.getCantidad() : 0);
        if (cantidadTotal > producto.getStock()) {
            mostrarAlerta(Alert.AlertType.ERROR, "Stock insuficiente",
                    String.format("No hay suficiente stock para '%s'. Stock actual: %d, Solicitado: %d",
                            producto.getNombre(), producto.getStock(), cantidadTotal));
            return;
        }

        if (existente != null) {
            existente.setCantidad(cantidadTotal);
            tblCarrito.refresh();
        } else {
            listaCarrito.add(new DetalleVenta(producto, cantidad));
        }
        recalcularTotales();
    }

    @FXML
    public void aumentarCantidadCarrito() {
        DetalleVenta sel = tblCarrito.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida", "Seleccione un ítem del carrito.");
            return;
        }
        Producto prodActual = productoService.buscarPorId(sel.getProducto().getId()).orElse(sel.getProducto());
        if (sel.getCantidad() + 1 > prodActual.getStock()) {
            mostrarAlerta(Alert.AlertType.ERROR, "Stock insuficiente",
                    String.format("Stock disponible para '%s': %d", prodActual.getNombre(), prodActual.getStock()));
            return;
        }
        sel.setCantidad(sel.getCantidad() + 1);
        tblCarrito.refresh();
        recalcularTotales();
    }

    @FXML
    public void disminuirCantidadCarrito() {
        DetalleVenta sel = tblCarrito.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida", "Seleccione un ítem del carrito.");
            return;
        }
        if (sel.getCantidad() <= 1) {
            listaCarrito.remove(sel);
        } else {
            sel.setCantidad(sel.getCantidad() - 1);
            tblCarrito.refresh();
        }
        recalcularTotales();
    }

    @FXML
    public void editarCantidadCarrito() {
        DetalleVenta sel = tblCarrito.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida", "Seleccione un ítem del carrito para editar su cantidad.");
            return;
        }
        Producto prodActual = productoService.buscarPorId(sel.getProducto().getId()).orElse(sel.getProducto());

        TextInputDialog dialog = new TextInputDialog(String.valueOf(sel.getCantidad()));
        dialog.setTitle("Corregir cantidad");
        dialog.setHeaderText(prodActual.getNombre() + " (Stock disponible: " + prodActual.getStock() + ")");
        dialog.setContentText("Nueva cantidad (0 para quitar):");

        Optional<String> res = dialog.showAndWait();
        if (res.isEmpty()) return;

        try {
            int nueva = Integer.parseInt(res.get().trim());
            if (nueva < 0) {
                mostrarAlerta(Alert.AlertType.WARNING, "Cantidad inválida", "Ingrese un número mayor o igual a 0.");
                return;
            }
            if (nueva == 0) {
                listaCarrito.remove(sel);
            } else if (nueva > prodActual.getStock()) {
                mostrarAlerta(Alert.AlertType.ERROR, "Stock insuficiente",
                        String.format("No hay stock suficiente. Disponible: %d", prodActual.getStock()));
                return;
            } else {
                sel.setCantidad(nueva);
                tblCarrito.refresh();
            }
            recalcularTotales();
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Dato inválido", "Ingrese un número entero válido.");
        }
    }

    @FXML
    public void quitarDelCarrito() {
        DetalleVenta seleccionado = tblCarrito.getSelectionModel().getSelectedItem();
        if (seleccionado != null) {
            listaCarrito.remove(seleccionado);
            recalcularTotales();
        }
    }

    @FXML
    public void limpiarCarrito() {
        listaCarrito.clear();
        ocultarModoCorreccion();
        recalcularTotales();
    }

    @FXML
    public void cambiarEstrategiaDescuento() {
        DescuentoStrategy seleccionada = cmbEstrategiaDescuento.getValue();
        if (seleccionada != null) {
            ventaService.setEstrategiaDescuento(seleccionada);
            recalcularTotales();
        }
    }

    private void recalcularTotales() {
        ventaActual.getDetalles().clear();
        ventaActual.getDetalles().addAll(listaCarrito);

        ventaService.calcularTotales(ventaActual);

        lblSubtotal.setText(String.format("S/. %.2f", ventaActual.getSubtotal()));
        lblDescuento.setText(String.format("- S/. %.2f", ventaActual.getDescuento()));
        lblTotal.setText(String.format("S/. %.2f", ventaActual.getTotal()));
    }

    @FXML
    public void procesarCobro() {
        if (listaCarrito.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Carrito Vacío", "Agregue productos al carrito antes de cobrar.");
            return;
        }

        try {
            Venta ventaParaRegistrar = new Venta();
            ventaParaRegistrar.getDetalles().addAll(listaCarrito);

            Venta confirmada = ventaService.procesarVenta(ventaParaRegistrar);

            mostrarAlerta(Alert.AlertType.INFORMATION, "Venta Exitosa",
                    String.format("¡Venta #%d registrada con éxito!\nTotal cobrado: S/. %.2f\nStock actualizado correctamente.",
                            confirmada.getId(), confirmada.getTotal()));

            limpiarCarrito();
            cargarProductos();
        } catch (StockInsuficienteException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Stock Insuficiente", e.getMessage());
            cargarProductos();
        } catch (ValidationException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Validación de Venta", e.getMessage());
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error en Transacción", "No se pudo registrar la venta: " + e.getMessage());
        }
    }

    /**
     * Permite consultar ventas recientes, anular una venta errónea restaurando el stock/lotes
     * o anular y recargar sus ítems en el carrito para corregirla inmediatamente.
     */
    @FXML
    public void abrirCorrectorVentas() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Historial y corrección de ventas");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        var cssUrl = getClass().getResource("/css/styles.css");
        if (cssUrl != null) {
            dialog.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        VBox root = new VBox(12.0);
        root.setPadding(new Insets(16.0));
        root.setPrefSize(860.0, 560.0);
        root.getStyleClass().add("view-root");

        Label titulo = new Label("Ventas recientes — Anular o corregir en carrito");
        titulo.getStyleClass().add("section-title");
        Label subtitulo = new Label("Si hubo un error al cobrar, puedes anular la venta (restaurando stock y lotes) o recargarla al carrito para corregirla.");
        subtitulo.getStyleClass().add("section-subtitle");
        subtitulo.setWrapText(true);

        TableView<Venta> tblVentas = new TableView<>();
        tblVentas.getStyleClass().add("modern-table");
        tblVentas.setPrefHeight(220.0);
        tblVentas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Venta, Number> cId = new TableColumn<>("Venta #");
        cId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()));
        cId.setPrefWidth(75.0);

        TableColumn<Venta, String> cFecha = new TableColumn<>("Fecha");
        cFecha.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getFecha() != null ? d.getValue().getFecha().format(FECHA_HORA) : "-"));
        cFecha.setPrefWidth(145.0);

        TableColumn<Venta, Number> cItems = new TableColumn<>("Ítems");
        cItems.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getDetalles().size()));
        cItems.setPrefWidth(65.0);

        TableColumn<Venta, Number> cTotal = new TableColumn<>("Total");
        cTotal.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getTotal()));
        UiHelper.configurarColumnaMoneda(cTotal);
        cTotal.setPrefWidth(100.0);

        TableColumn<Venta, String> cEstado = new TableColumn<>("Estado");
        cEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEstado()));
        cEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label badge = new Label(item);
                badge.getStyleClass().add("ANULADA".equalsIgnoreCase(item) ? "badge-danger" : "badge-success");
                setGraphic(badge);
                setText(null);
                setAlignment(Pos.CENTER);
            }
        });
        cEstado.setPrefWidth(115.0);

        TableColumn<Venta, String> cMotivo = new TableColumn<>("Observación");
        cMotivo.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getMotivoAnulacion() != null ? d.getValue().getMotivoAnulacion() : "—"));
        cMotivo.setPrefWidth(220.0);

        tblVentas.getColumns().addAll(List.of(cId, cFecha, cItems, cTotal, cEstado, cMotivo));
        ObservableList<Venta> ventasRecientes = FXCollections.observableArrayList(ventaService.listarVentasRecientes(30));
        tblVentas.setItems(ventasRecientes);

        Label lblDetalleTitulo = new Label("Detalle de productos de la venta seleccionada:");
        lblDetalleTitulo.getStyleClass().add("field-label");

        TableView<DetalleVenta> tblDetallesVenta = new TableView<>();
        tblDetallesVenta.getStyleClass().add("modern-table");
        tblDetallesVenta.setPrefHeight(150.0);
        tblDetallesVenta.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<DetalleVenta, String> cdProd = new TableColumn<>("Producto");
        cdProd.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getProducto() != null ? d.getValue().getProducto().getNombre() : "Producto"));
        TableColumn<DetalleVenta, String> cdTipo = new TableColumn<>("Tipo");
        cdTipo.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getProducto() != null ? d.getValue().getProducto().getTipo().name() : "UNITARIO"));
        UiHelper.configurarColumnaTipo(cdTipo);
        TableColumn<DetalleVenta, Number> cdCant = new TableColumn<>("Cantidad");
        cdCant.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getCantidad()));
        TableColumn<DetalleVenta, Number> cdSub = new TableColumn<>("Subtotal");
        cdSub.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getSubtotal()));
        UiHelper.configurarColumnaMoneda(cdSub);

        tblDetallesVenta.getColumns().addAll(List.of(cdProd, cdTipo, cdCant, cdSub));

        TextField txtMotivo = new TextField();
        txtMotivo.setPromptText("Motivo de corrección o anulación (ej: Error en cantidad o producto equivocado)");

        Button btnCorregirCarrito = new Button("Anular y corregir en carrito");
        btnCorregirCarrito.getStyleClass().add("btn-brand");
        btnCorregirCarrito.setDisable(true);

        Button btnAnular = new Button("Solo anular venta");
        btnAnular.getStyleClass().add("btn-danger");
        btnAnular.setDisable(true);

        tblVentas.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> {
            if (sel == null) {
                tblDetallesVenta.setItems(FXCollections.observableArrayList());
                btnCorregirCarrito.setDisable(true);
                btnAnular.setDisable(true);
                return;
            }
            tblDetallesVenta.setItems(FXCollections.observableArrayList(sel.getDetalles()));
            boolean anulada = sel.estaAnulada();
            btnCorregirCarrito.setDisable(anulada);
            btnAnular.setDisable(anulada);
        });

        btnAnular.setOnAction(e -> {
            Venta sel = tblVentas.getSelectionModel().getSelectedItem();
            if (sel == null || sel.estaAnulada()) return;
            String motivo = txtMotivo.getText().trim().isEmpty()
                    ? "Anulación por error en venta"
                    : txtMotivo.getText().trim();

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "¿Anular la Venta #" + sel.getId() + " (S/. " + String.format("%.2f", sel.getTotal())
                            + ")?\nSe devolverá todo el stock y los lotes al inventario.",
                    ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText(null);
            if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

            try {
                ventaService.anularVenta(sel.getId(), motivo);
                ventasRecientes.setAll(ventaService.listarVentasRecientes(30));
                cargarProductos();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Venta anulada",
                        "La Venta #" + sel.getId() + " fue anulada y el inventario fue restaurado.");
            } catch (Exception ex) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al anular", ex.getMessage());
            }
        });

        btnCorregirCarrito.setOnAction(e -> {
            Venta sel = tblVentas.getSelectionModel().getSelectedItem();
            if (sel == null || sel.estaAnulada()) return;

            if (!listaCarrito.isEmpty()) {
                Alert confirmCart = new Alert(Alert.AlertType.CONFIRMATION,
                        "El carrito actual tiene productos. ¿Reemplazarlo con los ítems de la Venta #" + sel.getId() + "?",
                        ButtonType.YES, ButtonType.NO);
                confirmCart.setHeaderText(null);
                if (confirmCart.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
            }

            String motivo = txtMotivo.getText().trim().isEmpty()
                    ? "Corrección en carrito POS"
                    : txtMotivo.getText().trim();

            try {
                ventaService.anularVenta(sel.getId(), motivo);
                cargarProductos();
                listaCarrito.clear();

                for (DetalleVenta det : sel.getDetalles()) {
                    if (det.getProducto() == null || det.getProducto().getId() == null) continue;
                    Producto prodActual = productoService.buscarPorId(det.getProducto().getId()).orElse(det.getProducto());
                    listaCarrito.add(new DetalleVenta(prodActual, det.getCantidad()));
                }
                recalcularTotales();
                mostrarModoCorreccion(sel.getId());
                dialog.close();
            } catch (Exception ex) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al corregir venta", ex.getMessage());
            }
        });

        HBox acciones = new HBox(10.0, txtMotivo, btnAnular, btnCorregirCarrito);
        HBox.setHgrow(txtMotivo, Priority.ALWAYS);
        acciones.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(titulo, subtitulo, tblVentas, lblDetalleTitulo, tblDetallesVenta, acciones);
        dialog.getDialogPane().setContent(root);
        dialog.showAndWait();
    }

    private void mostrarModoCorreccion(int idVentaOriginal) {
        lblModoCorreccion.setText("Corrigiendo Venta #" + idVentaOriginal
                + " (anulada y stock restaurado). Ajusta los productos y vuelve a cobrar.");
        lblModoCorreccion.setVisible(true);
        lblModoCorreccion.setManaged(true);
    }

    private void ocultarModoCorreccion() {
        lblModoCorreccion.setText("");
        lblModoCorreccion.setVisible(false);
        lblModoCorreccion.setManaged(false);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
