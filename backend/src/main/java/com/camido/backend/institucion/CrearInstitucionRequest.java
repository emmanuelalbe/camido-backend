package com.camido.backend.institucion;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CrearInstitucionRequest {

	@NotBlank
	@Size(max = 150)
	private String nombre;

	/**
	 * Obligatorio solo si el usuario aún no tiene declaración de categoría.
	 * Si ya existe una declaración válida, se ignora (no se sobrescribe).
	 */
	private UUID categoriaId;

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public UUID getCategoriaId() {
		return categoriaId;
	}

	public void setCategoriaId(UUID categoriaId) {
		this.categoriaId = categoriaId;
	}
}
