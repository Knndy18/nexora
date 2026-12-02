# NEXORA

Sistema de escritorio para la gestión de inventario, compras, ventas y reportes.

## Requisitos

- Java JDK 21
- Maven 3.9 o superior

En Linux también puede ejecutarse con el wrapper una vez agregado `mvnw`.

## Ejecución

```bash
mvn javafx:run
```

## Pruebas

```bash
mvn test
```

## Características

- Catálogo de productos y categorías
- Gestión de proveedores y compras
- Punto de venta con cálculo de totales
- Control de stock, movimientos y ajustes
- Reportes financieros
- Productos perecibles con lotes, vencimiento y FEFO
- Reglas configurables de descuento por vencimiento
- Base de datos SQLite local

La base de datos se crea en `nexora.db`. Una base nueva no incorpora catálogo, ventas o proveedores ficticios; estos datos se administran desde la aplicación.

## Tecnologías

- Java 21
- JavaFX 21
- SQLite
- JDBC
- Maven
- JUnit 5
