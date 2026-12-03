package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * Integración contra PostgreSQL de pruebas (DB_TEST_*).
 * Crea y elimina únicamente los datos de esta prueba.
 */
@PostgresIntegrationTest
class InstitucionIntegrationTest extends AbstractPostgresIntegrationTest {

	private static final String EMAIL =
			"e2e.institucion." + System.currentTimeMillis() + "@example.com";

	@Autowired
	private InstitucionService institucionService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private UUID usuarioId;
	private UUID categoriaId;
	private final List<UUID> institucionesCreadas = new ArrayList<>();

	@BeforeEach
	void setUp() {
		institucionesCreadas.clear();
		usuarioId = null;
		Usuario usuario = newUsuario();
		usuarioId = usuarioRepository.saveAndFlush(usuario).getId();
		categoriaId = jdbcTemplate.queryForObject(
				"SELECT id FROM categorias WHERE activo = TRUE ORDER BY orden ASC LIMIT 1",
				UUID.class);
		assertNotNull(categoriaId);
	}

	@AfterEach
	void limpiar() {
		if (usuarioId == null) {
			return;
		}
		for (UUID institucionId : institucionesCreadas) {
			IntegrationTestDbCleanup.borrarSedesDeInstitucion(jdbcTemplate, institucionId);
		}
		jdbcTemplate.update(
				"""
				DELETE FROM membresia_roles
				WHERE membresia_id IN (SELECT id FROM membresias WHERE usuario_id = ?)
				""",
				usuarioId);
		jdbcTemplate.update("DELETE FROM membresias WHERE usuario_id = ?", usuarioId);
		for (UUID institucionId : institucionesCreadas) {
			jdbcTemplate.update("DELETE FROM instituciones WHERE id = ?", institucionId);
		}
		jdbcTemplate.update("DELETE FROM declaraciones_categoria WHERE usuario_id = ?", usuarioId);
		jdbcTemplate.update("DELETE FROM usuarios WHERE id = ?", usuarioId);
	}

	@Test
	void creaInstitucionAtomicaConSedeYRoles() {
		CrearInstitucionRequest request = new CrearInstitucionRequest();
		request.setNombre("E2E Institucion Alpha");
		request.setCategoriaId(categoriaId);

		InstitucionDetalleResponse creada = institucionService.crear(usuarioId, request);
		institucionesCreadas.add(creada.id());

		assertEquals("E2E Institucion Alpha", creada.nombre());
		assertNotNull(creada.codigo());
		assertEquals(
				Set.of(RolInstitucional.ORGANIZADOR, RolInstitucional.PROFESOR),
				Set.copyOf(creada.roles()));
		assertTrue(creada.sedePrincipal().esPrincipal());
		assertEquals(usuarioId, creada.sedePrincipal().profesorResponsableUsuarioId());

		Long sedesPrincipales = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM sedes WHERE institucion_id = ? AND es_principal = TRUE",
				Long.class,
				creada.id());
		assertEquals(1L, sedesPrincipales);

		InstitucionDetalleResponse consultada = institucionService.obtener(usuarioId, creada.id());
		assertEquals(creada.codigo(), consultada.codigo());
	}

	@Test
	void permiteVariasInstitucionesSinMezclarMembresias() {
		CrearInstitucionRequest a = new CrearInstitucionRequest();
		a.setNombre("E2E Institucion Beta");
		a.setCategoriaId(categoriaId);
		CrearInstitucionRequest b = new CrearInstitucionRequest();
		b.setNombre("E2E Institucion Gamma");

		InstitucionDetalleResponse primera = institucionService.crear(usuarioId, a);
		InstitucionDetalleResponse segunda = institucionService.crear(usuarioId, b);
		institucionesCreadas.add(primera.id());
		institucionesCreadas.add(segunda.id());

		assertNotEquals(primera.id(), segunda.id());
		assertNotEquals(primera.codigo().toLowerCase(), segunda.codigo().toLowerCase());

		List<Map<String, Object>> membresias = jdbcTemplate.queryForList(
				"SELECT id, institucion_id FROM membresias WHERE usuario_id = ? ORDER BY fecha_solicitud",
				usuarioId);
		assertEquals(2, membresias.size());
		assertNotEquals(membresias.get(0).get("institucion_id"), membresias.get(1).get("institucion_id"));
	}

	@Test
	void noCreaInstitucionSinCategoriaSiFaltaDeclaracion() {
		CrearInstitucionRequest request = new CrearInstitucionRequest();
		request.setNombre("E2E Institucion Sin Categoria");

		assertThrows(
				CategoriaDeclaracionRequeridaException.class,
				() -> institucionService.crear(usuarioId, request));

		Long instituciones = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM instituciones WHERE nombre = ?",
				Long.class,
				"E2E Institucion Sin Categoria");
		assertEquals(0L, instituciones);
	}

	private Usuario newUsuario() {
		try {
			var ctor = Usuario.class.getDeclaredConstructor();
			ctor.setAccessible(true);
			Usuario usuario = ctor.newInstance();
			usuario.setNombre("E2E");
			usuario.setApellido("Institucion");
			usuario.setEmail(EMAIL);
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
