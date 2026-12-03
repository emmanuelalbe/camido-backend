package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.camido.backend.categoria.Categoria;
import com.camido.backend.categoria.DeclaracionCategoria;
import com.camido.backend.categoria.DeclaracionCategoriaRepository;
import com.camido.backend.usuario.Usuario;

class ProfesorPanelServiceTest {

	private MembresiaRepository membresias;
	private SedeRepository sedes;
	private DeclaracionCategoriaRepository declaraciones;
	private ProfesorPanelService service;

	private UUID usuarioId;
	private UUID institucionId;
	private UUID otraInstitucionId;
	private Membresia profesor;
	private Institucion institucion;

	@BeforeEach
	void setUp() {
		membresias = Mockito.mock(MembresiaRepository.class);
		sedes = Mockito.mock(SedeRepository.class);
		declaraciones = Mockito.mock(DeclaracionCategoriaRepository.class);
		service = new ProfesorPanelService(membresias, sedes, declaraciones);
		usuarioId = UUID.randomUUID();
		institucionId = UUID.randomUUID();
		otraInstitucionId = UUID.randomUUID();
		institucion = institucion(institucionId, "Dojo Norte", "NORTE-1");
		Usuario persona = usuario("Ana", "Paz", "ana@example.com");
		asignar(persona, "id", usuarioId);
		profesor = membresia(UUID.randomUUID(), persona, institucion, RolInstitucional.PROFESOR);
	}

	@Test
	void profesorActivoListaSoloSusInstituciones() {
		when(membresias.findInstitucionesOrganizadas(
				usuarioId, MembresiaEstado.ACTIVA, RolInstitucional.PROFESOR, InstitucionEstado.ACTIVA))
				.thenReturn(List.of(institucion));

		List<InstitucionResumenResponse> lista = service.listar(usuarioId);

		assertEquals(1, lista.size());
		assertEquals(institucionId, lista.get(0).id());
	}

	@Test
	void profesorSinSedeEntraAlPanelConListaVacia() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(profesor));
		when(sedes.findByInstitucion_IdAndProfesorResponsable_IdOrderByEsPrincipalDescNombreAsc(
				institucionId, profesor.getId())).thenReturn(List.of());
		when(declaraciones.findByUsuario_Id(usuarioId)).thenReturn(Optional.empty());

		PanelProfesorResponse panel = service.panel(usuarioId, institucionId);

		assertEquals(0, panel.sedesACargo());
		assertTrue(panel.sedes().isEmpty());
		assertNull(panel.categoriaDeclarada());
		assertEquals("Ana", panel.nombre());
	}

	@Test
	void muestraLaCategoriaComoDeclaradaYLasSedesACargo() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(profesor));
		Sede principal = Sede.principal(institucion, profesor);
		asignarId(principal, UUID.randomUUID());
		Sede norte = Sede.secundaria(institucion, "Sede Norte", profesor);
		asignarId(norte, UUID.randomUUID());
		when(sedes.findByInstitucion_IdAndProfesorResponsable_IdOrderByEsPrincipalDescNombreAsc(
				institucionId, profesor.getId())).thenReturn(List.of(principal, norte));
		when(declaraciones.findByUsuario_Id(usuarioId)).thenReturn(Optional.of(declaracion("Verde")));

		PanelProfesorResponse panel = service.panel(usuarioId, institucionId);

		assertEquals(2, panel.sedesACargo());
		assertEquals("Sede Principal", panel.sedes().get(0).nombre());
		assertEquals("Sede Norte", panel.sedes().get(1).nombre());
		assertEquals("Verde", panel.categoriaDeclarada().nombre());
	}

	@Test
	void noDevuelveUnaSedeDeLaQueNoEsResponsable() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(profesor));
		Membresia otro = membresia(UUID.randomUUID(), usuario("Luis", "Ruiz", "luis@example.com"), institucion, RolInstitucional.PROFESOR);
		Sede ajena = Sede.secundaria(institucion, "Sede Ajena", otro);
		asignarId(ajena, UUID.randomUUID());
		when(sedes.findByIdAndInstitucion_Id(ajena.getId(), institucionId)).thenReturn(Optional.of(ajena));

		assertThrows(InstitucionNoDisponibleException.class,
				() -> service.sede(usuarioId, institucionId, ajena.getId()));
	}

	@Test
	void profesorDeOtraInstitucionNoEntra() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, otraInstitucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.empty());

		assertThrows(InstitucionNoDisponibleException.class, () -> service.panel(usuarioId, otraInstitucionId));
	}

	@Test
	void sinRolProfesorNoEntra() {
		Membresia organizador = membresia(
				UUID.randomUUID(), profesor.getUsuario(), institucion, RolInstitucional.ORGANIZADOR);
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));

		assertThrows(AccesoInstitucionDenegadoException.class, () -> service.panel(usuarioId, institucionId));
	}

	@Test
	void membresiaNoActivaNoEntra() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.empty());

		assertThrows(InstitucionNoDisponibleException.class, () -> service.panel(usuarioId, institucionId));
	}

	@Test
	void organizadorQueTambienEsProfesorConservaElPanel() {
		Membresia ambos = membresia(UUID.randomUUID(), profesor.getUsuario(), institucion, RolInstitucional.ORGANIZADOR);
		ambos.agregarRol(RolInstitucional.PROFESOR);
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(ambos));
		Sede principal = Sede.principal(institucion, ambos);
		asignarId(principal, UUID.randomUUID());
		when(sedes.findByInstitucion_IdAndProfesorResponsable_IdOrderByEsPrincipalDescNombreAsc(
				institucionId, ambos.getId())).thenReturn(List.of(principal));
		when(declaraciones.findByUsuario_Id(usuarioId)).thenReturn(Optional.empty());

		PanelProfesorResponse panel = service.panel(usuarioId, institucionId);

		assertEquals(1, panel.sedesACargo());
		assertEquals(ambos.getId(), principal.getProfesorResponsable().getId());
	}

	@Test
	void alCambiarElResponsableLaSedePasaALaOtraMembresia() {
		Membresia nuevo = membresia(UUID.randomUUID(), usuario("Lia", "Sosa", "lia@example.com"), institucion, RolInstitucional.PROFESOR);
		Sede sede = Sede.secundaria(institucion, "Sede Norte", profesor);
		asignarId(sede, UUID.randomUUID());
		sede.asignarProfesorResponsable(nuevo);

		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(profesor));
		when(sedes.findByInstitucion_IdAndProfesorResponsable_IdOrderByEsPrincipalDescNombreAsc(
				institucionId, profesor.getId())).thenReturn(List.of());
		when(sedes.findByIdAndInstitucion_Id(sede.getId(), institucionId)).thenReturn(Optional.of(sede));
		when(declaraciones.findByUsuario_Id(usuarioId)).thenReturn(Optional.empty());

		assertEquals(0, service.panel(usuarioId, institucionId).sedesACargo());
		assertThrows(InstitucionNoDisponibleException.class,
				() -> service.sede(usuarioId, institucionId, sede.getId()));
	}

	private DeclaracionCategoria declaracion(String nombre) {
		Categoria categoria = nueva(Categoria.class);
		asignar(categoria, "id", UUID.randomUUID());
		asignar(categoria, "codigo", "VERDE");
		asignar(categoria, "nombre", nombre);
		return new DeclaracionCategoria(profesor.getUsuario(), categoria);
	}

	private static Membresia membresia(UUID id, Usuario usuario, Institucion institucion, RolInstitucional rol) {
		Membresia membresia = new Membresia(usuario, institucion, EnumSet.of(rol));
		asignar(membresia, "id", id);
		return membresia;
	}

	private static Usuario usuario(String nombre, String apellido, String email) {
		Usuario usuario = nueva(Usuario.class);
		usuario.setNombre(nombre);
		usuario.setApellido(apellido);
		usuario.setEmail(email);
		asignar(usuario, "id", UUID.randomUUID());
		return usuario;
	}

	private static Institucion institucion(UUID id, String nombre, String codigo) {
		Institucion institucion = new Institucion(nombre, codigo);
		asignar(institucion, "id", id);
		return institucion;
	}

	private static void asignarId(Sede sede, UUID id) {
		asignar(sede, "id", id);
	}

	private static <T> T nueva(Class<T> tipo) {
		try {
			Constructor<T> constructor = tipo.getDeclaredConstructor();
			constructor.setAccessible(true);
			return constructor.newInstance();
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static void asignar(Object destino, String campo, Object valor) {
		try {
			Field field = destino.getClass().getDeclaredField(campo);
			field.setAccessible(true);
			field.set(destino, valor);
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
