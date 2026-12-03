-- V4: sedes institucionales.
-- Solo CREATE. No modifica V1–V3 ni datos existentes.
--
-- El profesor responsable se modela con la membresía (usuario↔institución)
-- que ya tiene rol PROFESOR en membresia_roles. Sin entidad/rol "titular".

CREATE TABLE sedes (
    id                                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    institucion_id                      UUID         NOT NULL,
    nombre                              VARCHAR(150) NOT NULL,
    es_principal                        BOOLEAN      NOT NULL DEFAULT FALSE,
    estado                              VARCHAR(20)  NOT NULL,
    profesor_responsable_membresia_id   UUID         NOT NULL,
    fecha_creacion                      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_sedes_estado
        CHECK (estado IN ('ACTIVA', 'INACTIVA')),
    CONSTRAINT fk_sedes_institucion
        FOREIGN KEY (institucion_id) REFERENCES instituciones (id) ON DELETE RESTRICT,
    CONSTRAINT fk_sedes_profesor_responsable_membresia
        FOREIGN KEY (profesor_responsable_membresia_id) REFERENCES membresias (id) ON DELETE RESTRICT
);

-- Una sola Sede Principal por institución.
CREATE UNIQUE INDEX uq_sedes_principal_por_institucion
    ON sedes (institucion_id)
    WHERE es_principal = TRUE;

CREATE INDEX ix_sedes_institucion_id ON sedes (institucion_id);
CREATE INDEX ix_sedes_profesor_responsable_membresia_id
    ON sedes (profesor_responsable_membresia_id);
