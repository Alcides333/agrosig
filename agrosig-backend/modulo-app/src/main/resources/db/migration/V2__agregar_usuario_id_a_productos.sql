ALTER TABLE productos ADD COLUMN usuario_id BIGINT NULL;
UPDATE productos SET usuario_id = 1 WHERE usuario_id IS NULL;
ALTER TABLE productos MODIFY COLUMN usuario_id BIGINT NOT NULL;
CREATE INDEX idx_productos_usuario_id ON productos (usuario_id);
