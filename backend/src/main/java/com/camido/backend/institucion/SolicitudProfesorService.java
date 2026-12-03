package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.camido.backend.categoria.Categoria;
import com.camido.backend.categoria.CategoriaInvalidaException;
import com.camido.backend.categoria.CategoriaRepository;
import com.camido.backend.categoria.DeclaracionCategoria;
import com.camido.backend.categoria.DeclaracionCategoriaRepository;
import com.camido.backend.usuario.Usuario;
import com.camido.backend.usuario.UsuarioRepository;

@Service
public class SolicitudProfesorService {

	static final String MOTIVO_APROBACION = "Aprobada por el organizador";
	static final String MOTIVO_RECHAZO = "Rechazada por el organizador";

	private static final int MAX_RESULTADOS = 20;

	private final UsuarioRepository usuarioRepository;
	private final InstitucionRepository institucionRepository;
	private final MembresiaRepository membresiaRepository;
	private final MembresiaRolSolicitudRepository solicitudRepository;
	private final DeclaracionCategoriaRepository declaracionCategoriaRepository;
	private final CategoriaRepository categoriaRepository;

	public SolicitudProfesorService(
			UsuarioRepository usuarioRepository,
			InstitucionRepository institucionRepository,
			MembresiaRepository membresiaRepository,
			MembresiaRolSolicitudRepository solicitudRepository,
			DeclaracionCategoriaRepository declaracionCategoriaRepository,
			CategoriaRepository categoriaRepository) {
		this.usuarioRepository = usuarioRepository;
		this.institucionRepository = institucionRepository;
		this.membresiaRepository = membresiaRepository;
		this.solicitudRepository = solicitudRepository;
		this.declaracionCategoriaRepository = declaracionCategoriaRepository;
		this.categoriaRepository = categoriaRepository;
	}

	@Transactional(readOnly = true)
	public List<InstitucionBusquedaResponse> buscar(String texto) {
		String filtro = textoBusqueda(texto);
		return institucionRepository
				.buscarActivas(filtro, InstitucionEstado.ACTIVA, PageRequest.of(0, MAX_RESULTADOS))
				.stream()
				.map(institucion -> new InstitucionBusquedaResponse(
						institucion.getId(),
						institucion.getNombre(),
						institucion.getCodigo()))
				.toList();
	}

	@Transactional
	public MiSolicitudProfesorResponse solicitar(UUID usuarioId, UUID institucionId, UUID categoriaId) {
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		Institucion institucion = institucionActiva(institucionId);
		asegurarCategoriaDeclarada(usuario, categoriaId);

		Membresia membresia = membresiaRepository
				.findByUsuario_IdAndInstitucion_Id(usuarioId, institucionId)
				.orElseGet(() -> membresiaRepository.save(Membresia.pendiente(usuario, institucion)));
		if (membresia.getEstado() == MembresiaEstado.BAJA) {
			throw new SolicitudProfesorConflictoException("MEMBRESIA_NO_DISPONIBLE");
		}
		if (membresia.tieneRol(RolInstitucional.PROFESOR)) {
			throw new SolicitudProfesorConflictoException("YA_ES_PROFESOR");
		}
		membresia.reabrirSiFueRechazada();
		if (solicitudRepository.existsByMembresia_IdAndRolAndEstado(
				membresia.getId(),
				RolInstitucional.PROFESOR,
				SolicitudRolEstado.PENDIENTE)) {
			throw new SolicitudProfesorConflictoException("SOLICITUD_DUPLICADA");
		}
		try {
			MembresiaRolSolicitud creada = solicitudRepository.saveAndFlush(
					MembresiaRolSolicitud.pendiente(membresia, RolInstitucional.PROFESOR));
			return miRespuesta(creada);
		}
		catch (DataIntegrityViolationException ex) {
			throw new SolicitudProfesorConflictoException("SOLICITUD_DUPLICADA");
		}
	}

	@Transactional(readOnly = true)
	public MiSolicitudProfesorResponse mia(UUID usuarioId, UUID institucionId) {
		institucionActiva(institucionId);
		return solicitudRepository
				.findDeUsuario(usuarioId, institucionId, RolInstitucional.PROFESOR)
				.stream()
				.findFirst()
				.map(this::miRespuesta)
				.orElseGet(() -> new MiSolicitudProfesorResponse(null, null, categoriaDe(usuarioId)));
	}

	@Transactional(readOnly = true)
	public List<SolicitudProfesorItemResponse> pendientes(UUID usuarioId, UUID institucionId) {
		exigirOrganizador(usuarioId, institucionId);
		return solicitudRepository
				.findPendientes(institucionId, RolInstitucional.PROFESOR, SolicitudRolEstado.PENDIENTE)
				.stream()
				.map(this::item)
				.toList();
	}

	@Transactional
	public SolicitudProfesorItemResponse aprobar(UUID usuarioId, UUID institucionId, UUID solicitudId) {
		Membresia organizador = exigirOrganizador(usuarioId, institucionId);
		MembresiaRolSolicitud solicitud = solicitudPendiente(institucionId, solicitudId);
		Membresia membresia = solicitud.getMembresia();
		membresia.agregarRol(RolInstitucional.PROFESOR);
		membresia.activar();
		solicitud.aprobar(organizador.getUsuario(), MOTIVO_APROBACION);
		return item(solicitud);
	}

	@Transactional
	public SolicitudProfesorItemResponse rechazar(UUID usuarioId, UUID institucionId, UUID solicitudId) {
		Membresia organizador = exigirOrganizador(usuarioId, institucionId);
		MembresiaRolSolicitud solicitud = solicitudPendiente(institucionId, solicitudId);
		solicitud.rechazar(organizador.getUsuario(), MOTIVO_RECHAZO);
		solicitud.getMembresia().rechazarSiNoTieneRoles();
		return item(solicitud);
	}

	private MembresiaRolSolicitud solicitudPendiente(UUID institucionId, UUID solicitudId) {
		MembresiaRolSolicitud solicitud = solicitudRepository
				.findByIdAndInstitucionForUpdate(solicitudId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		if (solicitud.getRol() != RolInstitucional.PROFESOR) {
			throw new InstitucionNoDisponibleException();
		}
		if (solicitud.getEstado() != SolicitudRolEstado.PENDIENTE) {
			throw new SolicitudProfesorConflictoException("SOLICITUD_YA_RESUELTA");
		}
		return solicitud;
	}

	private Membresia exigirOrganizador(UUID usuarioId, UUID institucionId) {
		Membresia membresia = membresiaRepository
				.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA)
				.orElseThrow(InstitucionNoDisponibleException::new);
		if (!membresia.tieneRol(RolInstitucional.ORGANIZADOR)) {
			throw new AccesoInstitucionDenegadoException();
		}
		return membresia;
	}

	private Institucion institucionActiva(UUID institucionId) {
		return institucionRepository.findById(institucionId)
				.filter(institucion -> institucion.getEstado() == InstitucionEstado.ACTIVA)
				.orElseThrow(InstitucionNoDisponibleException::new);
	}

	private void asegurarCategoriaDeclarada(Usuario usuario, UUID categoriaId) {
		if (declaracionCategoriaRepository.existsByUsuario_Id(usuario.getId())) {
			return;
		}
		if (categoriaId == null) {
			throw new CategoriaDeclaracionRequeridaException();
		}
		Categoria categoria = categoriaRepository.findByIdAndActivoTrue(categoriaId)
				.orElseThrow(CategoriaInvalidaException::new);
		declaracionCategoriaRepository.save(new DeclaracionCategoria(usuario, categoria));
	}

	private MiSolicitudProfesorResponse miRespuesta(MembresiaRolSolicitud solicitud) {
		return new MiSolicitudProfesorResponse(
				solicitud.getId(),
				solicitud.getEstado().name(),
				categoriaDe(solicitud.getMembresia().getUsuario().getId()));
	}

	private SolicitudProfesorItemResponse item(MembresiaRolSolicitud solicitud) {
		Usuario solicitante = solicitud.getMembresia().getUsuario();
		return new SolicitudProfesorItemResponse(
				solicitud.getId(),
				solicitante.getApellido() + ", " + solicitante.getNombre(),
				categoriaDe(solicitante.getId()),
				solicitud.getEstado().name(),
				solicitud.getFechaSolicitud());
	}

	private String categoriaDe(UUID usuarioId) {
		return declaracionCategoriaRepository.findByUsuario_Id(usuarioId)
				.map(declaracion -> declaracion.getCategoria().getNombre())
				.orElse(null);
	}

	private static String textoBusqueda(String texto) {
		if (texto == null) {
			throw new SolicitudDatosInvalidosException();
		}
		String limpio = texto.trim();
		if (limpio.length() < 2 || limpio.length() > 150) {
			throw new SolicitudDatosInvalidosException();
		}
		return limpio.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
