package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.camido.backend.categoria.CategoriaRepository;
import com.camido.backend.categoria.DeclaracionCategoriaRepository;
import com.camido.backend.usuario.UsuarioRepository;

class InstitucionListadoServiceTest {

	private MembresiaRepository membresias;
	private InstitucionService service;
	private UUID usuarioId;

	@BeforeEach
	void setUp() {
		membresias = Mockito.mock(MembresiaRepository.class);
		service = new InstitucionService(
				Mockito.mock(UsuarioRepository.class),
				Mockito.mock(InstitucionRepository.class),
				membresias,
				Mockito.mock(SedeRepository.class),
				Mockito.mock(DeclaracionCategoriaRepository.class),
				Mockito.mock(CategoriaRepository.class));
		usuarioId = UUID.randomUUID();
	}

	@Test
	void listaVaciaSiNoOrganizaInstituciones() {
		when(membresias.findInstitucionesOrganizadas(
				usuarioId,
				MembresiaEstado.ACTIVA,
				RolInstitucional.ORGANIZADOR,
				InstitucionEstado.ACTIVA))
				.thenReturn(List.of());

		assertTrue(service.listarOrganizadas(usuarioId).isEmpty());
	}

	@Test
	void listaSoloInstitucionesActivasOrganizadas() {
		Institucion una = institucion(UUID.randomUUID(), "Dojo Norte", "NORTE-1");
		Institucion otra = institucion(UUID.randomUUID(), "Dojo Sur", "SUR-1");
		when(membresias.findInstitucionesOrganizadas(
				usuarioId,
				MembresiaEstado.ACTIVA,
				RolInstitucional.ORGANIZADOR,
				InstitucionEstado.ACTIVA))
				.thenReturn(List.of(una, otra));

		List<InstitucionResumenResponse> lista = service.listarOrganizadas(usuarioId);

		assertEquals(2, lista.size());
		assertEquals("Dojo Norte", lista.get(0).nombre());
		assertEquals("Dojo Sur", lista.get(1).nombre());
		assertEquals(InstitucionEstado.ACTIVA, lista.get(0).estado());
	}

	private static Institucion institucion(UUID id, String nombre, String codigo) {
		Institucion institucion = new Institucion(nombre, codigo);
		try {
			Field campo = Institucion.class.getDeclaredField("id");
			campo.setAccessible(true);
			campo.set(institucion, id);
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
		return institucion;
	}
}
