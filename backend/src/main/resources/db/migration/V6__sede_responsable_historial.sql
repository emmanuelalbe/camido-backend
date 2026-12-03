-- V6: historial de cambios de profesor responsable.
-- No modifica V1–V5 ni rellena asignaciones anteriores a esta tabla.
-- El responsable vigente sigue en sedes.profesor_responsable_membresia_id.

CREATE TABLE sede_responsable_historial (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sede_id                 UUID        NOT NULL,
    membresia_anterior_id   UUID        NOT NULL,
    membresia_nueva_id      UUID        NOT NULL,
    organizador_usuario_id  UUID        NOT NULL,
    cambiado_en             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_sede_resp_hist_sede
        FOREIGN KEY (sede_id) REFERENCES sedes (id) ON DELETE RESTRICT,
    CONSTRAINT fk_sede_resp_hist_anterior
        FOREIGN KEY (membresia_anterior_id) REFERENCES membresias (id) ON DELETE RESTRICT,
    CONSTRAINT fk_sede_resp_hist_nueva
        FOREIGN KEY (membresia_nueva_id) REFERENCES membresias (id) ON DELETE RESTRICT,
    CONSTRAINT fk_sede_resp_hist_organizador
        FOREIGN KEY (organizador_usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT
);

CREATE INDEX ix_sede_resp_hist_sede_id ON sede_responsable_historial (sede_id, cambiado_en DESC);