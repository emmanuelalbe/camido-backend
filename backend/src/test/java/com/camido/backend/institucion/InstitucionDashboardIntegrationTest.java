package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.camido.backend.support.AbstractPostgresIntegrationTest;
import com.camido.backend.support.IntegrationTestDbCleanup;
import com.camido.backend.support.PostgresIntegrationTest;
import com.camido.backend.usuario.Usuario;
import com.camido.backend.usuario.UsuarioEstado;
import com.camido.backend.usuario.UsuarioRepository;

/**
 * Integración del dashboard contra PostgreSQL de pruebas (DB_TEST_*).
 * Solo crea/elimina datos de esta prueba.
 */
@PostgresIntegrationTest
class InstitucionDashboardIntegrationTest extends AbstractPostgresIntegrationTest {

	private static final long TS = System.currentTimeMillis();

	@Autowired
	private InstitucionService institucionService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private UUID organizadorId;
	private UUID categoriaId;
	private final List<UUID> usuariosExtra = new ArrayList<>();
	private final List<UUID> instituciones = new ArrayList<>();
	private final List<UUID> membresiasExtra = new ArrayList<>();
	private final List<UUID> sedesExtra = new ArrayList<>();

	@BeforeEach
	void setUp() {
		usuariosExtra.clear();
		instituciones.clear();
		membresiasExtra.clear();
		sedesExtra.clear();
		organizadorId = null;
		organizadorId = usuarioRepository.saveAndFlush(nuevoUsuario("org." + TS + "@example.com")).getId();
		categoriaId = jdbcTemplate.queryForObject(
				"SELECT id FROM categorias WHERE activo = TRUE ORDER BY orden ASC LIMIT 1",
				UUID.class);
	}

	@AfterEach
	void limpiar() {
		for (UUID sedeId : sedesExtra) {
			IntegrationTestDbCleanup.borrarSede(jdbcTemplate, sedeId);
		}
		for (UUID institucionId : instituciones) {
			IntegrationTestDbCleanup.borrarSedesDeInstitucion(jdbcTemplate, institucionId);
			jdbcTemplate.update(
					"""
					DELETE FROM membresia_roles
					WHERE membresia_id IN (SELECT id FROM membresias WHERE institucion_id = ?)
					""",
					institucionId);
			jdbcTemplate.update("DELETE FROM membresias WHERE institucion_id = ?", institucionId);
			jdbcTemplate.update("DELETE FROM instituciones WHERE id = ?", institucionId);
		}
		if (organizadorId != null) {
			jdbcTemplate.update("DELETE FROM declaraciones_categoria WHERE usuario_id = ?", organizadorId);
			jdbcTemplate.update("DELETE FROM usuarios WHERE id = ?", organizadorId);
		}
		for (UUID usuarioId : usuariosExtra) {
			jdbcTemplate.update("DELETE FROM declaraciones_categoria WHERE usuario_id = ?", usuarioId);
			jdbcTemplate.update("DELETE FROM usuarios WHERE id = ?", usuarioId);
		}
	}

	@Test
	void dashboardDeInstitucionRecienCreada() {
		InstitucionDetalleResponse creada = crearInstitucion("E2E Dash Alpha");
		InstitucionDashboardResponse dashboard = institucionService.dashboard(organizadorId, creada.id());

		assertEquals(creada.nombre(), dashboard.nombre());
		assertEquals(creada.codigo(), dashboard.codigo());
		assertEquals(1L, dashboard.sedesActivas());
		assertEquals(1L, dashboard.profesoresActivos());
		assertEquals(0L, dashboard.alumnosActivos());
		assertEquals(creada.sedePrincipal().id(), dashboard.sedePrincipal().id());
		assertTrue(dashboard.sedePrincipal().esPrincipal());
	}

	@Test
	void listarOrganizadasDevuelveSoloInstitucionesActivasDelOrganizador() {
		InstitucionDetalleResponse propia = crearInstitucion("E2E List Propia");
		UUID profesorId = altaUsuarioExtra("list.prof." + TS + "@example.com");
		altaMembresiaConRol(profesorId, propia.id(), "PROFESOR");

		InstitucionDetalleResponse segunda = crearInstitucion("E2E List Segunda");
		List<InstitucionResumenResponse> organizadas = institucionService.listarOrganizadas(organizadorId);
		List<InstitucionResumenResponse> delProfesor = institucionService.listarOrganizadas(profesorId);

		assertEquals(2, organizadas.size());
		assertTrue(organizadas.stream().anyMatch(i -> i.id().equals(propia.id())));
		assertTrue(organizadas.stream().anyMatch(i -> i.id().equals(segunda.id())));
		assertTrue(delProfesor.isEmpty());
	}

	@Test
	void noCuentaSedesInactivasYCuentaProfesorUnaSolaVezAunqueTengaVariasSedes() {
		InstitucionDetalleResponse creada = crearInstitucion("E2E Dash Beta");
		UUID profesorId = altaUsuarioExtra("prof." + TS + "@example.com");
		UUID membresiaProfesor = altaMembresiaConRol(profesorId, creada.id(), "PROFESOR");

		UUID sedeInactiva = UUID.randomUUID();
		sedesExtra.add(sedeInactiva);
		jdbcTemplate.update(
				"""
				INSERT INTO sedes (id, institucion_id, nombre, es_principal, estado, profesor_responsable_membresia_id)
				VALUES (?, ?, 'Sede Cerrada', FALSE, 'INACTIVA', ?)
				""",
				sedeInactiva,
				creada.id(),
				creada.sedePrincipal().profesorResponsableMembresiaId());

		UUID sedeExtra = UUID.randomUUID();
		sedesExtra.add(sedeExtra);
		jdbcTemplate.update(
				"""
				INSERT INTO sedes (id, institucion_id, nombre, es_principal, estado, profesor_responsable_membresia_id)
				VALUES (?, ?, 'Sede Norte', FALSE, 'ACTIVA', ?)
				""",
				sedeExtra,
				creada.id(),
				membresiaProfesor);

		InstitucionDashboardResponse dashboard = institucionService.dashboard(organizadorId, creada.id());

		assertEquals(2L, dashboard.sedesActivas());
		assertEquals(2L, dashboard.profesoresActivos());
		assertEquals(0L, dashboard.alumnosActivos());
	}

	@Test
	void cuentaAlumnoActivoYExcluyeMembresiaInactiva() {
		InstitucionDetalleResponse creada = crearInstitucion("E2E Dash Gamma");
		UUID alumnoActivo = altaUsuarioExtra("alumno.ok." + TS + "@example.com");
		UUID alumnoBaja = altaUsuarioExtra("alumno.baja." + TS + "@example.com");
		altaMembresiaConRol(alumnoActivo, creada.id(), "ALUMNO");
		UUID membresiaBaja = altaMembresiaConEstado(alumnoBaja, creada.id(), "BAJA");
		jdbcTemplate.update(
				"INSERT INTO membresia_roles (membresia_id, rol) VALUES (?, 'ALUMNO')",
				membresiaBaja);

		InstitucionDashboardResponse dashboard = institucionService.dashboard(organizadorId, creada.id());

		assertEquals(1L, dashboard.alumnosActivos());
		assertEquals(1L, dashboard.profesoresActivos());
	}

	@Test
	void personaConVariosRolesCuentaEnCadaIndicador() {
		InstitucionDetalleResponse creada = crearInstitucion("E2E Dash Delta");
		UUID mixto = altaUsuarioExtra("mixto." + TS + "@example.com");
		UUID membresia = altaMembresiaConEstado(mixto, creada.id(), "ACTIVA");
		jdbcTemplate.update(
				"INSERT INTO membresia_roles (membresia_id, rol) VALUES (?, 'PROFESOR'), (?, 'ALUMNO')",
				membresia,
				membresia);

		InstitucionDashboardResponse dashboard = institucionService.dashboard(organizadorId, creada.id());

		assertEquals(2L, dashboard.profesoresActivos());
		assertEquals(1L, dashboard.alumnosActivos());
	}

	@Test
	void usuarioDeOtraInstitucionNoConsultaDashboardAjeno() {
		InstitucionDetalleResponse propia = crearInstitucion("E2E Dash Propia");
		UUID otro = altaUsuarioExtra("otro.org." + TS + "@example.com");
		CrearInstitucionRequest request = new CrearInstitucionRequest();
		request.setNombre("E2E Dash Ajena");
		request.setCategoriaId(categoriaId);
		InstitucionDetalleResponse ajena = institucionService.crear(otro, request);
		instituciones.add(ajena.id());

		assertThrows(
				InstitucionNoDisponibleException.class,
				() -> institucionService.dashboard(organizadorId, ajena.id()));
		assertEquals(propia.id(), institucionService.dashboard(organizadorId, propia.id()).id());
	}

	@Test
	void profesorSinRolOrganizadorNoAccedeAlDashboard() {
		InstitucionDetalleResponse creada = crearInstitucion("E2E Dash Epsilon");
		UUID profesorId = altaUsuarioExtra("solo.prof." + TS + "@example.com");
		altaMembresiaConRol(profesorId, creada.id(), "PROFESOR");

		assertThrows(
				AccesoInstitucionDenegadoException.class,
				() -> institucionService.dashboard(profesorId, creada.id()));
	}

	private InstitucionDetalleResponse crearInstitucion(String nombre) {
		CrearInstitucionRequest request = new CrearInstitucionRequest();
		request.setNombre(nombre);
		request.setCategoriaId(categoriaId);
		InstitucionDetalleResponse creada = institucionService.crear(organizadorId, request);
		instituciones.add(creada.id());
		return creada;
	}

	private UUID altaUsuarioExtra(String email) {
		UUID id = usuarioRepository.saveAndFlush(nuevoUsuario(email)).getId();
		usuariosExtra.add(id);
		return id;
	}

	private UUID altaMembresiaConRol(UUID usuarioId, UUID institucionId, String rol) {
		UUID membresiaId = altaMembresiaConEstado(usuarioId, institucionId, "ACTIVA");
		jdbcTemplate.update(
				"INSERT INTO membresia_roles (membresia_id, rol) VALUES (?, ?)",
				membresiaId,
				rol);
		return membresiaId;
	}

	private UUID altaMembresiaConEstado(UUID usuarioId, UUID institucionId, String estado) {
		UUID membresiaId = UUID.randomUUID();
		membresiasExtra.add(membresiaId);
		jdbcTemplate.update(
				"""
				INSERT INTO membresias (id, usuario_id, institucion_id, estado, fecha_solicitud, fecha_aprobacion)
				VALUES (?, ?, ?, ?, NOW(), CASE WHEN ? = 'ACTIVA' THEN NOW() ELSE NULL END)
				""",
				membresiaId,
				usuarioId,
				institucionId,
				estado,
				estado);
		return membresiaId;
	}

	private Usuario nuevoUsuario(String email) {
		try {
			var ctor = Usuario.class.getDeclaredConstructor();
			ctor.setAccessible(true);
			Usuario usuario = ctor.newInstance();
			usuario.setNombre("E2E");
			usuario.setApellido("Dash");
			usuario.setEmail(email);
			usuario.setPasswordHash(passwordEncoder.encode("clave-segura-1"));
			usuario.setFechaNacimiento(LocalDate.of(1990, 1, 1));
			usuario.setEmailVerificado(true);
			usuario.setEstado(UsuarioEstado.ACTIVO);
			return usuario;
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
