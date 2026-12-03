package com.camido.backend.institucion;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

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
@Table(name = "sede_fotografias")
public class SedeFotografia {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sede_id", nullable = false, updatable = false)
	private Sede sede;

	@Column(name = "nombre_archivo", nullable = false, length = 255)
	private String nombreArchivo;

	@Column(name = "ruta_relativa", nullable = false, length = 500)
	private String rutaRelativa;

	@Column(name = "tipo_mime", nullable = false, length = 100)
	private String tipoMime;

	@Column(name = "tamano_bytes", nullable = false)
	private long tamanoBytes;

	@Column(name = "orden", nullable = false)
	private int orden;

	@CreationTimestamp
	@Column(name = "creado_en", nullable = false, updatable = false)
	private Instant creadoEn;

	protected SedeFotografia() {
	}

	public SedeFotografia(
			Sede sede,
			String nombreArchivo,
			String rutaRelativa,
			String tipoMime,
			long tamanoBytes,
			int orden) {
		this.sede = sede;
		this.nombreArchivo = nombreArchivo;
		this.rutaRelativa = rutaRelativa;
		this.tipoMime = tipoMime;
		this.tamanoBytes = tamanoBytes;
		this.orden = orden;
	}

	public UUID getId() {
		return id;
	}

	public Sede getSede() {
		return sede;
	}

	public String getNombreArchivo() {
		return nombreArchivo;
	}

	public String getRutaRelativa() {
		return rutaRelativa;
	}

	public String getTipoMime() {
		return tipoMime;
	}

	public long getTamanoBytes() {
		return tamanoBytes;
	}

	public int getOrden() {
		return orden;
	}

	void actualizarRutaRelativa(String rutaRelativa) {
		this.rutaRelativa = rutaRelativa;
	}
}