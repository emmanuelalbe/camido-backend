package com.camido.backend.institucion;

import java.time.Instant;
import java.util.UUID;

public record SedeResponsableHistorialItemResponse(
		UUID id,
		UUID membresiaAnteriorId,
		String profesorAnteriorNombre,
		UUID membresiaNuevaId,
		String profesorNuevoNombre,
		Instant cambiadoEn,
		String organizadorNombre) {
}