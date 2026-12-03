package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import com.camido.backend.categoria.Categoria;
import com.camido.backend.categoria.CategoriaInvalidaException;
import com.camido.backend.categoria.CategoriaRepository;
import com.camido.backend.categoria.DeclaracionCategoria;
import com.camido.backend.categoria.DeclaracionCategoriaRepository;
import com.camido.backend.usuario.Usuario;
import com.camido.backend.usuario.UsuarioRepository;

class InstitucionServiceTest {

	private UsuarioRepository usuarios;
	private InstitucionRepository instituciones;
	private MembresiaRepository membresias;
	private SedeRepository sedes;
	private DeclaracionCategoriaRepository declaraciones;
	private CategoriaRepository categorias;
	private InstitucionService service;

	private final List<Institucion> institucionesGuardadas = new ArrayList<>();
	private final List<Membresia> membresiasGuardadas = new ArrayList<>();
	private final List<Sede> sedesGuardadas = new ArrayList<>();
	private final AtomicInteger fallarEnSede = new AtomicInteger(-1);

	@BeforeEach
	void setUp() {
		institucionesGuardadas.clear();
		membresiasGuardadas.clear();
		sedesGuardadas.clear();
		fallarEnSede.set(-1);

		usuarios = Mockito.mock(UsuarioRepository.class);
		instituciones = Mockito.mock(InstitucionRepository.class);
		membresias = Mockito.mock(MembresiaRepository.class);
		sedes = Mockito.mock(SedeRepository.class);
		declaraciones = Mockito.mock(DeclaracionCategoriaRepository.class);
		categorias = Mockito.mock(CategoriaRepository.class);

		when(instituciones.existsByCodigoIgnoreCase(anyString())).thenReturn(false);
		when(instituciones.saveAndFlush(any(Institucion.class))).thenAnswer(inv -> {
			Institucion institucion = inv.getArgument(0);
			asignarId(institucion, UUID.randomUUID());
			institucionesGuardadas.add(institucion);
			return institucion;
		});
		when(membresias.saveAndFlush(any(Membresia.class))).thenAnswer(inv -> {
			Membresia membresia = inv.getArgument(0);
			asignarId(membresia, UUID.randomUUID());
			membresiasGuardadas.add(membresia);
			return membresia;
		});
		when(sedes.saveAndFlush(any(Sede.class))).thenAnswer(inv -> {
			if (fallarEnSede.get() == sedesGuardadas.size()) {
				throw new RuntimeException("fallo sede");
			}
			Sede sede = inv.getArgument(0);
			asignarId(sede, UUID.randomUUID());
			sedesGuardadas.add(sede);
			return sede;
		});

		service = new InstitucionService(
				usuarios, instituciones, membresias, sedes, declaraciones, categorias);
	}

	@Test
	void creaInstitucionConRolesYSedePrincipal() {
		UUID usuarioId = UUID.randomUUID();
		Usuario usuario = usuario(usuarioId);
		when(usuarios.findById(usuarioId)).thenReturn(Optional.of(usuario));
		when(declaraciones.existsByUsuario_Id(usuarioId)).thenReturn(true);

		CrearInstitucionRequest request = new CrearInstitucionRequest();
		request.setNombre(" Academia Norte ");

		InstitucionDetalleResponse respuesta = service.crear(usuarioId, request);

		assertEquals("Academia Norte", respuesta.nombre());
		assertTrue(respuesta.codigo().startsWith("ACADEMIA-NORTE-"));
		assertEquals(InstitucionEstado.ACTIVA, respuesta.estado());
		assertEquals(
				Set.of(RolInstitucional.ORGANIZADOR, RolInstitucional.PROFESOR),
				Set.copyOf(respuesta.roles()));
		assertEquals(Sede.NOMBRE_SEDE_PRINCIPAL, respuesta.sedePrincipal().nombre());
		assertTrue(respuesta.sedePrincipal().esPrincipal());
		assertEquals(usuarioId, respuesta.sedePrincipal().profesorResponsableUsuarioId());
		assertEquals(1, institucionesGuardadas.size());
		assertEquals(1, membresiasGuardadas.size());
		assertEquals(1, sedesGuardadas.size());
		verify(declaraciones, never()).save(any());
	}

	@Test
	void exigeCategoriaSiElFundadorNoLaDeclaro() {
		UUID usuarioId = UUID.randomUUID();
		when(usuarios.findById(usuarioId)).thenReturn(Optional.of(usuario(usuarioId)));
		when(declaraciones.existsByUsuario_Id(usuarioId)).thenReturn(false);

		CrearInstitucionRequest request = new CrearInstitucionRequest();
		request.setNombre("Dojo Sur");

		assertThrows(CategoriaDeclaracionRequeridaException.class, () -> service.crear(usuarioId, request));
		assertTrue(institucionesGuardadas.isEmpty());
	}

	@Test
	void declaraCategoriaSinSobrescribirSiFalta() {
		UUID usuarioId = UUID.randomUUID();
		UUID categoriaId = UUID.randomUUID();
		Usuario usuario = usuario(usuarioId);
		Categoria categoria = categoria(categoriaId);
		when(usuarios.findById(usuarioId)).thenReturn(Optional.of(usuario));
		when(declaraciones.existsByUsuario_Id(usuarioId)).thenReturn(false);
		when(categorias.findByIdAndActivoTrue(categoriaId)).thenReturn(Optional.of(categoria));

		CrearInstitucionRequest request = new CrearInstitucionRequest();
		request.setNombre("Dojo Este");
		request.setCategoriaId(categoriaId);

		service.crear(usuarioId, request);

		ArgumentCaptor<DeclaracionCategoria> captor = ArgumentCaptor.forClass(DeclaracionCategoria.class);
		verify(declaraciones).save(captor.capture());
		assertEquals(usuario, captor.getValue().getUsuario());
		assertEquals(categoria, captor.getValue().getCategoria());
	}

	@Test
	void rechazaCategoriaInvalidaCuandoFaltaDeclaracion() {
		UUID usuarioId = UUID.randomUUID();
		UUID categoriaId = UUID.randomUUID();
		when(usuarios.findById(usuarioId)).thenReturn(Optional.of(usuario(usuarioId)));
		when(declaraciones.existsByUsuario_Id(usuarioId)).thenReturn(false);
		when(categorias.findByIdAndActivoTrue(categoriaId)).thenReturn(Optional.empty());

		CrearInstitucionRequest request = new CrearInstitucionRequest();
		request.setNombre("Dojo Oeste");
		request.setCategoriaId(categoriaId);

		assertThrows(CategoriaInvalidaException.class, () -> service.crear(usuarioId, request));
		assertTrue(institucionesGuardadas.isEmpty());
	}

	@Test
	void unMismoUsuarioPuedeCrearVariasInstituciones() {
		UUID usuarioId = UUID.randomUUID();
		when(usuarios.findById(usuarioId)).thenReturn(Optional.of(usuario(usuarioId)));
		when(declaraciones.existsByUsuario_Id(usuarioId)).thenReturn(true);

		CrearInstitucionRequest primera = new CrearInstitucionRequest();
		primera.setNombre("Institucion A");
		CrearInstitucionRequest segunda = new CrearInstitucionRequest();
		segunda.setNombre("Institucion B");

		InstitucionDetalleResponse a = service.crear(usuarioId, primera);
		InstitucionDetalleResponse b = service.crear(usuarioId, segunda);

		assertEquals(2, institucionesGuardadas.size());
		assertEquals(2, membresiasGuardadas.size());
		assertTrue(!a.id().equals(b.id()));
		assertTrue(!a.codigo().equalsIgnoreCase(b.codigo()));
		assertEquals(institucionesGuardadas.get(0), membresiasGuardadas.get(0).getInstitucion());
		assertEquals(institucionesGuardadas.get(1), membresiasGuardadas.get(1).getInstitucion());
	}

	private static Usuario usuario(UUID id) {
		try {
			var ctor = Usuario.class.getDeclaredConstructor();
			ctor.setAccessible(true);
			Usuario usuario = ctor.newInstance();
			Field campo = Usuario.class.getDeclaredField("id");
			campo.setAccessible(true);
			campo.set(usuario, id);
			usuario.setNombre("Ana");
			usuario.setApellido("Pérez");
			usuario.setEmail("ana@example.com");
			return usuario;
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static Categoria categoria(UUID id) {
		try {
			var ctor = Categoria.class.getDeclaredConstructor();
			ctor.setAccessible(true);
			Categoria categoria = ctor.newInstance();
			Field campo = Categoria.class.getDeclaredField("id");
			campo.setAccessible(true);
			campo.set(categoria, id);
			return categoria;
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static void asignarId(Object entidad, UUID id) {
		try {
			Field campo = entidad.getClass().getDeclaredField("id");
			campo.setAccessible(true);
			campo.set(entidad, id);
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
