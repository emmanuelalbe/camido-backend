package com.camido.backend.institucion;

import java.util.UUID;

public record SedeProfesorResponse(
		UUID id,
		String nombre,
		boolean esPrincipal,
		SedeEstado estado,
		String direccion,
		String localidad) {

	static SedeProfesorResponse desde(Sede sede) {
		return new SedeProfesorResponse(
				sede.getId(),
				sede.getNombre(),
				sede.isEsPrincipal(),
				sede.getEstado(),
				sede.getDireccion(),
				sede.getLocalidad());
	}
}
