package com.camido.backend.institucion;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public class CambiarProfesorResponsableRequest {

	@NotNull
	private UUID profesorResponsableMembresiaId;

	public UUID getProfesorResponsableMembresiaId() {
		return profesorResponsableMembresiaId;
	}

	public void setProfesorResponsableMembresiaId(UUID profesorResponsableMembresiaId) {
		this.profesorResponsableMembresiaId = profesorResponsableMembresiaId;
	}
}