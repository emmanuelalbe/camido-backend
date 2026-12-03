package com.camido.backend.institucion;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "instituciones")
public class Institucion {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "nombre", nullable = false, length = 150)
	private String nombre;

	@Column(name = "codigo", nullable = false, length = 50)
	private String codigo;

	@CreationTimestamp
	@Column(name = "fecha_creacion", nullable = false, updatable = false)
	private Instant fechaCreacion;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado", nullable = false, length = 20)
	private InstitucionEstado estado;

	protected Institucion() {
	}

	public Institucion(String nombre, String codigo) {
		this.nombre = nombre;
		this.codigo = codigo;
		this.estado = InstitucionEstado.ACTIVA;
	}

	public UUID getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public String getCodigo() {
		return codigo;
	}

	public Instant getFechaCreacion() {
		return fechaCreacion;
	}

	public InstitucionEstado getEstado() {
		return estado;
	}
}
