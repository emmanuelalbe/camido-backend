package com.camido.backend.institucion;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import com.camido.backend.usuario.Usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "sede_responsable_historial")
public class SedeResponsableHistorial {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sede_id", nullable = false, updatable = false)
	private Sede sede;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "membresia_anterior_id", nullable = false, updatable = false)
	private Membresia membresiaAnterior;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "membresia_nueva_id", nullable = false, updatable = false)
	private Membresia membresiaNueva;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organizador_usuario_id", nullable = false, updatable = false)
	private Usuario organizador;

	@CreationTimestamp
	@Column(name = "cambiado_en", nullable = false, updatable = false)
	private Instant cambiadoEn;

	protected SedeResponsableHistorial() {
	}

	public SedeResponsableHistorial(Sede sede, Membresia anterior, Membresia nueva, Usuario organizador) {
		this.sede = sede;
		this.membresiaAnterior = anterior;
		this.membresiaNueva = nueva;
		this.organizador = organizador;
	}

	public UUID getId() {
		return id;
	}

	public Membresia getMembresiaAnterior() {
		return membresiaAnterior;
	}

	public Membresia getMembresiaNueva() {
		return membresiaNueva;
	}

	public Usuario getOrganizador() {
		return organizador;
	}

	public Instant getCambiadoEn() {
		return cambiadoEn;
	}
}