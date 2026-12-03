package com.camido.backend.institucion;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "sedes")
public class Sede {

	public static final String NOMBRE_SEDE_PRINCIPAL = "Sede Principal";

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "institucion_id", nullable = false, updatable = false)
	private Institucion institucion;

	@Column(name = "nombre", nullable = false, length = 150)
	private String nombre;

	@Column(name = "es_principal", nullable = false)
	private boolean esPrincipal;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado", nullable = false, length = 20)
	private SedeEstado estado;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "profesor_responsable_membresia_id", nullable = false)
	private Membresia profesorResponsable;

	@Column(name = "direccion", length = 300)
	private String direccion;

	@Column(name = "localidad", length = 150)
	private String localidad;

	@CreationTimestamp
	@Column(name = "fecha_creacion", nullable = false, updatable = false)
	private Instant fechaCreacion;

	protected Sede() {
	}

	public static Sede principal(Institucion institucion, Membresia profesorResponsable) {
		Sede sede = new Sede();
		sede.institucion = institucion;
		sede.nombre = NOMBRE_SEDE_PRINCIPAL;
		sede.esPrincipal = true;
		sede.estado = SedeEstado.ACTIVA;
		sede.profesorResponsable = profesorResponsable;
		return sede;
	}

	public static Sede secundaria(Institucion institucion, String nombre, Membresia profesorResponsable) {
		Sede sede = new Sede();
		sede.institucion = institucion;
		sede.nombre = nombre.trim();
		sede.esPrincipal = false;
		sede.estado = SedeEstado.ACTIVA;
		sede.profesorResponsable = profesorResponsable;
		return sede;
	}

	public void actualizarDatosAdministrativos(String nombre, String direccion, String localidad) {
		this.nombre = nombre.trim();
		this.direccion = normalizarTextoOpcional(direccion, 300);
		this.localidad = normalizarTextoOpcional(localidad, 150);
	}

	private static String normalizarTextoOpcional(String valor, int maximo) {
		if (valor == null) {
			return null;
		}
		String texto = valor.trim();
		if (texto.isEmpty()) {
			return null;
		}
		if (texto.length() > maximo) {
			throw new SedeDatosInvalidosException();
		}
		return texto;
	}

	public UUID getId() {
		return id;
	}

	public Institucion getInstitucion() {
		return institucion;
	}

	public String getNombre() {
		return nombre;
	}

	public boolean isEsPrincipal() {
		return esPrincipal;
	}

	public SedeEstado getEstado() {
		return estado;
	}

	public Membresia getProfesorResponsable() {
		return profesorResponsable;
	}

	public void asignarProfesorResponsable(Membresia profesorResponsable) {
		this.profesorResponsable = profesorResponsable;
	}

	public Instant getFechaCreacion() {
		return fechaCreacion;
	}

	public String getDireccion() {
		return direccion;
	}

	public String getLocalidad() {
		return localidad;
	}
}
