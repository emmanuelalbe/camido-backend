package com.camido.backend.institucion;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.camido.backend.config.CorsConfig;
import com.camido.backend.config.PasswordEncoderConfig;
import com.camido.backend.config.SecurityConfig;
import com.camido.backend.usuario.UsuarioRepository;
import com.camido.backend.usuario.VerificacionEmailProperties;

@WebMvcTest(SolicitudProfesorController.class)
@EnableConfigurationProperties(VerificacionEmailProperties.class)
@Import({
		SecurityConfig.class,
		AuthService.class,
		UsuarioAuthenticationProvider.class,
		LoginAttemptLimiter.class,
		PasswordEncoderConfig.class,
		CorsConfig.class
})
class SolicitudProfesorControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SolicitudProfesorService solicitudProfesorService;

	@MockitoBean
	private UsuarioRepository usuarioRepository;

	@Test
	void usuarioNoAutenticadoNoPuedeSolicitar() throws Exception {
		mockMvc.perform(post("/api/instituciones/22222222-2222-2222-2222-222222222222/solicitudes-profesor")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isUnauthorized());
	}
}
