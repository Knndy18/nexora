package com.nexora.util;

import com.nexora.model.Producto;
import com.nexora.model.TipoProducto;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.function.Function;

/**
 * Utilidades visuales compartidas para mantener consistencia en badges de productos perecibles,
 * estados de stock, fechas de vencimiento y formatos numéricos.
 */
public final class UiHelper {

    private static final DateTimeFormatter FECHA_DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private UiHelper() {}

    public static Label crearBadgeTipo(TipoProducto tipo) {
        boolean perecible = tipo == TipoProducto.PERECIBLE;
        Label badge = new Label(perecible ? "● Perecible" : "Unitario");
        badge.getStyleClass().add(perecible ? "badge-perishable" : "badge-unit");
        badge.setMinWidth(Region.USE_PREF_SIZE);
        return badge;
    }

    public static <T> void configurarColumnaTipo(TableColumn<T, String> columna) {
        columna.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                TipoProducto tipo = TipoProducto.PERECIBLE.name().equalsIgnoreCase(item)
                        ? TipoProducto.PERECIBLE
                        : TipoProducto.UNITARIO;
                setGraphic(crearBadgeTipo(tipo));
                setText(null);
                setAlignment(Pos.CENTER);
            }
        });
    }

    public static <T> void configurarColumnaStock(TableColumn<T, Number> columna, Function<T, Integer> stockMinimoFn) {
        columna.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                int stock = item.intValue();
                T rowItem = getTableRow().getItem();
                int minimo = stockMinimoFn.apply(rowItem);
                if (stock == 0 || stock <= minimo) {
                    Label badge = new Label(String.valueOf(stock));
                    badge.getStyleClass().add(stock == 0 ? "badge-danger" : "badge-warning");
                    setGraphic(badge);
                    setText(null);
                } else {
                    setGraphic(null);
                    setText(String.valueOf(stock));
                    setStyle("-fx-text-fill: #0F172A; -fx-font-weight: 600;");
                }
                setAlignment(Pos.CENTER);
            }
        });
    }

    public static <T> void configurarColumnaVencimiento(TableColumn<T, String> columna) {
        columna.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.equals("-")) {
                    setGraphic(null);
                    setText(empty ? null : "—");
                    setStyle("-fx-text-fill: #94A3B8;");
                    setAlignment(Pos.CENTER);
                    return;
                }
                try {
                    LocalDate fecha = LocalDate.parse(item);
                    long dias = ChronoUnit.DAYS.between(LocalDate.now(), fecha);
                    Label badge = new Label(fecha.format(FECHA_DMY));
                    badge.setMinWidth(Region.USE_PREF_SIZE);
                    if (dias < 0) {
                        badge.getStyleClass().add("badge-danger");
                    } else if (dias <= 15) {
                        badge.getStyleClass().add("badge-warning");
                    } else {
                        badge.getStyleClass().add("badge-success");
                    }
                    setGraphic(badge);
                    setText(null);
                } catch (Exception e) {
                    setGraphic(null);
                    setText(item);
                }
                setAlignment(Pos.CENTER);
            }
        });
    }

    public static <T> void configurarColumnaMoneda(TableColumn<T, Number> columna) {
        columna.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                setText(String.format("S/. %.2f", item.doubleValue()));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
    }

    public static void configurarComboProductoConTipo(ComboBox<Producto> combo) {
        combo.setCellFactory(lv -> crearCeldaComboProducto(true));
        combo.setButtonCell(crearCeldaComboProducto(false));
    }

    private static ListCell<Producto> crearCeldaComboProducto(boolean mostrarStock) {
        return new ListCell<>() {
            @Override
            protected void updateItem(Producto item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                boolean perecible = item.getTipo() == TipoProducto.PERECIBLE;
                Label nombre = new Label(item.getNombre() + " (" + item.getCodigo() + ")");
                nombre.setStyle("-fx-text-fill: #0F172A; -fx-font-weight: 600; -fx-font-size: 12px;");

                Label tag = new Label(perecible ? "PERECIBLE" : "UNITARIO");
                tag.getStyleClass().add(perecible ? "badge-perishable" : "badge-unit");
                tag.setMinWidth(Region.USE_PREF_SIZE);

                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                HBox box = new HBox(8.0, nombre, spacer, tag);
                if (mostrarStock) {
                    Label stock = new Label("Stock: " + item.getStock());
                    stock.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");
                    stock.setMinWidth(Region.USE_PREF_SIZE);
                    box.getChildren().add(stock);
                }
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
                setText(null);
            }
        };
    }
}
