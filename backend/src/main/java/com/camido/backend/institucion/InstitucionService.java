package com.camido.backend.institucion;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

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
public class InstitucionService {

	private static final int MAX_INTENTOS_CODIGO = 8;
	private static final Set<RolInstitucional> ROLES_FUNDADOR =
			EnumSet.of(RolInstitucional.ORGANIZADOR, RolInstitucional.PROFESOR);

	private final UsuarioRepository usuarioRepository;
	private final InstitucionRepository institucionRepository;
	private final MembresiaRepository membresiaRepository;
	private final SedeRepository sedeRepository;
	private final DeclaracionCategoriaRepository declaracionCategoriaRepository;
	private final CategoriaRepository categoriaRepository;

	public InstitucionService(
			UsuarioRepository usuarioRepository,
			InstitucionRepository institucionRepository,
			MembresiaRepository membresiaRepository,
			SedeRepository sedeRepository,
			DeclaracionCategoriaRepository declaracionCategoriaRepository,
			CategoriaRepository categoriaRepository) {
		this.usuarioRepository = usuarioRepository;
		this.institucionRepository = institucionRepository;
		this.membresiaRepository = membresiaRepository;
		this.sedeRepository = sedeRepository;
		this.declaracionCategoriaRepository = declaracionCategoriaRepository;
		this.categoriaRepository = categoriaRepository;
	}

	@Transactional
	public InstitucionDetalleResponse crear(UUID usuarioId, CrearInstitucionRequest request) {
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(InstitucionNoDisponibleException::new);

		asegurarCategoriaDeclarada(usuario, request.getCategoriaId());

		String nombre = request.getNombre().trim();
		Institucion institucion = institucionRepository.saveAndFlush(new Institucion(nombre, codigoUnico(nombre)));

		Membresia membresia = membresiaRepository.saveAndFlush(new Membresia(usuario, institucion, ROLES_FUNDADOR));
		Sede sedePrincipal = sedeRepository.saveAndFlush(Sede.principal(institucion, membresia));

		return respuesta(institucion, membresia, sedePrincipal);
	}

	@Transactional(readOnly = true)
	public List<InstitucionResumenResponse> listarOrganizadas(UUID usuarioId) {
		return membresiaRepository
				.findInstitucionesOrganizadas(
						usuarioId,
						MembresiaEstado.ACTIVA,
						RolInstitucional.ORGANIZADOR,
						InstitucionEstado.ACTIVA)
				.stream()
				.map(InstitucionResumenResponse::desde)
				.toList();
	}

	@Transactional(readOnly = true)
	public InstitucionDetalleResponse obtener(UUID usuarioId, UUID institucionId) {
		Membresia membresia = membresiaRepository
				.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA)
				.orElseThrow(InstitucionNoDisponibleException::new);
		Institucion institucion = membresia.getInstitucion();
		Sede sedePrincipal = sedeRepository.findByInstitucion_IdAndEsPrincipalTrue(institucion.getId())
				.orElseThrow(InstitucionNoDisponibleException::new);
		return respuesta(institucion, membresia, sedePrincipal);
	}

	@Transactional(readOnly = true)
	public InstitucionDashboardResponse dashboard(UUID usuarioId, UUID institucionId) {
		Institucion institucion = exigirOrganizador(usuarioId, institucionId);
		Sede sedePrincipal = sedeRepository.findByInstitucion_IdAndEsPrincipalTrue(institucion.getId())
				.orElseThrow(InstitucionNoDisponibleException::new);

		long sedesActivas = sedeRepository.countByInstitucion_IdAndEstado(institucion.getId(), SedeEstado.ACTIVA);
		long profesoresActivos = membresiaRepository.contarUsuariosDistintosConRol(
				institucion.getId(), MembresiaEstado.ACTIVA, RolInstitucional.PROFESOR);
		long alumnosActivos = membresiaRepository.contarUsuariosDistintosConRol(
				institucion.getId(), MembresiaEstado.ACTIVA, RolInstitucional.ALUMNO);

		return new InstitucionDashboardResponse(
				institucion.getId(),
				institucion.getNombre(),
				institucion.getCodigo(),
				sedesActivas,
				profesoresActivos,
				alumnosActivos,
				new InstitucionDashboardResponse.SedeResumenResponse(
						sedePrincipal.getId(),
						sedePrincipal.getNombre(),
						sedePrincipal.isEsPrincipal()));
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

	private String codigoUnico(String nombre) {
		for (int intento = 0; intento < MAX_INTENTOS_CODIGO; intento++) {
			String codigo = CodigoInstitucionGenerator.generar(nombre);
			if (!institucionRepository.existsByCodigoIgnoreCase(codigo)) {
				return codigo;
			}
		}
		throw new IllegalStateException("No se pudo generar un código único para la institución");
	}

	private static InstitucionDetalleResponse respuesta(
			Institucion institucion,
			Membresia membresiaUsuario,
			Sede sedePrincipal) {
		List<RolInstitucional> roles = membresiaUsuario.getRoles().stream().sorted().toList();
		Membresia responsable = sedePrincipal.getProfesorResponsable();
		return new InstitucionDetalleResponse(
				institucion.getId(),
				institucion.getNombre(),
				institucion.getCodigo(),
				institucion.getEstado(),
				roles,
				new InstitucionDetalleResponse.SedePrincipalResponse(
						sedePrincipal.getId(),
						sedePrincipal.getNombre(),
						sedePrincipal.isEsPrincipal(),
						responsable.getUsuario().getId(),
						responsable.getId()));
	}
}
