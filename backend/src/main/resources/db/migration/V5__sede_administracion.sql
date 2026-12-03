-- V5: datos administrativos de sedes (dirección, horarios, metadatos de fotografías).
-- Solo CREATE/ALTER aditivo. No modifica V1–V4 ni elimina datos.

ALTER TABLE sedes
    ADD COLUMN direccion VARCHAR(300),
    ADD COLUMN localidad VARCHAR(150);

CREATE TABLE sede_horarios (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sede_id      UUID        NOT NULL,
    dia_semana   SMALLINT    NOT NULL,
    hora_inicio  TIME        NOT NULL,
    hora_fin     TIME        NOT NULL,
    descripcion  VARCHAR(200),
    CONSTRAINT chk_sede_horarios_dia
        CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT chk_sede_horarios_intervalo
        CHECK (hora_inicio < hora_fin),
    CONSTRAINT fk_sede_horarios_sede
        FOREIGN KEY (sede_id) REFERENCES sedes (id) ON DELETE RESTRICT
);

CREATE INDEX ix_sede_horarios_sede_id ON sede_horarios (sede_id);
CREATE INDEX ix_sede_horarios_sede_dia ON sede_horarios (sede_id, dia_semana);

CREATE TABLE sede_fotografias (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sede_id         UUID         NOT NULL,
    nombre_archivo  VARCHAR(255) NOT NULL,
    ruta_relativa   VARCHAR(500) NOT NULL,
    tipo_mime       VARCHAR(100) NOT NULL,
    tamano_bytes    BIGINT       NOT NULL,
    orden           INTEGER      NOT NULL DEFAULT 0,
    creado_en       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
  CONSTRAINT chk_sede_fotografias_tamano
        CHECK (tamano_bytes > 0),
    CONSTRAINT fk_sede_fotografias_sede
        FOREIGN KEY (sede_id) REFERENCES sedes (id) ON DELETE RESTRICT
);

CREATE INDEX ix_sede_fotografias_sede_id ON sede_fotografias (sede_id);