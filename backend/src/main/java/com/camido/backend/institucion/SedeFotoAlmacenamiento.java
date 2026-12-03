package com.camido.backend.institucion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Component
public class SedeFotoAlmacenamiento {

	public static final long TAMANO_MAXIMO_BYTES = 5L * 1024L * 1024L;
	public static final Set<String> TIPOS_PERMITIDOS = Set.of("image/jpeg", "image/png", "image/webp");

	private final Path directorioRaiz;

	public SedeFotoAlmacenamiento(@Value("${camido.sede-fotos.directorio:}") String directorio) {
		if (directorio == null || directorio.isBlank()) {
			this.directorioRaiz = null;
			return;
		}
		this.directorioRaiz = Path.of(directorio.trim()).toAbsolutePath().normalize();
	}

	public boolean subidaHabilitada() {
		return directorioRaiz != null;
	}

	public String guardar(UUID institucionId, UUID sedeId, UUID fotoId, MultipartFile archivo) throws IOException {
		if (!subidaHabilitada()) {
			throw new AlmacenamientoFotosNoDisponibleException();
		}
		validarArchivo(archivo);
		Files.createDirectories(directorioRaiz);
		String nombreSeguro = StringUtils.cleanPath(
				archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "foto");
		if (nombreSeguro.contains("..")) {
			throw new SedeDatosInvalidosException();
		}
		String rutaRelativa = institucionId + "/" + sedeId + "/" + fotoId + "_" + nombreSeguro;
		Path destino = directorioRaiz.resolve(rutaRelativa).normalize();
		if (!destino.startsWith(directorioRaiz)) {
			throw new SedeDatosInvalidosException();
		}
		Files.createDirectories(destino.getParent());
		try (InputStream entrada = archivo.getInputStream()) {
			Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
		}
		return rutaRelativa;
	}

	public Resource leer(String rutaRelativa) {
		if (!subidaHabilitada()) {
			throw new AlmacenamientoFotosNoDisponibleException();
		}
		Path archivo = directorioRaiz.resolve(rutaRelativa).normalize();
		if (!archivo.startsWith(directorioRaiz) || !Files.isRegularFile(archivo)) {
			throw new InstitucionNoDisponibleException();
		}
		return new FileSystemResource(archivo);
	}

	public void eliminar(String rutaRelativa) throws IOException {
		if (!subidaHabilitada()) {
			return;
		}
		Path archivo = directorioRaiz.resolve(rutaRelativa).normalize();
		if (archivo.startsWith(directorioRaiz) && Files.isRegularFile(archivo)) {
			Files.delete(archivo);
		}
	}

	private static void validarArchivo(MultipartFile archivo) {
		if (archivo == null || archivo.isEmpty()) {
			throw new SedeDatosInvalidosException();
		}
		String tipo = archivo.getContentType();
		if (tipo == null || !TIPOS_PERMITIDOS.contains(tipo)) {
			throw new SedeDatosInvalidosException();
		}
		if (archivo.getSize() <= 0 || archivo.getSize() > TAMANO_MAXIMO_BYTES) {
			throw new SedeDatosInvalidosException();
		}
	}
}