package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.ArgumentCaptor;

import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.camido.backend.categoria.Categoria;
import com.camido.backend.categoria.CategoriaRepository;
import com.camido.backend.categoria.DeclaracionCategoria;
import com.camido.backend.categoria.DeclaracionCategoriaRepository;
import com.camido.backend.usuario.Usuario;
import com.camido.backend.usuario.UsuarioRepository;

class SolicitudProfesorServiceTest {

	private UsuarioRepository usuarios;
	private InstitucionRepository instituciones;
	private MembresiaRepository membresias;
	private MembresiaRolSolicitudRepository solicitudes;
	private DeclaracionCategoriaRepository declaraciones;
	private SolicitudProfesorService service;

	private UUID organizadorId;
	private UUID solicitanteId;
	private UUID institucionId;
	private Institucion institucion;
	private Usuario solicitante;
	private Membresia organizador;

	@BeforeEach
	void setUp() {
		usuarios = Mockito.mock(UsuarioRepository.class);
		instituciones = Mockito.mock(InstitucionRepository.class);
		membresias = Mockito.mock(MembresiaRepository.class);
		solicitudes = Mockito.mock(MembresiaRolSolicitudRepository.class);
		declaraciones = Mockito.mock(DeclaracionCategoriaRepository.class);
		service = new SolicitudProfesorService(
				usuarios,
				instituciones,
				membresias,
				solicitudes,
				declaraciones,
				Mockito.mock(CategoriaRepository.class));

		organizadorId = UUID.randomUUID();
		solicitanteId = UUID.randomUUID();
		institucionId = UUID.randomUUID();
		institucion = institucion(institucionId, "Dojo Central");
		solicitante = usuario(solicitanteId, "Luis", "Gómez");
		organizador = membresia(
				UUID.randomUUID(),
				usuario(organizadorId, "Ana", "Pérez"),
				institucion,
				EnumSet.of(RolInstitucional.ORGANIZADOR, RolInstitucional.PROFESOR));
		when(declaraciones.existsByUsuario_Id(solicitanteId)).thenReturn(true);
		when(declaraciones.findByUsuario_Id(solicitanteId)).thenReturn(Optional.of(declaracion("Verde")));
		when(instituciones.findById(institucionId)).thenReturn(Optional.of(institucion));
		when(usuarios.findById(solicitanteId)).thenReturn(Optional.of(solicitante));
		when(solicitudes.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	void solicitudPendienteNoOtorgaRolProfesor() {
		when(membresias.findByUsuario_IdAndInstitucion_Id(solicitanteId, institucionId)).thenReturn(Optional.empty());
		when(membresias.save(any())).thenAnswer(invocation -> {
			Membresia creada = invocation.getArgument(0);
			asignarId(creada, UUID.randomUUID());
			return creada;
		});

		service.solicitar(solicitanteId, institucionId, null);

		ArgumentCaptor<Membresia> captor = ArgumentCaptor.forClass(Membresia.class);
		verify(membresias).save(captor.capture());
		assertEquals(MembresiaEstado.PENDIENTE, captor.getValue().getEstado());
		assertFalse(captor.getValue().tieneRol(RolInstitucional.PROFESOR));
		verify(solicitudes).saveAndFlush(any());
	}

	@Test
	void noPermiteSolicitudPendienteDuplicada() {
		Membresia pendiente = Membresia.pendiente(solicitante, institucion);
		asignarId(pendiente, UUID.randomUUID());
		when(membresias.findByUsuario_IdAndInstitucion_Id(solicitanteId, institucionId)).thenReturn(Optional.of(pendiente));
		when(solicitudes.existsByMembresia_IdAndRolAndEstado(
				pendiente.getId(), RolInstitucional.PROFESOR, SolicitudRolEstado.PENDIENTE))
				.thenReturn(true);

		assertThrows(
				SolicitudProfesorConflictoException.class,
				() -> service.solicitar(solicitanteId, institucionId, null));
		verify(solicitudes, never()).saveAndFlush(any());
	}

	@Test
	void aprobacionAgregaProfesorYConservaAlumno() {
		Membresia alumno = membresia(
				UUID.randomUUID(), solicitante, institucion, EnumSet.of(RolInstitucional.ALUMNO));
		MembresiaRolSolicitud solicitud = solicitudPendiente(alumno);
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				organizadorId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(solicitudes.findByIdAndInstitucionForUpdate(solicitud.getId(), institucionId))
				.thenReturn(Optional.of(solicitud));

		SolicitudProfesorItemResponse respuesta = service.aprobar(organizadorId, institucionId, solicitud.getId());

		assertEquals("APROBADA", respuesta.estado());
		assertEquals(MembresiaEstado.ACTIVA, alumno.getEstado());
		assertTrue(alumno.tieneRol(RolInstitucional.PROFESOR));
		assertTrue(alumno.tieneRol(RolInstitucional.ALUMNO));
		assertEquals(SolicitudRolEstado.APROBADA, solicitud.getEstado());
	}

	@Test
	void rechazoNoQuitaRolesExistentes() {
		Membresia alumno = membresia(
				UUID.randomUUID(), solicitante, institucion, EnumSet.of(RolInstitucional.ALUMNO));
		MembresiaRolSolicitud solicitud = solicitudPendiente(alumno);
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				organizadorId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(solicitudes.findByIdAndInstitucionForUpdate(solicitud.getId(), institucionId))
				.thenReturn(Optional.of(solicitud));

		service.rechazar(organizadorId, institucionId, solicitud.getId());

		assertEquals(SolicitudRolEstado.RECHAZADA, solicitud.getEstado());
		assertEquals(MembresiaEstado.ACTIVA, alumno.getEstado());
		assertTrue(alumno.tieneRol(RolInstitucional.ALUMNO));
		assertFalse(alumno.tieneRol(RolInstitucional.PROFESOR));
	}

	@Test
	void usuarioSinRolOrganizadorNoAprueba() {
		Membresia alumno = membresia(
				UUID.randomUUID(), solicitante, institucion, EnumSet.of(RolInstitucional.ALUMNO));
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				solicitanteId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(alumno));

		assertThrows(
				AccesoInstitucionDenegadoException.class,
				() -> service.aprobar(solicitanteId, institucionId, UUID.randomUUID()));
	}

	@Test
	void usuarioDeOtraInstitucionNoAprueba() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				solicitanteId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.empty());

		assertThrows(
				InstitucionNoDisponibleException.class,
				() -> service.aprobar(solicitanteId, institucionId, UUID.randomUUID()));
	}

	@Test
	void quienYaEsProfesorNoCreaOtraSolicitud() {
		Membresia profesor = membresia(
				UUID.randomUUID(), solicitante, institucion, EnumSet.of(RolInstitucional.PROFESOR));
		when(membresias.findByUsuario_IdAndInstitucion_Id(solicitanteId, institucionId))
				.thenReturn(Optional.of(profesor));

		SolicitudProfesorConflictoException error = assertThrows(
				SolicitudProfesorConflictoException.class,
				() -> service.solicitar(solicitanteId, institucionId, null));
		assertEquals("YA_ES_PROFESOR", error.getCodigo());
		verify(solicitudes, never()).saveAndFlush(any());
	}

	@Test
	void resolverDosVecesNoVuelveAAprobar() {
		Membresia alumno = membresia(
				UUID.randomUUID(), solicitante, institucion, EnumSet.of(RolInstitucional.ALUMNO));
		MembresiaRolSolicitud solicitud = solicitudPendiente(alumno);
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				organizadorId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(solicitudes.findByIdAndInstitucionForUpdate(solicitud.getId(), institucionId))
				.thenReturn(Optional.of(solicitud));

		service.aprobar(organizadorId, institucionId, solicitud.getId());
		assertThrows(
				SolicitudProfesorConflictoException.class,
				() -> service.aprobar(organizadorId, institucionId, solicitud.getId()));
	}

	@Test
	void profesorAprobadoQuedaActivoParaElSelectorDeSedes() {
		Membresia nueva = Membresia.pendiente(solicitante, institucion);
		asignarId(nueva, UUID.randomUUID());
		MembresiaRolSolicitud solicitud = solicitudPendiente(nueva);
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				organizadorId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(solicitudes.findByIdAndInstitucionForUpdate(solicitud.getId(), institucionId))
				.thenReturn(Optional.of(solicitud));

		service.aprobar(organizadorId, institucionId, solicitud.getId());

		assertEquals(MembresiaEstado.ACTIVA, nueva.getEstado());
		assertTrue(nueva.tieneRol(RolInstitucional.PROFESOR));
		assertEquals(institucionId, nueva.getInstitucion().getId());
	}

	private MembresiaRolSolicitud solicitudPendiente(Membresia membresia) {
		MembresiaRolSolicitud solicitud = MembresiaRolSolicitud.pendiente(membresia, RolInstitucional.PROFESOR);
		asignarId(solicitud, UUID.randomUUID());
		return solicitud;
	}

	private DeclaracionCategoria declaracion(String nombre) {
		try {
			var categoriaCtor = Categoria.class.getDeclaredConstructor();
			categoriaCtor.setAccessible(true);
			Categoria categoria = categoriaCtor.newInstance();
			Field campo = Categoria.class.getDeclaredField("nombre");
			campo.setAccessible(true);
			campo.set(categoria, nombre);
			return new DeclaracionCategoria(solicitante, categoria);
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static Usuario usuario(UUID id, String nombre, String apellido) {
		try {
			var ctor = Usuario.class.getDeclaredConstructor();
			ctor.setAccessible(true);
			Usuario usuario = ctor.newInstance();
			asignarId(usuario, id);
			usuario.setNombre(nombre);
			usuario.setApellido(apellido);
			usuario.setEmail(nombre.toLowerCase() + "@example.com");
			return usuario;
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static Institucion institucion(UUID id, String nombre) {
		Institucion institucion = new Institucion(nombre, "DOJO-1");
		asignarId(institucion, id);
		return institucion;
	}

	private static Membresia membresia(
			UUID id,
			Usuario usuario,
			Institucion institucion,
			EnumSet<RolInstitucional> roles) {
		Membresia membresia = new Membresia(usuario, institucion, roles);
		asignarId(membresia, id);
		return membresia;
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
