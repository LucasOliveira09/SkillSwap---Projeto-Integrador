ALTER TABLE anuncios ADD COLUMN destaque_ate DATETIME(6) NULL;
CREATE INDEX idx_anuncios_destaque_ate ON anuncios (destaque_ate);

CREATE TABLE patrocinios (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    anuncio_id BIGINT NOT NULL,
    usuario_id BIGINT NOT NULL,
    plano VARCHAR(20) NOT NULL,
    dias INT NOT NULL,
    valor DECIMAL(10,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    criado_em DATETIME(6) NOT NULL,
    decidido_em DATETIME(6) NULL,
    decidido_por_id BIGINT NULL,
    inicio_em DATETIME(6) NULL,
    fim_em DATETIME(6) NULL,
    CONSTRAINT fk_patrocinio_anuncio FOREIGN KEY (anuncio_id) REFERENCES anuncios (id) ON DELETE CASCADE,
    CONSTRAINT fk_patrocinio_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_patrocinio_decidido_por FOREIGN KEY (decidido_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_patrocinios_status_criado ON patrocinios (status, criado_em, id);
CREATE INDEX idx_patrocinios_usuario ON patrocinios (usuario_id, criado_em);
