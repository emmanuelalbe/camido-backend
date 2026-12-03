package com.camido.backend.institucion;

import java.util.UUID;

public record MiSolicitudProfesorResponse(
		UUID solicitudId,
		String estado,
		String categoriaNombre) {
}
