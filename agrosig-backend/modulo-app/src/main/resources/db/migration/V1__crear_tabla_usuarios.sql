CREATE TABLE usuarios (
  id BIGINT NOT NULL AUTO_INCREMENT,
  activo BIT(1) NOT NULL,
  contrasena VARCHAR(255) NOT NULL,
  email VARCHAR(150) NOT NULL,
  nombre VARCHAR(100) NOT NULL,
  nombre_negocio VARCHAR(150) DEFAULT NULL,
  telefono VARCHAR(20) DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_usuarios_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE productos (
  id BIGINT NOT NULL AUTO_INCREMENT,
  activo BIT(1) NOT NULL,
  descripcion VARCHAR(300) DEFAULT NULL,
  nombre VARCHAR(150) NOT NULL,
  precio_compra DECIMAL(10,2) NOT NULL,
  precio_venta DECIMAL(10,2) NOT NULL,
  stock_actual INT NOT NULL,
  stock_minimo INT NOT NULL,
  unidad_medida VARCHAR(50) DEFAULT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ventas (
  id BIGINT NOT NULL AUTO_INCREMENT,
  fecha_venta DATETIME(6) NOT NULL,
  nombre_cliente VARCHAR(150) DEFAULT NULL,
  tipo_pago ENUM('CONTADO','CREDITO') NOT NULL,
  total_venta DECIMAL(12,2) NOT NULL,
  usuario_id BIGINT NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE items_venta (
  id BIGINT NOT NULL AUTO_INCREMENT,
  cantidad INT NOT NULL,
  nombre_producto VARCHAR(255) NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  producto_id BIGINT NOT NULL,
  subtotal DECIMAL(12,2) NOT NULL,
  venta_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_items_venta_venta (venta_id),
  CONSTRAINT fk_items_venta_venta FOREIGN KEY (venta_id) REFERENCES ventas (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE creditos (
  id BIGINT NOT NULL AUTO_INCREMENT,
  descripcion VARCHAR(300) DEFAULT NULL,
  estado ENUM('PAGADO_PARCIAL','PAGADO_TOTAL','PENDIENTE','VENCIDO') NOT NULL,
  fecha_credito DATETIME(6) NOT NULL,
  fecha_vencimiento DATE DEFAULT NULL,
  monto_pagado DECIMAL(12,2) NOT NULL,
  monto_total DECIMAL(12,2) NOT NULL,
  nombre_cliente VARCHAR(150) NOT NULL,
  telefono_cliente VARCHAR(20) DEFAULT NULL,
  usuario_id BIGINT NOT NULL,
  venta_id BIGINT DEFAULT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
