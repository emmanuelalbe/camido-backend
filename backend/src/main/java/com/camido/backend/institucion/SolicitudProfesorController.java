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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.camido.backend.auth.UsuarioPrincipal;
import com.camido.backend.categoria.CategoriaInvalidaException;

@RestController
@RequestMapping("/api/instituciones")
public class SolicitudProfesorController {

	private final SolicitudProfesorService solicitudProfesorService;

	public SolicitudProfesorController(SolicitudProfesorService solicitudProfesorService) {
		this.solicitudProfesorService = solicitudProfesorService;
	}

	@GetMapping("/buscar")
	public ResponseEntity<?> buscar(@RequestParam("q") String texto) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(solicitudProfesorService.buscar(texto));
	}

	@PostMapping("/{institucionId}/solicitudes-profesor")
	public ResponseEntity<?> solicitar(
			@PathVariable UUID institucionId,
			@RequestBody(required = false) SolicitarProfesorRequest request) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		UUID categoriaId = request == null ? null : request.getCategoriaId();
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(solicitudProfesorService.solicitar(principal.getId(), institucionId, categoriaId));
	}

	@GetMapping("/{institucionId}/solicitudes-profesor/mia")
	public ResponseEntity<?> mia(@PathVariable UUID institucionId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(solicitudProfesorService.mia(principal.getId(), institucionId));
	}

	@GetMapping("/{institucionId}/solicitudes-profesor")
	public ResponseEntity<?> pendientes(@PathVariable UUID institucionId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		List<SolicitudProfesorItemResponse> solicitudes =
				solicitudProfesorService.pendientes(principal.getId(), institucionId);
		return ResponseEntity.ok(solicitudes);
	}

	@PostMapping("/{institucionId}/solicitudes-profesor/{solicitudId}/aprobar")
	public ResponseEntity<?> aprobar(
			@PathVariable UUID institucionId,
			@PathVariable UUID solicitudId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(solicitudProfesorService.aprobar(principal.getId(), institucionId, solicitudId));
	}

	@PostMapping("/{institucionId}/solicitudes-profesor/{solicitudId}/rechazar")
	public ResponseEntity<?> rechazar(
			@PathVariable UUID institucionId,
			@PathVariable UUID solicitudId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(solicitudProfesorService.rechazar(principal.getId(), institucionId, solicitudId));
	}

	@ExceptionHandler(CategoriaDeclaracionRequeridaException.class)
	public ResponseEntity<ErrorSolicitud> categoriaRequerida() {
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
				.body(new ErrorSolicitud(
						"Debés declarar tu categoría antes de solicitar ser profesor",
						"CATEGORIA_REQUERIDA"));
	}

	@ExceptionHandler({ SolicitudDatosInvalidosException.class, CategoriaInvalidaException.class })
	public ResponseEntity<ErrorSolicitud> datosInvalidos() {
		return ResponseEntity.badRequest()
				.body(new ErrorSolicitud("Los datos de la solicitud no son válidos", "DATOS_INVALIDOS"));
	}

	@ExceptionHandler(SolicitudProfesorConflictoException.class)
	public ResponseEntity<ErrorSolicitud> conflicto(SolicitudProfesorConflictoException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(new ErrorSolicitud(mensajeConflicto(ex.getCodigo()), ex.getCodigo()));
	}

	@ExceptionHandler(AccesoInstitucionDenegadoException.class)
	public ResponseEntity<ErrorSolicitud> accesoDenegado() {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(new ErrorSolicitud(
						"No tenés permiso de organizador para esta institución",
						"ACCESO_DENEGADO"));
	}

	@ExceptionHandler(InstitucionNoDisponibleException.class)
	public ResponseEntity<Void> noDisponible() {
		return ResponseEntity.notFound().build();
	}

	public record ErrorSolicitud(String mensaje, String codigo) {
	}

	private static String mensajeConflicto(String codigo) {
		return switch (codigo) {
			case "SOLICITUD_DUPLICADA" -> "Ya tenés una solicitud pendiente para esta institución";
			case "YA_ES_PROFESOR" -> "Ya sos profesor de esta institución";
			case "SOLICITUD_YA_RESUELTA" -> "Esa solicitud ya fue resuelta";
			case "MEMBRESIA_NO_DISPONIBLE" -> "No podés solicitar el rol con la membresía actual";
			default -> "No se pudo completar la solicitud";
		};
	}

	private static UsuarioPrincipal principalAutenticado() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof UsuarioPrincipal principal) {
			return principal;
		}
		return null;
	}
}
