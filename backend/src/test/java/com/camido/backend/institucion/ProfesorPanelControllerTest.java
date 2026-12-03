package com.camido.backend.institucion;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

@WebMvcTest({ InstitucionController.class, ProfesorPanelController.class })
@EnableConfigurationProperties(VerificacionEmailProperties.class)
@Import({
		SecurityConfig.class,
		AuthService.class,
		UsuarioAuthenticationProvider.class,
		LoginAttemptLimiter.class,
		PasswordEncoderConfig.class
})
class ProfesorPanelControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private InstitucionService institucionService;

	@MockitoBean
	private ProfesorPanelService profesorPanelService;

	@MockitoBean
	private UsuarioRepository usuarioRepository;

	@Test
	void comoProfesorNoSeConfundeConElIdentificadorDeInstitucion() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		when(profesorPanelService.listar(usuarioId)).thenReturn(List.of(
				new InstitucionResumenResponse(institucionId, "Dojo Norte", "NORTE-1", InstitucionEstado.ACTIVA)));

		mockMvc.perform(get("/api/instituciones/como-profesor").with(user(principal(usuarioId))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].nombre").value("Dojo Norte"));
	}

	@Test
	void sinRolProfesorElPanelResponde403() throws Exception {
		UUID usuarioId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID institucionId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		when(profesorPanelService.panel(usuarioId, institucionId))
				.thenThrow(new AccesoInstitucionDenegadoException());

		mockMvc.perform(get("/api/instituciones/" + institucionId + "/panel-profesor")
						.with(user(principal(usuarioId))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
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
