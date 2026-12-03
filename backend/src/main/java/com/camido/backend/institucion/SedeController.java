package com.camido.backend.institucion;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.camido.backend.auth.UsuarioPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/instituciones/{institucionId}/sedes")
public class SedeController {

	private final SedeService sedeService;

	public SedeController(SedeService sedeService) {
		this.sedeService = sedeService;
	}

	@GetMapping
	public ResponseEntity<?> listar(@PathVariable("institucionId") UUID institucionId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		List<SedeListadoItemResponse> sedes = sedeService.listar(principal.getId(), institucionId);
		return ResponseEntity.ok(sedes);
	}

	@GetMapping("/profesores-disponibles")
	public ResponseEntity<?> profesoresDisponibles(@PathVariable("institucionId") UUID institucionId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(sedeService.profesoresParaNuevaSede(principal.getId(), institucionId));
	}

	@PostMapping
	public ResponseEntity<?> crear(
			@PathVariable("institucionId") UUID institucionId,
			@Valid @RequestBody CrearSedeRequest request) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		SedeDetalleResponse creada = sedeService.crear(principal.getId(), institucionId, request);
		return ResponseEntity.status(HttpStatus.CREATED).body(creada);
	}

	@GetMapping("/{sedeId}")
	public ResponseEntity<?> obtener(
			@PathVariable("institucionId") UUID institucionId,
			@PathVariable("sedeId") UUID sedeId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(sedeService.obtener(principal.getId(), institucionId, sedeId));
	}

	@PutMapping("/{sedeId}/profesor-responsable")
	public ResponseEntity<?> cambiarProfesorResponsable(
			@PathVariable("institucionId") UUID institucionId,
			@PathVariable("sedeId") UUID sedeId,
			@Valid @RequestBody CambiarProfesorResponsableRequest request) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(sedeService.cambiarProfesorResponsable(
				principal.getId(),
				institucionId,
				sedeId,
				request.getProfesorResponsableMembresiaId()));
	}

	@GetMapping("/{sedeId}/responsables-historial")
	public ResponseEntity<?> historialResponsables(
			@PathVariable("institucionId") UUID institucionId,
			@PathVariable("sedeId") UUID sedeId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(sedeService.historialResponsables(principal.getId(), institucionId, sedeId));
	}

	@PutMapping("/{sedeId}")
	public ResponseEntity<?> actualizar(
			@PathVariable("institucionId") UUID institucionId,
			@PathVariable("sedeId") UUID sedeId,
			@Valid @RequestBody ActualizarSedeRequest request) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(sedeService.actualizar(principal.getId(), institucionId, sedeId, request));
	}

	@PostMapping(value = "/{sedeId}/fotografias", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> subirFotografia(
			@PathVariable("institucionId") UUID institucionId,
			@PathVariable("sedeId") UUID sedeId,
			@RequestPart("archivo") MultipartFile archivo) throws IOException {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(sedeService.subirFotografia(principal.getId(), institucionId, sedeId, archivo));
	}

	@DeleteMapping("/{sedeId}/fotografias/{fotoId}")
	public ResponseEntity<?> eliminarFotografia(
			@PathVariable("institucionId") UUID institucionId,
			@PathVariable("sedeId") UUID sedeId,
			@PathVariable("fotoId") UUID fotoId) throws IOException {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(sedeService.eliminarFotografia(principal.getId(), institucionId, sedeId, fotoId));
	}

	@GetMapping("/{sedeId}/fotografias/{fotoId}/archivo")
	public ResponseEntity<Resource> descargarFotografia(
			@PathVariable("institucionId") UUID institucionId,
			@PathVariable("sedeId") UUID sedeId,
			@PathVariable("fotoId") UUID fotoId) {
		UsuarioPrincipal principal = principalAutenticado();
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		Resource recurso = sedeService.contenidoFotografia(principal.getId(), institucionId, sedeId, fotoId);
		String tipoMime = sedeService.tipoMimeFotografia(principal.getId(), institucionId, sedeId, fotoId);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(tipoMime))
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline")
				.body(recurso);
	}

	@ExceptionHandler({ MethodArgumentNotValidException.class, SedeDatosInvalidosException.class })
	public ResponseEntity<InstitucionController.ErrorInstitucion> datosInvalidos() {
		return ResponseEntity.badRequest()
				.body(new InstitucionController.ErrorInstitucion(
						"Los datos de la sede no son válidos", "DATOS_INVALIDOS"));
	}

	@ExceptionHandler(ProfesorResponsableInvalidoException.class)
	public ResponseEntity<InstitucionController.ErrorInstitucion> profesorInvalido() {
		return ResponseEntity.badRequest()
				.body(new InstitucionController.ErrorInstitucion(
						"El profesor responsable no es válido para esta institución",
						"PROFESOR_INVALIDO"));
	}

	@ExceptionHandler(AccesoInstitucionDenegadoException.class)
	public ResponseEntity<InstitucionController.ErrorInstitucion> accesoDenegado() {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(new InstitucionController.ErrorInstitucion(
						"No tenés permiso de organizador para esta institución",
						"ACCESO_DENEGADO"));
	}

	@ExceptionHandler(InstitucionNoDisponibleException.class)
	public ResponseEntity<Void> noDisponible() {
		return ResponseEntity.notFound().build();
	}

	@ExceptionHandler(AlmacenamientoFotosNoDisponibleException.class)
	public ResponseEntity<InstitucionController.ErrorInstitucion> almacenamientoNoDisponible() {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(new InstitucionController.ErrorInstitucion(
						"La subida de fotografías no está configurada en el servidor",
						"FOTOS_NO_DISPONIBLE"));
	}

	private static UsuarioPrincipal principalAutenticado() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof UsuarioPrincipal principal) {
			return principal;
		}
		return null;
	}
}