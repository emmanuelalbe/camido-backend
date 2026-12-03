package com.camido.backend.institucion;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Collections;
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
import com.camido.backend.config.CorsConfig;
import com.camido.backend.config.PasswordEncoderConfig;
import com.camido.backend.config.SecurityConfig;
import com.camido.backend.usuario.Usuario;
import com.camido.backend.usuario.UsuarioEstado;
import com.camido.backend.usuario.UsuarioRepository;
import com.camido.backend.usuario.VerificacionEmailProperties;

@WebMvcTest(SedeController.class)
@EnableConfigurationProperties(VerificacionEmailProperties.class)
@Import({
		SecurityConfig.class,
		AuthService.class,
		UsuarioAuthenticationProvider.class,
		LoginAttemptLimiter.class,
		PasswordEncoderConfig.class,
		CorsConfig.class
})
class SedeControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SedeService sedeService;

	@MockitoBean
	private UsuarioRepository usuarioRepository;

	@Test
	void organizadorConsultaProfesoresDisponiblesSinConfundirLaRutaConUnId() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		UUID membresiaId = UUID.fromString("44444444-4444-4444-4444-444444444444");
		when(sedeService.profesoresParaNuevaSede(usuarioId, institucionId))
				.thenReturn(List.of(new ProfesorSedeOpcionResponse(membresiaId, usuarioId, "Pérez, Ana")));

		mockMvc.perform(get("/api/instituciones/" + institucionId + "/sedes/profesores-disponibles")
						.with(user(principal(usuarioId))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].membresiaId").value(membresiaId.toString()))
				.andExpect(jsonPath("$[0].nombreCompleto").value("Pérez, Ana"));
	}

	@Test
	void organizadorListaSedes() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		UUID sedeId = UUID.fromString("33333333-3333-3333-3333-333333333333");
		when(sedeService.listar(usuarioId, institucionId))
				.thenReturn(List.of(new SedeListadoItemResponse(
						sedeId,
						Sede.NOMBRE_SEDE_PRINCIPAL,
						true,
						SedeEstado.ACTIVA,
						"Pérez, Ana",
						null)));

		mockMvc.perform(get("/api/instituciones/" + institucionId + "/sedes")
						.with(user(principal(usuarioId))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].nombre").value("Sede Principal"))
				.andExpect(jsonPath("$[0].esPrincipal").value(true));
	}

	@Test
	void organizadorPuedeConsultarDetalleSede() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		UUID sedeId = UUID.fromString("33333333-3333-3333-3333-333333333333");
		when(sedeService.obtener(usuarioId, institucionId, sedeId))
				.thenReturn(new SedeDetalleResponse(
						sedeId,
						institucionId,
						"Dojo",
						Sede.NOMBRE_SEDE_PRINCIPAL,
						true,
						SedeEstado.ACTIVA,
						new SedeDetalleResponse.ProfesorResponsableResponse(
								UUID.randomUUID(),
								UUID.randomUUID(),
								"Pérez, Ana"),
						null,
						null,
						Collections.emptyList(),
						Collections.emptyList(),
						false));

		mockMvc.perform(get("/api/instituciones/" + institucionId + "/sedes/" + sedeId)
						.with(user(principal(usuarioId))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Sede Principal"))
				.andExpect(jsonPath("$.esPrincipal").value(true));
	}

	@Test
	void putDesdeAngularNoEsRechazadoPorCors() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		UUID sedeId = UUID.fromString("33333333-3333-3333-3333-333333333333");
		when(sedeService.actualizar(eq(usuarioId), eq(institucionId), eq(sedeId), org.mockito.ArgumentMatchers.any()))
				.thenReturn(new SedeDetalleResponse(
						sedeId,
						institucionId,
						"Dojo",
						"Sede Principal",
						true,
						SedeEstado.ACTIVA,
						new SedeDetalleResponse.ProfesorResponsableResponse(
								UUID.randomUUID(),
								usuarioId,
								"Pérez, Ana"),
						"Calle 1",
						"CABA",
						Collections.emptyList(),
						Collections.emptyList(),
						false));

		mockMvc.perform(put("/api/instituciones/" + institucionId + "/sedes/" + sedeId)
						.with(user(principal(usuarioId)))
						.with(csrf())
						.header("Origin", "http://localhost:4200")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":"Sede Principal","direccion":"Calle 1","localidad":"CABA","horarios":[]}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.direccion").value("Calle 1"));
	}

	@Test
	void organizadorCambiaProfesorResponsable() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		UUID sedeId = UUID.fromString("33333333-3333-3333-3333-333333333333");
		UUID profesorId = UUID.fromString("44444444-4444-4444-4444-444444444444");
		when(sedeService.cambiarProfesorResponsable(usuarioId, institucionId, sedeId, profesorId))
				.thenReturn(new SedeDetalleResponse(
						sedeId,
						institucionId,
						"Dojo",
						Sede.NOMBRE_SEDE_PRINCIPAL,
						true,
						SedeEstado.ACTIVA,
						new SedeDetalleResponse.ProfesorResponsableResponse(
								profesorId,
								UUID.randomUUID(),
								"Gómez, Luis"),
						null,
						null,
						Collections.emptyList(),
						Collections.emptyList(),
						false));

		mockMvc.perform(put("/api/instituciones/" + institucionId + "/sedes/" + sedeId + "/profesor-responsable")
						.with(user(principal(usuarioId)))
						.with(csrf())
						.header("Origin", "http://localhost:4200")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"profesorResponsableMembresiaId":"%s"}
								""".formatted(profesorId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.esPrincipal").value(true))
				.andExpect(jsonPath("$.profesorResponsable.nombreCompleto").value("Gómez, Luis"));
	}

	@Test
	void organizadorCreaSedeSecundaria() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		UUID sedeId = UUID.fromString("33333333-3333-3333-3333-333333333333");
		UUID profesorMembresiaId = UUID.fromString("44444444-4444-4444-4444-444444444444");
		when(sedeService.crear(eq(usuarioId), eq(institucionId), org.mockito.ArgumentMatchers.any()))
				.thenReturn(new SedeDetalleResponse(
						sedeId,
						institucionId,
						"Dojo",
						"Sede Norte",
						false,
						SedeEstado.ACTIVA,
						new SedeDetalleResponse.ProfesorResponsableResponse(
								profesorMembresiaId,
								UUID.randomUUID(),
								"Pérez, Ana"),
						null,
						null,
						Collections.emptyList(),
						Collections.emptyList(),
						false));

		mockMvc.perform(post("/api/instituciones/" + institucionId + "/sedes")
						.with(user(principal(usuarioId)))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombre": "Sede Norte",
								  "profesorResponsableMembresiaId": "%s"
								}
								""".formatted(profesorMembresiaId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.nombre").value("Sede Norte"))
				.andExpect(jsonPath("$.esPrincipal").value(false));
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