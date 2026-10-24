-- Historial de abonos de cada crédito. Las filas son inmutables: solo se insertan.
-- Los abonos registrados antes de esta versión no tienen fila aquí; monto_pagado
-- en creditos sigue siendo la fuente de verdad del saldo.
CREATE TABLE pagos_credito (
  id BIGINT NOT NULL AUTO_INCREMENT,
  credito_id BIGINT NOT NULL,
  monto DECIMAL(12,2) NOT NULL,
  fecha_pago DATETIME(6) NOT NULL,
  observaciones TEXT DEFAULT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_pagos_credito_credito FOREIGN KEY (credito_id) REFERENCES creditos (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE INDEX idx_pagos_credito_credito_id ON pagos_credito (credito_id);
