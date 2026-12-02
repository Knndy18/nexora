package com.nexora.util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.*;

/**
 * Inicializador seguro de SQLite.
 * Crea o actualiza el esquema y configura las reglas predeterminadas.
 * No inserta catálogo, ventas, proveedores ni movimientos ficticios.
 */
public class DatabaseInitializer {

    public static synchronized void initialize() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            executeSchemaScript(conn);
            inicializarConfiguracionPredeterminada(conn);
            inicializarUsuarioAdministrador(conn);
            seedDatosPruebaEnBaseTemporal(conn);
            migrarTablasOperativas(conn);
        } catch (Exception e) {
            System.err.println("Error al inicializar la base de datos: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void executeSchemaScript(Connection conn) throws Exception {
        InputStream is = DatabaseInitializer.class.getResourceAsStream("/db/schema.sql");
        if (is == null) {
            throw new IllegalStateException("No se encontró el archivo /db/schema.sql en resources.");
        }

        StringBuilder sql = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().startsWith("--")) {
                    continue;
                }
                sql.append(line).append("\n");
            }
        }

        String[] statements = sql.toString().split(";");
        try (Statement stmt = conn.createStatement()) {
            for (String statement : statements) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
        }
    }

    private static void inicializarConfiguracionPredeterminada(Connection conn) throws SQLException {
        try (PreparedStatement count = conn.prepareStatement("SELECT COUNT(*) FROM regla_descuento_vencimiento");
             ResultSet rs = count.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String sql = "INSERT INTO regla_descuento_vencimiento(dias_restantes, porcentaje, activa) VALUES (?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int[][] reglas = {{30, 5}, {15, 10}, {7, 20}, {3, 40}};
            for (int[] regla : reglas) {
                ps.setInt(1, regla[0]);
                ps.setInt(2, regla[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void inicializarUsuarioAdministrador(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM usuario")) {
            if (rs.next() && rs.getInt(1) > 0) return;
        }

        String passwordHash = org.mindrot.jbcrypt.BCrypt.hashpw("Admin123!", org.mindrot.jbcrypt.BCrypt.gensalt(12));
        String sql = "INSERT INTO usuario(nombres,apellidos,nombre_usuario,password_hash,rol,activo,fecha_creacion,ultimo_acceso) VALUES(?,?,?,?,?,?,?,NULL)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "Administrador");
            ps.setString(2, "del sistema");
            ps.setString(3, "admin");
            ps.setString(4, passwordHash);
            ps.setString(5, "ADMINISTRADOR");
            ps.setInt(6, 1);
            ps.setString(7, java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            ps.executeUpdate();
        }
    }

    private static void seedDatosPruebaEnBaseTemporal(Connection conn) throws SQLException {
        String dbUrl = DatabaseConnection.getDatabaseUrl();
        if (!dbUrl.contains("target/test_dbs/")) return;

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM producto")) {
            if (rs.next() && rs.getInt(1) > 0) return;
        }

        conn.setAutoCommit(false);
        try {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO categoria(id,nombre,descripcion) VALUES(1,'General','Datos temporales de prueba')")) {
                ps.executeUpdate();
            }
            String sql = "INSERT INTO producto(id,codigo,nombre,id_categoria,precio_compra,precio_venta,stock,stock_minimo,tipo,fecha_vencimiento,activo) " +
                    "VALUES(?,?,?,?,?,?,?,?,?,?,1)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                Object[][] productos = {
                    {1, "TEST-001", "Producto uno", 2.0, 3.0, 24, 5, "UNITARIO", null},
                    {2, "TEST-002", "Producto dos", 3.0, 5.0, 15, 5, "UNITARIO", null},
                    {3, "TEST-003", "Producto tres", 1.0, 2.0, 5, 2, "UNITARIO", null}
                };
                for (Object[] p : productos) {
                    ps.setInt(1, (int) p[0]); ps.setString(2, (String) p[1]); ps.setString(3, (String) p[2]);
                    ps.setInt(4, 1); ps.setDouble(5, (double) p[3]); ps.setDouble(6, (double) p[4]);
                    ps.setInt(7, (int) p[5]); ps.setInt(8, (int) p[6]); ps.setString(9, (String) p[7]);
                    if (p[8] == null) ps.setNull(10, java.sql.Types.VARCHAR); else ps.setString(10, p[8].toString());
                    ps.executeUpdate();
                }
            }
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private static void migrarTablasOperativas(Connection conn) throws SQLException {
        agregarColumnaSiNoExiste(conn, "venta", "id_usuario", "INTEGER REFERENCES usuario(id)");
        agregarColumnaSiNoExiste(conn, "venta", "estado", "TEXT NOT NULL DEFAULT 'COMPLETADA'");
        agregarColumnaSiNoExiste(conn, "venta", "motivo_anulacion", "TEXT");
        agregarColumnaSiNoExiste(conn, "compra", "id_usuario", "INTEGER REFERENCES usuario(id)");
        agregarColumnaSiNoExiste(conn, "movimiento_stock", "id_usuario", "INTEGER REFERENCES usuario(id)");
        agregarColumnaSiNoExiste(conn, "detalle_venta", "id_lote", "INTEGER REFERENCES lote_producto(id)");
        agregarColumnaSiNoExiste(conn, "lote_producto", "cantidad_inicial", "INTEGER NOT NULL DEFAULT 0");
        agregarColumnaSiNoExiste(conn, "lote_producto", "costo_unitario", "REAL NOT NULL DEFAULT 0");
        crearTablaDetalleVentaLoteSiExisteDetalle(conn);
        migrarStockPerecibleALotes(conn);
    }

    private static void agregarColumnaSiNoExiste(Connection conn, String tabla, String columna, String definicion) throws SQLException {
        boolean existe = false;
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("PRAGMA table_info(" + tabla + ")")) {
            while (rs.next()) {
                if (columna.equalsIgnoreCase(rs.getString("name"))) {
                    existe = true;
                    break;
                }
            }
        }
        if (!existe) {
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("ALTER TABLE " + tabla + " ADD COLUMN " + columna + " " + definicion);
            }
        }
    }

    private static void crearTablaDetalleVentaLoteSiExisteDetalle(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS detalle_venta_lote (id INTEGER PRIMARY KEY AUTOINCREMENT, id_detalle_venta INTEGER NOT NULL REFERENCES detalle_venta(id) ON DELETE CASCADE, id_lote INTEGER NOT NULL REFERENCES lote_producto(id), cantidad INTEGER NOT NULL CHECK(cantidad > 0), precio_unitario REAL NOT NULL, porcentaje_descuento REAL NOT NULL DEFAULT 0, subtotal REAL NOT NULL)");
        }
    }

    private static void migrarStockPerecibleALotes(Connection conn) throws SQLException {
        String sql = "SELECT p.id,p.codigo,p.stock,p.precio_compra,p.fecha_vencimiento " +
                "FROM producto p WHERE p.tipo='PERECIBLE' AND p.stock>0 AND p.activo=1 " +
                "AND NOT EXISTS (SELECT 1 FROM lote_producto l WHERE l.id_producto=p.id AND l.cantidad_disponible>0)";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int idProducto = rs.getInt("id");
                int stock = rs.getInt("stock");
                String codigo = rs.getString("codigo");
                String fecha = rs.getString("fecha_vencimiento");
                String fechaIngreso = java.time.LocalDate.now().toString();

                String insert = "INSERT INTO lote_producto(id_producto,codigo_lote,fecha_ingreso,fecha_vencimiento,cantidad_disponible,cantidad_inicial,costo_unitario,estado) VALUES(?,?,?,?,?,?,?,?)";
                try (PreparedStatement lote = conn.prepareStatement(insert)) {
                    lote.setInt(1, idProducto);
                    lote.setString(2, codigo + "-AUTO");
                    lote.setString(3, fechaIngreso);
                    if (fecha != null && !fecha.isBlank()) lote.setString(4, fecha); else lote.setNull(4, java.sql.Types.VARCHAR);
                    lote.setInt(5, stock);
                    lote.setInt(6, stock);
                    lote.setDouble(7, rs.getDouble("precio_compra"));
                    lote.setString(8, "VIGENTE");
                    lote.executeUpdate();
                }
            }
        }
    }
}
