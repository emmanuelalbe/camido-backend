package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.camido.backend.auth.UsuarioPrincipal;

@RestController
@RequestMapping("/api/instituciones")
public class ProfesorPanelController {

	private final ProfesorPanelService profesorPanelService;

	public ProfesorPanelController(ProfesorPanelService profesorPanelService) {
		this.profesorPanelService = profesorPanelService;
	}

	@GetMapping("/como-profesor")
	public ResponseEntity<?> listar() {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		List<InstitucionResumenResponse> instituciones = profesorPanelService.listar(principal.getId());
		return ResponseEntity.ok(instituciones);
	}

	@GetMapping("/{institucionId}/panel-profesor")
	public ResponseEntity<?> panel(@PathVariable("institucionId") UUID institucionId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(profesorPanelService.panel(principal.getId(), institucionId));
	}

	@GetMapping("/{institucionId}/panel-profesor/sedes/{sedeId}")
	public ResponseEntity<?> sede(
			@PathVariable("institucionId") UUID institucionId,
			@PathVariable("sedeId") UUID sedeId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(profesorPanelService.sede(principal.getId(), institucionId, sedeId));
	}

	@ExceptionHandler(AccesoInstitucionDenegadoException.class)
	public ResponseEntity<ErrorProfesor> accesoDenegado() {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(new ErrorProfesor(
						"No tenés permiso de profesor para esta institución",
						"ACCESO_DENEGADO"));
	}

	@ExceptionHandler(InstitucionNoDisponibleException.class)
	public ResponseEntity<Void> noDisponible() {
		return ResponseEntity.notFound().build();
	}

	public record ErrorProfesor(String mensaje, String codigo) {
	}

	private static UsuarioPrincipal principalAutenticado() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof UsuarioPrincipal principal) {
			return principal;
		}
		return null;
	}
}
