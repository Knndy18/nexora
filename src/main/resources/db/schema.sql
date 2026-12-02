-- ========================================================
-- NEXORA - Esquema de Base de Datos SQLite (DDL)
-- ========================================================

-- TABLAS PRINCIPALES
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS categoria (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL UNIQUE,
    descripcion TEXT
);

CREATE TABLE IF NOT EXISTS proveedor (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL,
    ruc TEXT NOT NULL UNIQUE,
    telefono TEXT,
    email TEXT,
    direccion TEXT
);

CREATE TABLE IF NOT EXISTS producto (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    codigo TEXT NOT NULL UNIQUE,
    nombre TEXT NOT NULL,
    id_categoria INTEGER NOT NULL REFERENCES categoria(id),
    precio_compra REAL NOT NULL CHECK (precio_compra >= 0),
    precio_venta REAL NOT NULL CHECK (precio_venta >= 0),
    stock INTEGER NOT NULL DEFAULT 0 CHECK (stock >= 0),
    stock_minimo INTEGER NOT NULL DEFAULT 0,
    tipo TEXT NOT NULL CHECK (tipo IN ('UNITARIO', 'PERECIBLE')),
    fecha_vencimiento TEXT,
    activo INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS lote_producto (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_producto INTEGER NOT NULL REFERENCES producto(id),
    codigo_lote TEXT NOT NULL,
    fecha_ingreso TEXT NOT NULL,
    fecha_vencimiento TEXT,
    cantidad_disponible INTEGER NOT NULL DEFAULT 0 CHECK (cantidad_disponible >= 0),
    cantidad_inicial INTEGER NOT NULL DEFAULT 0 CHECK (cantidad_inicial >= 0),
    costo_unitario REAL NOT NULL DEFAULT 0 CHECK (costo_unitario >= 0),
    estado TEXT NOT NULL DEFAULT 'VIGENTE' CHECK (estado IN ('VIGENTE', 'PROXIMO_A_VENCER', 'VENCIDO')),
    UNIQUE(id_producto, codigo_lote)
);

CREATE TABLE IF NOT EXISTS regla_descuento_vencimiento (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    dias_restantes INTEGER NOT NULL,
    porcentaje REAL NOT NULL CHECK (porcentaje >= 0 AND porcentaje <= 100),
    activa INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS historial_descuento (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_lote INTEGER NOT NULL REFERENCES lote_producto(id),
    id_venta INTEGER REFERENCES venta(id),
    porcentaje REAL NOT NULL,
    monto REAL NOT NULL,
    motivo TEXT NOT NULL,
    fecha TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS venta (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    fecha TEXT NOT NULL,
    subtotal REAL NOT NULL,
    descuento REAL NOT NULL DEFAULT 0,
    total REAL NOT NULL,
    id_usuario INTEGER REFERENCES usuario(id),
    estado TEXT NOT NULL DEFAULT 'COMPLETADA',
    motivo_anulacion TEXT
);

CREATE TABLE IF NOT EXISTS detalle_venta (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_venta INTEGER NOT NULL REFERENCES venta(id) ON DELETE CASCADE,
    id_producto INTEGER NOT NULL REFERENCES producto(id),
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    precio_unitario REAL NOT NULL,
    subtotal REAL NOT NULL,
    id_lote INTEGER REFERENCES lote_producto(id)
);

CREATE TABLE IF NOT EXISTS compra (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_proveedor INTEGER NOT NULL REFERENCES proveedor(id),
    fecha TEXT NOT NULL,
    total REAL NOT NULL,
    comprobante TEXT,
    id_usuario INTEGER REFERENCES usuario(id)
);

CREATE TABLE IF NOT EXISTS detalle_compra (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_compra INTEGER NOT NULL REFERENCES compra(id) ON DELETE CASCADE,
    id_producto INTEGER NOT NULL REFERENCES producto(id),
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    precio_unitario REAL NOT NULL,
    subtotal REAL NOT NULL
);

CREATE TABLE IF NOT EXISTS movimiento_stock (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_producto INTEGER NOT NULL REFERENCES producto(id),
    tipo TEXT NOT NULL CHECK (tipo IN ('ENTRADA', 'SALIDA', 'AJUSTE')),
    cantidad INTEGER NOT NULL,
    fecha TEXT NOT NULL,
    motivo TEXT,
    id_usuario INTEGER REFERENCES usuario(id)
);

CREATE TABLE IF NOT EXISTS usuario (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombres TEXT NOT NULL,
    apellidos TEXT NOT NULL,
    nombre_usuario TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    rol TEXT NOT NULL CHECK (rol IN ('ADMINISTRADOR', 'EMPLEADO')),
    activo INTEGER NOT NULL DEFAULT 1,
    fecha_creacion TEXT NOT NULL,
    ultimo_acceso TEXT
);

CREATE TABLE IF NOT EXISTS auditoria (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_usuario INTEGER REFERENCES usuario(id),
    accion TEXT NOT NULL,
    entidad TEXT,
    entidad_id INTEGER,
    detalle TEXT,
    fecha TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS detalle_venta_lote (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_detalle_venta INTEGER NOT NULL REFERENCES detalle_venta(id) ON DELETE CASCADE,
    id_lote INTEGER NOT NULL REFERENCES lote_producto(id),
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    precio_unitario REAL NOT NULL,
    porcentaje_descuento REAL NOT NULL DEFAULT 0,
    subtotal REAL NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_producto_codigo ON producto(codigo);
CREATE INDEX IF NOT EXISTS idx_producto_categoria ON producto(id_categoria);
CREATE INDEX IF NOT EXISTS idx_venta_fecha ON venta(fecha);
CREATE INDEX IF NOT EXISTS idx_compra_fecha ON compra(fecha);
CREATE INDEX IF NOT EXISTS idx_movimiento_producto ON movimiento_stock(id_producto);
CREATE INDEX IF NOT EXISTS idx_lote_producto ON lote_producto(id_producto);
CREATE INDEX IF NOT EXISTS idx_lote_vencimiento ON lote_producto(fecha_vencimiento);
CREATE INDEX IF NOT EXISTS idx_usuario_nombre ON usuario(nombre_usuario);
CREATE INDEX IF NOT EXISTS idx_auditoria_usuario ON auditoria(id_usuario);
CREATE INDEX IF NOT EXISTS idx_auditoria_fecha ON auditoria(fecha);
