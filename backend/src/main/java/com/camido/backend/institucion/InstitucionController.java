package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.camido.backend.auth.UsuarioPrincipal;
import com.camido.backend.categoria.CategoriaInvalidaException;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/instituciones")
public class InstitucionController {

	private final InstitucionService institucionService;

	public InstitucionController(InstitucionService institucionService) {
		this.institucionService = institucionService;
	}

	@PostMapping
	public ResponseEntity<?> crear(@Valid @RequestBody CrearInstitucionRequest request) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		InstitucionDetalleResponse creada = institucionService.crear(principal.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(creada);
	}

	@GetMapping("/mias")
	public ResponseEntity<?> listarOrganizadas() {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		List<InstitucionResumenResponse> instituciones =
				institucionService.listarOrganizadas(principal.getId());
		return ResponseEntity.ok(instituciones);
	}

	@GetMapping("/{id}")
	public ResponseEntity<?> obtener(@PathVariable("id") UUID id) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(institucionService.obtener(principal.getId(), id));
	}

	@GetMapping("/{id}/dashboard")
	public ResponseEntity<?> dashboard(@PathVariable("id") UUID id) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(institucionService.dashboard(principal.getId(), id));
	}

	@ExceptionHandler(CategoriaDeclaracionRequeridaException.class)
	public ResponseEntity<ErrorInstitucion> categoriaRequerida() {
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
				.body(new ErrorInstitucion(
						"Debés declarar tu categoría antes de crear una institución",
						"CATEGORIA_REQUERIDA"));
	}

	@ExceptionHandler({ MethodArgumentNotValidException.class, CategoriaInvalidaException.class })
	public ResponseEntity<ErrorInstitucion> datosInvalidos() {
		return ResponseEntity.badRequest()
				.body(new ErrorInstitucion("Los datos de la institución no son válidos", "DATOS_INVALIDOS"));
	}

	@ExceptionHandler(AccesoInstitucionDenegadoException.class)
	public ResponseEntity<ErrorInstitucion> accesoDenegado() {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(new ErrorInstitucion(
						"No tenés permiso de organizador para esta institución",
						"ACCESO_DENEGADO"));
	}

	@ExceptionHandler(InstitucionNoDisponibleException.class)
	public ResponseEntity<Void> noDisponible() {
		return ResponseEntity.notFound().build();
	}

	public record ErrorInstitucion(String mensaje, String codigo) {
	}

	private static UsuarioPrincipal principalAutenticado() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof UsuarioPrincipal principal) {
			return principal;
		}
		return null;
	}
}
