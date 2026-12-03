package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.camido.backend.categoria.CategoriaRepository;
import com.camido.backend.categoria.DeclaracionCategoriaRepository;
import com.camido.backend.usuario.Usuario;
import com.camido.backend.usuario.UsuarioRepository;

class InstitucionDashboardServiceTest {

	private UsuarioRepository usuarios;
	private InstitucionRepository instituciones;
	private MembresiaRepository membresias;
	private SedeRepository sedes;
	private InstitucionService service;

	private UUID usuarioId;
	private UUID institucionId;
	private UUID sedeId;
	private Institucion institucion;
	private Membresia membresiaOrganizador;
	private Sede sedePrincipal;

	@BeforeEach
	void setUp() {
		usuarios = Mockito.mock(UsuarioRepository.class);
		instituciones = Mockito.mock(InstitucionRepository.class);
		membresias = Mockito.mock(MembresiaRepository.class);
		sedes = Mockito.mock(SedeRepository.class);
		service = new InstitucionService(
				usuarios,
				instituciones,
				membresias,
				sedes,
				Mockito.mock(DeclaracionCategoriaRepository.class),
				Mockito.mock(CategoriaRepository.class));

		usuarioId = UUID.randomUUID();
		institucionId = UUID.randomUUID();
		sedeId = UUID.randomUUID();
		Usuario usuario = usuario(usuarioId);
		institucion = institucion(institucionId, "Dojo Central", "DOJO-CENTRAL-AB12");
		membresiaOrganizador = membresia(
				UUID.randomUUID(),
				usuario,
				institucion,
				EnumSet.of(RolInstitucional.ORGANIZADOR, RolInstitucional.PROFESOR));
		sedePrincipal = sede(sedeId, institucion, membresiaOrganizador, true, SedeEstado.ACTIVA);
	}

	@Test
	void organizadorObtieneResumenConConteos() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(membresiaOrganizador));
		when(sedes.findByInstitucion_IdAndEsPrincipalTrue(institucionId)).thenReturn(Optional.of(sedePrincipal));
		when(sedes.countByInstitucion_IdAndEstado(institucionId, SedeEstado.ACTIVA)).thenReturn(2L);
		when(membresias.contarUsuariosDistintosConRol(
				institucionId, MembresiaEstado.ACTIVA, RolInstitucional.PROFESOR))
				.thenReturn(3L);
		when(membresias.contarUsuariosDistintosConRol(
				institucionId, MembresiaEstado.ACTIVA, RolInstitucional.ALUMNO))
				.thenReturn(0L);

		InstitucionDashboardResponse dashboard = service.dashboard(usuarioId, institucionId);

		assertEquals(institucionId, dashboard.id());
		assertEquals("Dojo Central", dashboard.nombre());
		assertEquals("DOJO-CENTRAL-AB12", dashboard.codigo());
		assertEquals(2L, dashboard.sedesActivas());
		assertEquals(3L, dashboard.profesoresActivos());
		assertEquals(0L, dashboard.alumnosActivos());
		assertEquals(sedeId, dashboard.sedePrincipal().id());
		assertTrue(dashboard.sedePrincipal().esPrincipal());
	}

	@Test
	void sinMembresiaActivaNoEncuentraInstitucion() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.empty());

		assertThrows(InstitucionNoDisponibleException.class, () -> service.dashboard(usuarioId, institucionId));
	}

	@Test
	void miembroSinRolOrganizadorRecibeAccesoDenegado() {
		Membresia soloProfesor = membresia(
				UUID.randomUUID(),
				usuario(usuarioId),
				institucion,
				EnumSet.of(RolInstitucional.PROFESOR));
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(soloProfesor));

		assertThrows(AccesoInstitucionDenegadoException.class, () -> service.dashboard(usuarioId, institucionId));
	}

	private static Usuario usuario(UUID id) {
		try {
			var ctor = Usuario.class.getDeclaredConstructor();
			ctor.setAccessible(true);
			Usuario usuario = ctor.newInstance();
			Field campo = Usuario.class.getDeclaredField("id");
			campo.setAccessible(true);
			campo.set(usuario, id);
			usuario.setNombre("Ana");
			usuario.setApellido("Pérez");
			usuario.setEmail("ana@example.com");
			return usuario;
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static Institucion institucion(UUID id, String nombre, String codigo) {
		Institucion institucion = new Institucion(nombre, codigo);
		asignarId(institucion, id);
		return institucion;
	}

	private static Membresia membresia(
			UUID id,
			Usuario usuario,
			Institucion institucion,
			EnumSet<RolInstitucional> roles) {
		Membresia membresia = new Membresia(usuario, institucion, roles);
		asignarId(membresia, id);
		return membresia;
	}

	private static Sede sede(
			UUID id,
			Institucion institucion,
			Membresia responsable,
			boolean principal,
			SedeEstado estado) {
		Sede sede = principal ? Sede.principal(institucion, responsable) : Sede.principal(institucion, responsable);
		asignarId(sede, id);
		if (!principal || estado != SedeEstado.ACTIVA) {
			try {
				Field esPrincipal = Sede.class.getDeclaredField("esPrincipal");
				esPrincipal.setAccessible(true);
				esPrincipal.set(sede, principal);
				Field estadoCampo = Sede.class.getDeclaredField("estado");
				estadoCampo.setAccessible(true);
				estadoCampo.set(sede, estado);
				if (!principal) {
					Field nombre = Sede.class.getDeclaredField("nombre");
					nombre.setAccessible(true);
					nombre.set(sede, "Sede Norte");
				}
			}
			catch (ReflectiveOperationException ex) {
				throw new IllegalStateException(ex);
			}
		}
		return sede;
	}

	private static void asignarId(Object entidad, UUID id) {
		try {
			Field campo = entidad.getClass().getDeclaredField("id");
			campo.setAccessible(true);
			campo.set(entidad, id);
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
