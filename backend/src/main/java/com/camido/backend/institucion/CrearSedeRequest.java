package com.camido.backend.institucion;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CrearSedeRequest {

	@NotBlank
	@Size(max = 150)
	private String nombre;

	@NotNull
	private UUID profesorResponsableMembresiaId;

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public UUID getProfesorResponsableMembresiaId() {
		return profesorResponsableMembresiaId;
	}

	public void setProfesorResponsableMembresiaId(UUID profesorResponsableMembresiaId) {
		this.profesorResponsableMembresiaId = profesorResponsableMembresiaId;
	}
}