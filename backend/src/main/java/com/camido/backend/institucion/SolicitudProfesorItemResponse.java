package com.camido.backend.institucion;

import java.time.Instant;
import java.util.UUID;

public record SolicitudProfesorItemResponse(
		UUID id,
		String solicitanteNombre,
		String categoriaNombre,
		String estado,
		Instant fechaSolicitud) {
}
