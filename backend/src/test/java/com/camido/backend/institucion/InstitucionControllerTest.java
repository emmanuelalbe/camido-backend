package com.camido.backend.institucion;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.camido.backend.auth.AuthService;
import com.camido.backend.auth.LoginAttemptLimiter;
import com.camido.backend.auth.UsuarioAuthenticationProvider;
import com.camido.backend.auth.UsuarioPrincipal;
import com.camido.backend.config.PasswordEncoderConfig;
import com.camido.backend.config.SecurityConfig;
import com.camido.backend.usuario.Usuario;
import com.camido.backend.usuario.UsuarioEstado;
import com.camido.backend.usuario.UsuarioRepository;
import com.camido.backend.usuario.VerificacionEmailProperties;

@WebMvcTest(InstitucionController.class)
@EnableConfigurationProperties(VerificacionEmailProperties.class)
@Import({
		SecurityConfig.class,
		AuthService.class,
		UsuarioAuthenticationProvider.class,
		LoginAttemptLimiter.class,
		PasswordEncoderConfig.class
})
class InstitucionControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private InstitucionService institucionService;

	@MockitoBean
	private UsuarioRepository usuarioRepository;

	@Test
	void sinSesionNoPuedeCrearInstitucion() throws Exception {
		mockMvc.perform(post("/api/instituciones")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"Dojo Central\"}"))
				.andExpect(status().isUnauthorized());
		verify(institucionService, never()).crear(any(), any());
	}

	@Test
	void sinCsrfResponde403() throws Exception {
		mockMvc.perform(post("/api/instituciones")
						.with(user(principal()))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"Dojo Central\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void autenticadoCreaInstitucion() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		UUID sedeId = UUID.fromString("33333333-3333-3333-3333-333333333333");
		UUID membresiaId = UUID.fromString("44444444-4444-4444-4444-444444444444");

		when(institucionService.crear(eq(usuarioId), any(CrearInstitucionRequest.class)))
				.thenReturn(new InstitucionDetalleResponse(
						institucionId,
						"Dojo Central",
						"DOJO-CENTRAL-AB12",
						InstitucionEstado.ACTIVA,
						List.of(RolInstitucional.ORGANIZADOR, RolInstitucional.PROFESOR),
						new InstitucionDetalleResponse.SedePrincipalResponse(
								sedeId,
								Sede.NOMBRE_SEDE_PRINCIPAL,
								true,
								usuarioId,
								membresiaId)));

		mockMvc.perform(post("/api/instituciones")
						.with(user(principal(usuarioId)))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"Dojo Central\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(institucionId.toString()))
				.andExpect(jsonPath("$.codigo").value("DOJO-CENTRAL-AB12"))
				.andExpect(jsonPath("$.roles[0]").value("ORGANIZADOR"))
				.andExpect(jsonPath("$.roles[1]").value("PROFESOR"))
				.andExpect(jsonPath("$.sedePrincipal.nombre").value("Sede Principal"))
				.andExpect(jsonPath("$.sedePrincipal.esPrincipal").value(true))
				.andExpect(jsonPath("$.sedePrincipal.profesorResponsableUsuarioId").value(usuarioId.toString()));
	}

	@Test
	void categoriaRequeridaDevuelve422() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		when(institucionService.crear(eq(usuarioId), any(CrearInstitucionRequest.class)))
				.thenThrow(new CategoriaDeclaracionRequeridaException());

		mockMvc.perform(post("/api/instituciones")
						.with(user(principal(usuarioId)))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"Dojo Central\"}"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.codigo").value("CATEGORIA_REQUERIDA"));
	}

	@Test
	void nombreVacioDevuelve400() throws Exception {
		mockMvc.perform(post("/api/instituciones")
						.with(user(principal()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"   \"}"))
				.andExpect(status().isBadRequest());
		verify(institucionService, never()).crear(any(), any());
	}

	@Test
	void autenticadoPuedeConsultarInstitucion() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		when(institucionService.obtener(usuarioId, institucionId))
				.thenReturn(new InstitucionDetalleResponse(
						institucionId,
						"Dojo Central",
						"DOJO-CENTRAL-AB12",
						InstitucionEstado.ACTIVA,
						List.of(RolInstitucional.ORGANIZADOR, RolInstitucional.PROFESOR),
						new InstitucionDetalleResponse.SedePrincipalResponse(
								UUID.randomUUID(),
								Sede.NOMBRE_SEDE_PRINCIPAL,
								true,
								usuarioId,
								UUID.randomUUID())));

		mockMvc.perform(get("/api/instituciones/" + institucionId).with(user(principal(usuarioId))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Dojo Central"));
	}

	@Test
	void sinSesionNoPuedeConsultarDashboard() throws Exception {
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		mockMvc.perform(get("/api/instituciones/" + institucionId + "/dashboard"))
				.andExpect(status().isUnauthorized());
		verify(institucionService, never()).dashboard(any(), any());
	}

	@Test
	void sinSesionNoPuedeListarInstitucionesOrganizadas() throws Exception {
		mockMvc.perform(get("/api/instituciones/mias"))
				.andExpect(status().isUnauthorized());
		verify(institucionService, never()).listarOrganizadas(any());
	}

	@Test
	void autenticadoListaInstitucionesOrganizadas() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		when(institucionService.listarOrganizadas(usuarioId))
				.thenReturn(List.of(new InstitucionResumenResponse(
						institucionId,
						"Dojo Central",
						"DOJO-CENTRAL-AB12",
						InstitucionEstado.ACTIVA)));

		mockMvc.perform(get("/api/instituciones/mias").with(user(principal(usuarioId))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(institucionId.toString()))
				.andExpect(jsonPath("$[0].nombre").value("Dojo Central"))
				.andExpect(jsonPath("$[0].codigo").value("DOJO-CENTRAL-AB12"));
	}

	@Test
	void organizadorObtieneDashboard() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		UUID sedeId = UUID.fromString("33333333-3333-3333-3333-333333333333");
		when(institucionService.dashboard(usuarioId, institucionId))
				.thenReturn(new InstitucionDashboardResponse(
						institucionId,
						"Dojo Central",
						"DOJO-CENTRAL-AB12",
						1L,
						1L,
						0L,
						new InstitucionDashboardResponse.SedeResumenResponse(
								sedeId,
								Sede.NOMBRE_SEDE_PRINCIPAL,
								true)));

		mockMvc.perform(get("/api/instituciones/" + institucionId + "/dashboard")
						.with(user(principal(usuarioId))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.sedesActivas").value(1))
				.andExpect(jsonPath("$.profesoresActivos").value(1))
				.andExpect(jsonPath("$.alumnosActivos").value(0))
				.andExpect(jsonPath("$.sedePrincipal.id").value(sedeId.toString()));
	}

	@Test
	void sinRolOrganizadorDashboardResponde403() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		when(institucionService.dashboard(usuarioId, institucionId))
				.thenThrow(new AccesoInstitucionDenegadoException());

		mockMvc.perform(get("/api/instituciones/" + institucionId + "/dashboard")
						.with(user(principal(usuarioId))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
	}

	private static UsuarioPrincipal principal() {
		return principal(UUID.fromString("11111111-1111-1111-1111-111111111111"));
	}

	private static UsuarioPrincipal principal(UUID id) {
		try {
			Constructor<Usuario> ctor = Usuario.class.getDeclaredConstructor();
			ctor.setAccessible(true);
			Usuario usuario = ctor.newInstance();
			Field campo = Usuario.class.getDeclaredField("id");
			campo.setAccessible(true);
			campo.set(usuario, id);
			usuario.setNombre("Ana");
			usuario.setApellido("Pérez");
			usuario.setEmail("ana@example.com");
			usuario.setEmailVerificado(true);
			usuario.setEstado(UsuarioEstado.ACTIVO);
			return new UsuarioPrincipal(usuario);
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
