CREATE TABLE clientes (
  id BIGINT NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT NOT NULL,
  nombre VARCHAR(150) NOT NULL,
  telefono VARCHAR(20) DEFAULT NULL,
  activo BIT(1) NOT NULL DEFAULT b'1',
  PRIMARY KEY (id),
  CONSTRAINT fk_clientes_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE INDEX idx_clientes_usuario_id ON clientes (usuario_id);

ALTER TABLE ventas ADD COLUMN cliente_id BIGINT NULL;
ALTER TABLE ventas ADD COLUMN estado ENUM('ACTIVA','ANULADA') NOT NULL DEFAULT 'ACTIVA';
ALTER TABLE ventas ADD CONSTRAINT fk_ventas_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id);
CREATE INDEX idx_ventas_cliente_id ON ventas (cliente_id);

ALTER TABLE creditos ADD COLUMN cliente_id BIGINT NULL;
ALTER TABLE creditos ADD CONSTRAINT fk_creditos_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id);
CREATE INDEX idx_creditos_cliente_id ON creditos (cliente_id);
ALTER TABLE creditos MODIFY COLUMN estado ENUM('PENDIENTE','PAGADO_PARCIAL','PAGADO_TOTAL','VENCIDO','ANULADO') NOT NULL DEFAULT 'PENDIENTE';
