package com.camido.backend.institucion;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.camido.backend.usuario.Usuario;

@Service
public class SedeService {

	private final MembresiaRepository membresiaRepository;
	private final SedeRepository sedeRepository;
	private final SedeHorarioRepository sedeHorarioRepository;
	private final SedeFotografiaRepository sedeFotografiaRepository;
	private final SedeFotoAlmacenamiento sedeFotoAlmacenamiento;
	private final SedeResponsableHistorialRepository sedeResponsableHistorialRepository;

	public SedeService(
			MembresiaRepository membresiaRepository,
			SedeRepository sedeRepository,
			SedeHorarioRepository sedeHorarioRepository,
			SedeFotografiaRepository sedeFotografiaRepository,
			SedeFotoAlmacenamiento sedeFotoAlmacenamiento,
			SedeResponsableHistorialRepository sedeResponsableHistorialRepository) {
		this.membresiaRepository = membresiaRepository;
		this.sedeRepository = sedeRepository;
		this.sedeHorarioRepository = sedeHorarioRepository;
		this.sedeFotografiaRepository = sedeFotografiaRepository;
		this.sedeFotoAlmacenamiento = sedeFotoAlmacenamiento;
		this.sedeResponsableHistorialRepository = sedeResponsableHistorialRepository;
	}

	@Transactional(readOnly = true)
	public List<SedeListadoItemResponse> listar(UUID usuarioId, UUID institucionId) {
		Institucion institucion = exigirOrganizador(usuarioId, institucionId);
		return sedeRepository.findByInstitucion_IdOrderByEsPrincipalDescNombreAsc(institucion.getId()).stream()
				.map(this::aItemListado)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<ProfesorSedeOpcionResponse> profesoresParaNuevaSede(UUID usuarioId, UUID institucionId) {
		exigirOrganizador(usuarioId, institucionId);
		return membresiaRepository
				.findProfesoresActivos(institucionId, MembresiaEstado.ACTIVA, RolInstitucional.PROFESOR)
				.stream()
				.map(this::aOpcionProfesor)
				.toList();
	}

	@Transactional
	public SedeDetalleResponse crear(UUID usuarioId, UUID institucionId, CrearSedeRequest request) {
		Institucion institucion = exigirOrganizador(usuarioId, institucionId);
		Membresia profesor = exigirProfesorResponsable(institucionId, request.getProfesorResponsableMembresiaId());
		Sede sede = sedeRepository.saveAndFlush(Sede.secundaria(institucion, request.getNombre(), profesor));
		return detalleCompleto(sede);
	}

	@Transactional(readOnly = true)
	public SedeDetalleResponse obtener(UUID usuarioId, UUID institucionId, UUID sedeId) {
		exigirOrganizador(usuarioId, institucionId);
		Sede sede = sedeRepository.findByIdAndInstitucion_Id(sedeId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		return detalleCompleto(sede);
	}

	@Transactional
	public SedeDetalleResponse cambiarProfesorResponsable(
			UUID usuarioId,
			UUID institucionId,
			UUID sedeId,
			UUID nuevoProfesorMembresiaId) {
		exigirOrganizador(usuarioId, institucionId);
		Sede sede = sedeRepository.findByIdAndInstitucionForUpdate(sedeId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		Membresia anterior = sede.getProfesorResponsable();
		if (anterior.getId().equals(nuevoProfesorMembresiaId)) {
			return detalleCompleto(sede);
		}
		Membresia nuevo = exigirProfesorResponsable(institucionId, nuevoProfesorMembresiaId);
		Membresia organizador = membresiaRepository
				.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA)
				.orElseThrow(InstitucionNoDisponibleException::new);
		sede.asignarProfesorResponsable(nuevo);
		sedeResponsableHistorialRepository.save(
				new SedeResponsableHistorial(sede, anterior, nuevo, organizador.getUsuario()));
		sedeRepository.flush();
		return detalleCompleto(sede);
	}

	@Transactional(readOnly = true)
	public List<SedeResponsableHistorialItemResponse> historialResponsables(
			UUID usuarioId,
			UUID institucionId,
			UUID sedeId) {
		exigirOrganizador(usuarioId, institucionId);
		sedeRepository.findByIdAndInstitucion_Id(sedeId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		return sedeResponsableHistorialRepository.findBySede_IdOrderByCambiadoEnDesc(sedeId).stream()
				.map(item -> new SedeResponsableHistorialItemResponse(
						item.getId(),
						item.getMembresiaAnterior().getId(),
						nombreCompleto(item.getMembresiaAnterior().getUsuario()),
						item.getMembresiaNueva().getId(),
						nombreCompleto(item.getMembresiaNueva().getUsuario()),
						item.getCambiadoEn(),
						nombreCompleto(item.getOrganizador())))
				.toList();
	}

	@Transactional
	public SedeDetalleResponse actualizar(
			UUID usuarioId,
			UUID institucionId,
			UUID sedeId,
			ActualizarSedeRequest request) {
		exigirOrganizador(usuarioId, institucionId);
		Sede sede = sedeRepository.findByIdAndInstitucion_Id(sedeId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		String nombre = request.getNombre().trim();
		if (nombre.isEmpty() || nombre.length() > 150) {
			throw new SedeDatosInvalidosException();
		}
		sede.actualizarDatosAdministrativos(nombre, request.getDireccion(), request.getLocalidad());
		reemplazarHorarios(sede, request.getHorarios());
		sedeRepository.flush();
		return detalleCompleto(sede);
	}

	@Transactional
	public SedeDetalleResponse subirFotografia(
			UUID usuarioId,
			UUID institucionId,
			UUID sedeId,
			MultipartFile archivo) throws IOException {
		exigirOrganizador(usuarioId, institucionId);
		Sede sede = sedeRepository.findByIdAndInstitucion_Id(sedeId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		if (!sedeFotoAlmacenamiento.subidaHabilitada()) {
			throw new AlmacenamientoFotosNoDisponibleException();
		}
		String nombreArchivo = archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "foto";
		int orden = sedeFotografiaRepository.countBySede_Id(sedeId);
		String tipoMime = archivo.getContentType() != null ? archivo.getContentType() : "application/octet-stream";
		SedeFotografia foto = sedeFotografiaRepository.saveAndFlush(new SedeFotografia(
				sede,
				nombreArchivo,
				"pendiente",
				tipoMime,
				archivo.getSize(),
				orden));
		String ruta = sedeFotoAlmacenamiento.guardar(institucionId, sedeId, foto.getId(), archivo);
		foto.actualizarRutaRelativa(ruta);
		sedeFotografiaRepository.save(foto);
		return detalleCompleto(sede);
	}

	@Transactional
	public SedeDetalleResponse eliminarFotografia(UUID usuarioId, UUID institucionId, UUID sedeId, UUID fotoId)
			throws IOException {
		exigirOrganizador(usuarioId, institucionId);
		Sede sede = sedeRepository.findByIdAndInstitucion_Id(sedeId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		SedeFotografia foto = sedeFotografiaRepository.findByIdAndSede_Id(fotoId, sedeId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		sedeFotoAlmacenamiento.eliminar(foto.getRutaRelativa());
		sedeFotografiaRepository.delete(foto);
		return detalleCompleto(sede);
	}

	@Transactional(readOnly = true)
	public Resource contenidoFotografia(UUID usuarioId, UUID institucionId, UUID sedeId, UUID fotoId) {
		exigirOrganizador(usuarioId, institucionId);
		sedeRepository.findByIdAndInstitucion_Id(sedeId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		SedeFotografia foto = sedeFotografiaRepository.findByIdAndSede_Id(fotoId, sedeId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		return sedeFotoAlmacenamiento.leer(foto.getRutaRelativa());
	}

	@Transactional(readOnly = true)
	public String tipoMimeFotografia(UUID usuarioId, UUID institucionId, UUID sedeId, UUID fotoId) {
		exigirOrganizador(usuarioId, institucionId);
		sedeRepository.findByIdAndInstitucion_Id(sedeId, institucionId)
				.orElseThrow(InstitucionNoDisponibleException::new);
		return sedeFotografiaRepository.findByIdAndSede_Id(fotoId, sedeId)
				.orElseThrow(InstitucionNoDisponibleException::new)
				.getTipoMime();
	}

	private void reemplazarHorarios(Sede sede, List<ActualizarSedeRequest.SedeHorarioEntrada> entradas) {
		sedeHorarioRepository.deleteBySede_Id(sede.getId());
		sedeHorarioRepository.flush();
		List<SedeHorario> horarios = new ArrayList<>();
		for (ActualizarSedeRequest.SedeHorarioEntrada entrada : entradas) {
			validarHorario(entrada);
			horarios.add(new SedeHorario(
					sede,
					entrada.getDiaSemana(),
					entrada.getHoraInicio(),
					entrada.getHoraFin(),
					entrada.getDescripcion()));
		}
		sedeHorarioRepository.saveAll(horarios);
	}

	private static void validarHorario(ActualizarSedeRequest.SedeHorarioEntrada entrada) {
		try {
			DiaSemana.desdeValor(entrada.getDiaSemana());
		}
		catch (SedeDatosInvalidosException ex) {
			throw ex;
		}
		if (entrada.getHoraInicio() == null
				|| entrada.getHoraFin() == null
				|| !entrada.getHoraInicio().isBefore(entrada.getHoraFin())) {
			throw new SedeDatosInvalidosException();
		}
	}

	private Membresia exigirProfesorResponsable(UUID institucionId, UUID membresiaId) {
		Membresia membresia = membresiaRepository.findByIdAndInstitucion_Id(membresiaId, institucionId)
				.orElseThrow(ProfesorResponsableInvalidoException::new);
		if (membresia.getEstado() != MembresiaEstado.ACTIVA || !membresia.tieneRol(RolInstitucional.PROFESOR)) {
			throw new ProfesorResponsableInvalidoException();
		}
		return membresia;
	}

	private SedeDetalleResponse detalleCompleto(Sede sede) {
		Institucion institucion = sede.getInstitucion();
		Membresia responsable = sede.getProfesorResponsable();
		Usuario usuario = responsable.getUsuario();
		List<SedeHorario> horarios = sedeHorarioRepository.findBySede_IdOrderByDiaSemanaAscHoraInicioAsc(sede.getId());
		List<SedeFotografia> fotografias =
				sedeFotografiaRepository.findBySede_IdOrderByOrdenAscCreadoEnAsc(sede.getId());
		return new SedeDetalleResponse(
				sede.getId(),
				institucion.getId(),
				institucion.getNombre(),
				sede.getNombre(),
				sede.isEsPrincipal(),
				sede.getEstado(),
				new SedeDetalleResponse.ProfesorResponsableResponse(
						responsable.getId(),
						usuario.getId(),
						nombreCompleto(usuario)),
				sede.getDireccion(),
				sede.getLocalidad(),
				horarios.stream()
						.map(h -> new SedeDetalleResponse.SedeHorarioResponse(
								h.getId(),
								DiaSemana.desdeValor(h.getDiaSemana()),
								h.getHoraInicio(),
								h.getHoraFin(),
								h.getDescripcion()))
						.toList(),
				fotografias.stream()
						.map(f -> new SedeDetalleResponse.SedeFotografiaResponse(
								f.getId(), f.getNombreArchivo(), f.getTipoMime(), f.getTamanoBytes(), f.getOrden()))
						.toList(),
				sedeFotoAlmacenamiento.subidaHabilitada());
	}

	private SedeListadoItemResponse aItemListado(Sede sede) {
		Usuario usuario = sede.getProfesorResponsable().getUsuario();
		return new SedeListadoItemResponse(
				sede.getId(),
				sede.getNombre(),
				sede.isEsPrincipal(),
				sede.getEstado(),
				nombreCompleto(usuario),
				ubicacionResumen(sede));
	}

	private ProfesorSedeOpcionResponse aOpcionProfesor(Membresia membresia) {
		Usuario usuario = membresia.getUsuario();
		return new ProfesorSedeOpcionResponse(membresia.getId(), usuario.getId(), nombreCompleto(usuario));
	}

	private static String ubicacionResumen(Sede sede) {
		if (sede.getDireccion() != null && !sede.getDireccion().isBlank()) {
			return sede.getDireccion();
		}
		if (sede.getLocalidad() != null && !sede.getLocalidad().isBlank()) {
			return sede.getLocalidad();
		}
		return null;
	}

	private static String nombreCompleto(Usuario usuario) {
		return usuario.getApellido() + ", " + usuario.getNombre();
	}

	private Institucion exigirOrganizador(UUID usuarioId, UUID institucionId) {
		Membresia membresia = membresiaRepository
				.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA)
				.orElseThrow(InstitucionNoDisponibleException::new);
		if (!membresia.tieneRol(RolInstitucional.ORGANIZADOR)) {
			throw new AccesoInstitucionDenegadoException();
		}
		return membresia.getInstitucion();
	}

}