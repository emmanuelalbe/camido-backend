package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import com.camido.backend.usuario.Usuario;

class SedeServiceTest {

	private MembresiaRepository membresias;
	private SedeRepository sedes;
	private SedeHorarioRepository horarios;
	private SedeFotografiaRepository fotografias;
	private SedeFotoAlmacenamiento almacenamiento;
	private SedeResponsableHistorialRepository historial;
	private SedeService service;

	private UUID usuarioId;
	private UUID institucionId;
	private UUID sedeId;
	private UUID membresiaProfesorId;
	private Institucion institucion;
	private Membresia organizador;
	private Membresia profesor;
	private Sede sedePrincipal;
	private Sede sedeSecundaria;

	@BeforeEach
	void setUp() {
		membresias = Mockito.mock(MembresiaRepository.class);
		sedes = Mockito.mock(SedeRepository.class);
		horarios = Mockito.mock(SedeHorarioRepository.class);
		fotografias = Mockito.mock(SedeFotografiaRepository.class);
		almacenamiento = Mockito.mock(SedeFotoAlmacenamiento.class);
		historial = Mockito.mock(SedeResponsableHistorialRepository.class);
		service = new SedeService(membresias, sedes, horarios, fotografias, almacenamiento, historial);

		usuarioId = UUID.randomUUID();
		institucionId = UUID.randomUUID();
		sedeId = UUID.randomUUID();
		membresiaProfesorId = UUID.randomUUID();
		institucion = institucion(institucionId, "Dojo Central");
		Usuario usuario = usuario(usuarioId);
		organizador = membresia(UUID.randomUUID(), usuario, institucion, EnumSet.of(RolInstitucional.ORGANIZADOR, RolInstitucional.PROFESOR));
		profesor = membresia(membresiaProfesorId, usuario, institucion, EnumSet.of(RolInstitucional.PROFESOR));
		sedePrincipal = sede(sedeId, institucion, profesor, true);
		sedeSecundaria = sede(UUID.randomUUID(), institucion, profesor, false);
		when(almacenamiento.subidaHabilitada()).thenReturn(false);
	}

	@Test
	void organizadorListaSedesConPrincipalPrimero() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(sedes.findByInstitucion_IdOrderByEsPrincipalDescNombreAsc(institucionId))
				.thenReturn(List.of(sedePrincipal, sedeSecundaria));

		List<SedeListadoItemResponse> listado = service.listar(usuarioId, institucionId);

		assertEquals(2, listado.size());
		assertTrue(listado.get(0).esPrincipal());
		assertFalse(listado.get(1).esPrincipal());
	}

	@Test
	void crearSedeSecundariaConProfesorValido() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(membresias.findByIdAndInstitucion_Id(membresiaProfesorId, institucionId)).thenReturn(Optional.of(profesor));
		when(sedes.saveAndFlush(any())).thenAnswer(invocacion -> {
			Sede sede = invocacion.getArgument(0);
			asignarId(sede, UUID.randomUUID());
			return sede;
		});
		when(sedes.findByIdAndInstitucion_Id(any(), eq(institucionId))).thenAnswer(inv -> Optional.of(sedeSecundaria));
		when(horarios.findBySede_IdOrderByDiaSemanaAscHoraInicioAsc(any())).thenReturn(List.of());
		when(fotografias.findBySede_IdOrderByOrdenAscCreadoEnAsc(any())).thenReturn(List.of());

		CrearSedeRequest request = new CrearSedeRequest();
		request.setNombre("Sede Norte");
		request.setProfesorResponsableMembresiaId(membresiaProfesorId);

		SedeDetalleResponse creada = service.crear(usuarioId, institucionId, request);

		assertEquals("Sede Norte", creada.nombre());
		assertFalse(creada.esPrincipal());
		ArgumentCaptor<Sede> captor = ArgumentCaptor.forClass(Sede.class);
		verify(sedes).saveAndFlush(captor.capture());
		assertFalse(captor.getValue().isEsPrincipal());
	}

	@Test
	void noAsignaProfesorDeOtraInstitucion() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(membresias.findByIdAndInstitucion_Id(membresiaProfesorId, institucionId)).thenReturn(Optional.empty());

		CrearSedeRequest request = new CrearSedeRequest();
		request.setNombre("Sede");
		request.setProfesorResponsableMembresiaId(membresiaProfesorId);

		assertThrows(ProfesorResponsableInvalidoException.class, () -> service.crear(usuarioId, institucionId, request));
		verify(sedes, never()).saveAndFlush(any());
	}

	@Test
	void actualizarNoModificaProfesorResponsable() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(sedes.findByIdAndInstitucion_Id(sedeId, institucionId)).thenReturn(Optional.of(sedePrincipal));
		when(horarios.findBySede_IdOrderByDiaSemanaAscHoraInicioAsc(sedeId)).thenReturn(List.of());
		when(fotografias.findBySede_IdOrderByOrdenAscCreadoEnAsc(sedeId)).thenReturn(List.of());

		ActualizarSedeRequest request = new ActualizarSedeRequest();
		request.setNombre("Sede renovada");
		request.setDireccion("Calle 1");
		request.setLocalidad("CABA");
		var h = new ActualizarSedeRequest.SedeHorarioEntrada();
		h.setDiaSemana(1);
		h.setHoraInicio(LocalTime.of(9, 0));
		h.setHoraFin(LocalTime.of(11, 0));
		request.setHorarios(List.of(h));

		SedeDetalleResponse actualizada = service.actualizar(usuarioId, institucionId, sedeId, request);

		assertEquals("Sede renovada", actualizada.nombre());
		assertEquals(membresiaProfesorId, actualizada.profesorResponsable().membresiaId());
		verify(horarios).deleteBySede_Id(sedeId);
		verify(horarios).saveAll(any());
	}

	@Test
	void organizadorCambiaResponsableYRegistraHistorial() {
		UUID nuevoId = UUID.randomUUID();
		Usuario otro = usuario(UUID.randomUUID());
		otro.setNombre("Luis");
		otro.setApellido("Gómez");
		Membresia nuevo = membresia(nuevoId, otro, institucion, EnumSet.of(RolInstitucional.PROFESOR));
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(sedes.findByIdAndInstitucionForUpdate(sedeId, institucionId)).thenReturn(Optional.of(sedePrincipal));
		when(membresias.findByIdAndInstitucion_Id(nuevoId, institucionId)).thenReturn(Optional.of(nuevo));
		when(horarios.findBySede_IdOrderByDiaSemanaAscHoraInicioAsc(sedeId)).thenReturn(List.of());
		when(fotografias.findBySede_IdOrderByOrdenAscCreadoEnAsc(sedeId)).thenReturn(List.of());

		SedeDetalleResponse respuesta = service.cambiarProfesorResponsable(usuarioId, institucionId, sedeId, nuevoId);

		assertEquals(nuevoId, respuesta.profesorResponsable().membresiaId());
		assertTrue(sedePrincipal.isEsPrincipal());
		verify(historial).save(any(SedeResponsableHistorial.class));
		verify(membresias, never()).save(any());
	}

	@Test
	void mismoProfesorNoCreaHistorial() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(sedes.findByIdAndInstitucionForUpdate(sedeId, institucionId)).thenReturn(Optional.of(sedePrincipal));
		when(horarios.findBySede_IdOrderByDiaSemanaAscHoraInicioAsc(sedeId)).thenReturn(List.of());
		when(fotografias.findBySede_IdOrderByOrdenAscCreadoEnAsc(sedeId)).thenReturn(List.of());

		service.cambiarProfesorResponsable(usuarioId, institucionId, sedeId, membresiaProfesorId);

		verify(historial, never()).save(any());
	}

	@Test
	void noAsignaProfesorDeOtraInstitucionAlCambiarResponsable() {
		UUID ajeno = UUID.randomUUID();
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(sedes.findByIdAndInstitucionForUpdate(sedeId, institucionId)).thenReturn(Optional.of(sedePrincipal));
		when(membresias.findByIdAndInstitucion_Id(ajeno, institucionId)).thenReturn(Optional.empty());

		assertThrows(
				ProfesorResponsableInvalidoException.class,
				() -> service.cambiarProfesorResponsable(usuarioId, institucionId, sedeId, ajeno));
		verify(historial, never()).save(any());
	}

	@Test
	void membresiaSinRolProfesorNoPuedeSerResponsable() {
		UUID alumnoId = UUID.randomUUID();
		Membresia alumno = membresia(alumnoId, usuario(UUID.randomUUID()), institucion, EnumSet.of(RolInstitucional.ALUMNO));
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(sedes.findByIdAndInstitucionForUpdate(sedeId, institucionId)).thenReturn(Optional.of(sedePrincipal));
		when(membresias.findByIdAndInstitucion_Id(alumnoId, institucionId)).thenReturn(Optional.of(alumno));

		assertThrows(
				ProfesorResponsableInvalidoException.class,
				() -> service.cambiarProfesorResponsable(usuarioId, institucionId, sedeId, alumnoId));
		verify(historial, never()).save(any());
	}

	@Test
	void horarioInvalidoRechazado() {
		when(membresias.findByUsuario_IdAndInstitucion_IdAndEstado(
				usuarioId, institucionId, MembresiaEstado.ACTIVA))
				.thenReturn(Optional.of(organizador));
		when(sedes.findByIdAndInstitucion_Id(sedeId, institucionId)).thenReturn(Optional.of(sedePrincipal));

		ActualizarSedeRequest request = new ActualizarSedeRequest();
		request.setNombre("Sede");
		var h = new ActualizarSedeRequest.SedeHorarioEntrada();
		h.setDiaSemana(1);
		h.setHoraInicio(LocalTime.of(12, 0));
		h.setHoraFin(LocalTime.of(10, 0));
		request.setHorarios(List.of(h));

		assertThrows(SedeDatosInvalidosException.class, () -> service.actualizar(usuarioId, institucionId, sedeId, request));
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

	private static Institucion institucion(UUID id, String nombre) {
		Institucion institucion = new Institucion(nombre, "CODIGO");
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

	private static Sede sede(UUID id, Institucion institucion, Membresia responsable, boolean principal) {
		Sede sede = principal ? Sede.principal(institucion, responsable) : Sede.secundaria(institucion, "Sede Norte", responsable);
		asignarId(sede, id);
		return sede;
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