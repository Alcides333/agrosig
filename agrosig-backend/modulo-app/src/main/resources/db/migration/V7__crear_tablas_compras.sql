CREATE TABLE proveedores (
  id BIGINT NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT NOT NULL,
  nombre VARCHAR(150) NOT NULL,
  telefono VARCHAR(20) DEFAULT NULL,
  productos_que_suministra TEXT DEFAULT NULL,
  activo BIT(1) NOT NULL DEFAULT b'1',
  fecha_creacion DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_proveedores_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE INDEX idx_proveedores_usuario_id ON proveedores (usuario_id);

CREATE TABLE compras (
  id BIGINT NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT NOT NULL,
  proveedor_id BIGINT DEFAULT NULL,
  total DECIMAL(12,2) NOT NULL,
  observaciones TEXT DEFAULT NULL,
  fecha_compra DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_compras_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
  CONSTRAINT fk_compras_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedores (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE INDEX idx_compras_usuario_id ON compras (usuario_id);
CREATE INDEX idx_compras_fecha_compra ON compras (fecha_compra);
CREATE INDEX idx_compras_proveedor_id ON compras (proveedor_id);

CREATE TABLE items_compra (
  id BIGINT NOT NULL AUTO_INCREMENT,
  compra_id BIGINT NOT NULL,
  producto_id BIGINT NOT NULL,
  nombre_producto VARCHAR(150) NOT NULL,
  cantidad INT NOT NULL,
  precio_unitario DECIMAL(12,2) NOT NULL,
  subtotal DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_items_compra_compra FOREIGN KEY (compra_id) REFERENCES compras (id) ON DELETE CASCADE,
  CONSTRAINT fk_items_compra_producto FOREIGN KEY (producto_id) REFERENCES productos (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE INDEX idx_items_compra_compra_id ON items_compra (compra_id);
CREATE INDEX idx_items_compra_producto_id ON items_compra (producto_id);
