package com.camido.backend.institucion;

import java.util.UUID;

public record InstitucionResumenResponse(
		UUID id,
		String nombre,
		String codigo,
		InstitucionEstado estado) {

	static InstitucionResumenResponse desde(Institucion institucion) {
		return new InstitucionResumenResponse(
				institucion.getId(),
				institucion.getNombre(),
				institucion.getCodigo(),
				institucion.getEstado());
	}
}
