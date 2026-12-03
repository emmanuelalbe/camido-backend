package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.camido.backend.categoria.DeclaracionCategoria;
import com.camido.backend.categoria.DeclaracionCategoriaRepository;

@Service
public class ProfesorPanelService {

	private final MembresiaRepository membresiaRepository;
	private final SedeRepository sedeRepository;
	private final DeclaracionCategoriaRepository declaracionCategoriaRepository;

	public ProfesorPanelService(
			MembresiaRepository membresiaRepository,
			SedeRepository sedeRepository,
			DeclaracionCategoriaRepository declaracionCategoriaRepository) {
		this.membresiaRepository = membresiaRepository;
		this.sedeRepository = sedeRepository;
		this.declaracionCategoriaRepository = declaracionCategoriaRepository;
	}

	@Transactional(readOnly = true)
	public List<InstitucionResumenResponse> listar(UUID usuarioId) {
		return membresiaRepository
				.findInstitucionesOrganizadas(
						usuarioId,
						MembresiaEstado.ACTIVA,
						RolInstitucional.PROFESOR,
						InstitucionEstado.ACTIVA)
				.stream()
				.map(InstitucionResumenResponse::desde)
				.toList();
	}

	@Transactional(readOnly = true)
	public PanelProfesorResponse panel(UUID usuarioId, UUID institucionId) {
		Membresia membresia = exigirProfesor(usuarioId, institucionId);
		List<SedeProfesorResponse> sedes = sedesACargo(institucionId, membresia.getId());
		return armar(membresia, sedes);
	}

	@Transactional(readOnly = true)
	public SedeProfesorResponse sede(UUID usuarioId, UUID institucionId, UUID sedeId) {
		Membresia membresia = exigirProfesor(usuarioId, institucionId);
		Sede sede = sedeRepository.findByIdAndInstitucion_Id(sedeId, institucionId)
				.filter(candidata -> candidata.getProfesorResponsable().getId().equals(membresia.getId()))
				.orElseThrow(InstitucionNoDisponibleException::new);
		return SedeProfesorResponse.desde(sede);
	}

	private List<SedeProfesorResponse> sedesACargo(UUID institucionId, UUID membresiaId) {
		return sedeRepository
				.findByInstitucion_IdAndProfesorResponsable_IdOrderByEsPrincipalDescNombreAsc(
						institucionId,
						membresiaId)
				.stream()
				.map(SedeProfesorResponse::desde)
				.toList();
	}

	private PanelProfesorResponse armar(Membresia membresia, List<SedeProfesorResponse> sedes) {
		var usuario = membresia.getUsuario();
		var institucion = membresia.getInstitucion();
		return new PanelProfesorResponse(
				institucion.getId(),
				institucion.getNombre(),
				institucion.getCodigo(),
				usuario.getNombre(),
				usuario.getApellido(),
				usuario.getEmail(),
				categoriaDeclarada(usuario.getId()),
				sedes.size(),
				sedes);
	}

	private PanelProfesorResponse.CategoriaDeclaradaResponse categoriaDeclarada(UUID usuarioId) {
		return declaracionCategoriaRepository.findByUsuario_Id(usuarioId)
				.map(ProfesorPanelService::declarada)
				.orElse(null);
	}

	private static PanelProfesorResponse.CategoriaDeclaradaResponse declarada(DeclaracionCategoria declaracion) {
		var categoria = declaracion.getCategoria();
		return new PanelProfesorResponse.CategoriaDeclaradaResponse(
				categoria.getId(),
				categoria.getCodigo(),
				categoria.getNombre());
	}

	private Membresia exigirProfesor(UUID usuarioId, UUID institucionId) {
		Membresia membresia = membresiaRepository
				.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA)
				.orElseThrow(InstitucionNoDisponibleException::new);
		if (!membresia.tieneRol(RolInstitucional.PROFESOR)) {
			throw new AccesoInstitucionDenegadoException();
		}
		return membresia;
	}
}
