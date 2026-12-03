package com.camido.backend.institucion;

import java.util.UUID;

public record SedeListadoItemResponse(
		UUID id,
		String nombre,
		boolean esPrincipal,
		SedeEstado estado,
		String profesorResponsableNombre,
		String ubicacionResumen) {
}