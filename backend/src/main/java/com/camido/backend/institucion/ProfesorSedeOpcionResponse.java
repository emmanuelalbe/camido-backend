package com.camido.backend.institucion;

import java.util.UUID;

public record ProfesorSedeOpcionResponse(UUID membresiaId, UUID usuarioId, String nombreCompleto) {
}