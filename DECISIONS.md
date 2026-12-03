# DECISIONS.md — Cami-Do

Reglas de producto ya cerradas. `AGENTS.md` dice cómo trabajar. `PROGRESS.md` dice en qué estado está cada módulo.

En este documento, **Confirmado** son reglas vigentes. **Pendiente de definir** son detalles operativos o módulos futuros no implementados todavía.

---

## Cuenta e intención de incorporación

**Confirmado**

La cuenta personal no tiene un rol global. Una persona puede ser alumna en una institución, profesora en otra y organizadora en otra. Los roles ORGANIZADOR, PROFESOR y ALUMNO pertenecen a la membresía usuario-institución.

Al crear la cuenta se elige un recorrido inicial. Es una intención de incorporación, no un permiso.

1. **ALUMNO:** debe seleccionar obligatoriamente su categoría o cinturón actual.
2. **PROFESOR:** debe seleccionar obligatoriamente su categoría o cinturón actual.
3. **ORGANIZADOR:** puede seleccionar una categoría, pero no es obligatorio.

Esa intención se envía en `POST /api/usuarios/registro` para validar el alta. No se guarda en `Usuario` y no crea una membresía. Guardarla ahora como único valor de la cuenta la convertiría en un rol global. La incorporación real se modela sobre membresías.

## Categoría declarada

**Confirmado**

La categoría informada en el registro es DECLARADA. No es un cinturón reconocido por una institución.

Se guarda en `declaraciones_categoria`, con referencia al usuario y al catálogo ITF. No se escribe en `Usuario`. No otorga roles ni habilita notas oficiales.

El catálogo sale de `GET /api/categorias`. No se duplica en Angular.

Los profesores deben tener una categoría declarada. Si al crear una institución el fundador todavía no la declaró, se solicita en ese flujo reutilizando `declaraciones_categoria`, sin sobrescribir una declaración válida existente.

Las categorías Dan/Gup son independientes de los roles institucionales.

## Verificación de email pausada solo en local (temporal)

**Confirmado (excepción temporal de desarrollo)**

La verificación de correo sigue obligatoria por defecto y en cualquier arranque que no sea el perfil Spring `local`. El login exige `email_verificado=true`, y el alta intenta enviar el enlace con el proveedor ya configurado (Resend o ninguno).

Para seguir el MVP sin dominio ni correo real se puede pausar esa obligación, de forma explícita y solo en desarrollo local:

- Perfil `local`, sin `prod` ni `production`.
- `CAMIDO_VERIFICACION_EMAIL_OBLIGATORIA=false`.

Con la pausa, una cuenta `ACTIVA` entra con la contraseña correcta aunque `email_verificado` siga en `false`. No se envía el correo, no se crean tokens nuevos y no se cambia `email_verificado`. BCrypt, sesión, CSRF y las validaciones del registro no cambian. El endpoint de verificación sigue disponible.

Si esa variable vale `false` sin el perfil `local`, o junto con `prod` / `production`, el backend no arranca.

Esta excepción se retira antes de publicar. Hasta entonces no se considera cerrado el registro con correo real.

---

## Usuarios y roles institucionales

**Confirmado**

- Existen únicamente tres roles institucionales: ORGANIZADOR, PROFESOR y ALUMNO.
- Una persona puede pertenecer a distintas instituciones y tener roles diferentes en cada una.
- No crear roles nuevos llamados TITULAR, RESPONSABLE o PROFESOR_SUPERIOR.
- Los roles aprobados viven solo en `membresia_roles`. Las solicitudes en `membresia_rol_solicitudes` nunca otorgan permisos por sí solas.

---

## Instituciones y sedes

**Confirmado**

- Quien crea una institución es instructor/profesor y recibe automáticamente los roles ORGANIZADOR y PROFESOR en esa institución.
- Al crear la institución también se crea una Sede Principal.
- El organizador fundador queda automáticamente asignado como profesor responsable de Sede Principal.
- Cada sede tiene un único profesor responsable activo.
- Un profesor puede estar a cargo de varias sedes.
- El organizador puede cambiar al profesor responsable de una sede.
- Cambiar al profesor responsable no elimina la sede ni modifica el historial académico anterior.
- Una sede puede tener profesores colaboradores, pero estos no adquieren automáticamente alumnos propios.
- Si un profesor quiere tener alumnos propios, debe solicitar la creación de una sede. El organizador aprueba o rechaza.
- Dos sedes pueden compartir dirección física.
- El profesor responsable de una sede se modela referenciando la membresía institucional con rol PROFESOR. No existe una entidad ni rol aparte de “titular”.
- El usuario fundador se toma de la sesión autenticada; nunca de un `usuarioId` enviado por el cliente.
- El código de la institución lo genera el backend y es único sin distinguir mayúsculas.
- El panel/dashboard institucional privado es exclusivo de membresías activas con rol ORGANIZADOR de esa institución.
- Tras el login, `GET /api/instituciones/mias` recupera las instituciones `ACTIVA` donde el usuario tiene membresía `ACTIVA` con rol ORGANIZADOR. Con una sola, el frontend entra al dashboard; con varias, muestra selección; sin ninguna, ofrece crear.
- Los indicadores del dashboard cuentan sedes `ACTIVA`, y usuarios distintos con rol PROFESOR o ALUMNO sobre membresías `ACTIVA`. Las solicitudes pendientes y membresías no activas no se cuentan.
- Todavía no existe asignación alumno↔sede en el esquema: el total de alumnos refleja membresías activas con rol ALUMNO (incluye conceptualmente a quienes aún no tienen sede).

**Confirmado (módulo 4.3)**

- El organizador administra sedes vía API bajo `/api/instituciones/{id}/sedes` con sesión y rol ORGANIZADOR activo.
- Dirección y localidad son campos opcionales en `sedes`; no hay unicidad de dirección.
- Horarios semanales en `sede_horarios` (varios por día; `hora_inicio` < `hora_fin`).
- Metadatos de fotografías en `sede_fotografias`; archivos fuera de PostgreSQL.
- La edición administrativa **no** cambia profesor responsable, `es_principal` ni institución propietaria.
- Creación directa de sedes secundarias: nombre + profesor con membresía `ACTIVA` y rol `PROFESOR` de la misma institución.
- Enlace a Google Maps: URL de búsqueda pública codificada desde dirección/localidad (sin API de mapas de pago).
- Listado ordenado con Sede Principal primero; separación multi-institución en todas las operaciones (identificadores en ruta + verificación de tenant en backend).
- La edición administrativa **no** modifica el `estado` de la sede (cierre/baja lógica es otro módulo).
- No puede crearse una segunda Sede Principal ni marcarse una secundaria como principal por este flujo.
- Fotografías: metadatos en BD; binarios fuera de PostgreSQL. Tipos permitidos JPEG/PNG/WebP; tamaño máximo **5 MB**; descarga del archivo solo con sesión de organizador autorizado.

**Almacenamiento local de fotografías (módulo 4.3 — solo desarrollo)**

- Mecanismo actual: carpeta en disco del servidor (`camido.sede-fotos.directorio` / env `CAMIDO_SEDE_FOTOS_DIR`). Si está vacío, la subida responde **503** y el detalle expone `fotografiasSubidaHabilitada: false`.
- Uso previsto: **desarrollo local** en la máquina del backend (ruta escribible, fuera del repo, no versionada).
- **No** es la solución de despliegue: en producción no debe configurarse un directorio local efímero ni depender del disco del contenedor/VM sin respaldo ni CDN.
- Despliegue futuro: **Supabase Storage** (u otro objeto privado) con credenciales solo en backend; PostgreSQL conserva referencias y metadatos. Pendiente de implementación.
- Sin directorio configurado, consultar y eliminar metadatos/fotos ya persistidas sigue sujeto a las mismas reglas de autorización; la subida nueva queda bloqueada.

**Pendiente de definir / futuro cercano (post 4.3)**

- Integración con **Supabase Storage** para fotografías en producción.
- Flujo acordado (no implementado): un **PROFESOR** activo solicita una nueva sede; el **ORGANIZADOR** aprueba o rechaza; el solicitante puede quedar responsable al aprobarse.
- Profesores colaboradores.
- Asignación persistente de alumno a una sede activa.
- Base de datos **aislada** obligatoria para integración: variables `DB_TEST_*`, perfil Maven `-Pintegration` (ver `AGENTS.md` y `PROGRESS.md`).

**Confirmado (módulo 4.4)**

- El ORGANIZADOR activo cambia al profesor responsable de cualquier sede de su institución, incluida la Sede Principal, sin quitarle los roles ORGANIZADOR ni PROFESOR al anterior.
- El responsable vigente sigue siendo `sedes.profesor_responsable_membresia_id`.
- Cada reemplazo real se guarda en `sede_responsable_historial` (sede, membresía anterior, membresía nueva, usuario organizador, instante). No se inventan fechas para asignaciones anteriores a V6.
- Elegir al mismo responsable no genera un registro de historial.
- La operación no modifica nombre, dirección, horarios, estado ni `es_principal`.
- Dos cambios simultáneos se serializan con bloqueo de fila de la sede (`PESSIMISTIC_WRITE`).

**Confirmado (módulo 5.1)**

- Un usuario autenticado busca instituciones `ACTIVA` por nombre o código y solicita el rol `PROFESOR`.
- La solicitud se guarda en `membresia_rol_solicitudes` y no otorga permisos.
- Si no hay membresía, se crea una `PENDIENTE` sin roles. Si ya es `ALUMNO`, se conserva ese rol y se agrega `PROFESOR` solo al aprobar.
- La categoría se reutiliza de `declaraciones_categoria`. No se pisa una declaración existente. No es un reconocimiento oficial.
- Aprobar o rechazar lo hace un `ORGANIZADOR` activo de esa institución. El motivo queda en el texto fijo que exige la tabla. El rechazo no borra la cuenta ni otros roles.
- El profesor aprobado no queda responsable de ninguna sede. Aparece en el selector del 4.4 porque su membresía pasa a `ACTIVA` con rol `PROFESOR`.
- No hay migración nueva: se usa el esquema de V1.

**Regla futura (alumnos, no implementada)**

- Si el ORGANIZADOR reemplaza al profesor responsable, los alumnos activos de esa sede pasan a depender académicamente del nuevo profesor sin cambiar de sede. Se conservan categorías, exámenes, notas, evidencias y el historial de responsables. Se implementa cuando exista la relación alumno-sede.

---

## Alumnos

**Confirmado**

- Cada alumno pertenece a una única sede activa por institución.
- El profesor responsable de la sede acepta las solicitudes de ingreso de alumnos.
- El organizador no necesita aprobar cada ingreso.
- El historial académico y la categoría vigente deben conservarse ante cambios de sede o profesor.

**Pendiente de definir**

- El detalle de persistencia de la categoría institucional vigente frente a la declaración inicial. El MVP académico ya fija que son operaciones distintas; no fija la tabla.
- Los nombres de estado de la solicitud de ingreso. Se sabe que el profesor acepta o rechaza; no el enumerado.

El circuito de incorporación, exámenes y libreta del MVP académico está en la sección siguiente. No reemplaza las reglas de traslados ni de cierre de sedes, que siguen postergadas.

---

## Traslados entre sedes

**Confirmado**

- El alumno solicita el traslado.
- El profesor de origen autoriza la salida.
- El profesor de destino acepta la incorporación.
- El organizador recibe una notificación.
- Mientras no estén ambas aprobaciones, el alumno permanece en su sede original.
- Al día 15 se envía un recordatorio automático si sigue pendiente.
- Al día 20 se escala al organizador si sigue sin respuesta.
- Nunca se aprueba automáticamente un traslado por vencimiento.
- Se conserva el historial del traslado.

**Pendiente de definir**

- Canal y formato de notificaciones/recordatorios.
- Contenido exacto del historial de traslado y retención.

*Estado de implementación: documentado; no implementado.*

---

## Cierre de sedes

**Confirmado**

- El organizador puede dar de baja una sede.
- La sede se desactiva sin eliminar su historial.
- Sus alumnos mantienen su membresía institucional y su trayectoria académica, pero quedan sin sede asignada.
- Pueden solicitar su incorporación a cualquier sede activa de la misma institución, incluida la Principal.
- Solo se requiere aprobación del profesor de destino, no del profesor saliente.
- Antes de cerrar una sede deben controlarse las evaluaciones pendientes, las solicitudes abiertas y los alumnos afectados.
- Ninguna evaluación pendiente puede desaparecer, aprobarse automáticamente o quedar sin responsable de revisión.
- Si existen evaluaciones pendientes, el cierre debe impedirse hasta resolverlas o asignar su revisión a un PROFESOR autorizado mediante intervención excepcional del ORGANIZADOR.
- Deben conservarse el autor original, las evidencias y la auditoría de la resolución.
- Las sedes cerradas no consumirán cupos de sedes activas de futuros planes de suscripción.

**Pendiente de definir**

- Límites y precios de suscripciones.
- Criterios operativos exactos de la intervención excepcional del organizador sobre evaluaciones.

*Estado de implementación: documentado; no implementado.*

---

## MVP académico

Primera versión publicable. Confirmado el 2026-12-02. No está desarrollado, salvo lo que `PROGRESS.md` marca como implementado.

**Incluye**

- Usuarios, autenticación, instituciones y sedes.
- Profesores y solicitudes de incorporación.
- El profesor tiene un panel propio. Ve las sedes donde su membresía es la responsable. No administra la institución por ser profesor.
- Incorporación de alumnos a una sede y reconocimiento de categorías.
- Eventos de examen, inscripciones, notas, oficialización y ascensos.
- Libreta digital e historial académico.
- Notificaciones internas.
- Corrección autorizada de notas oficiales.

**Sigue postergado**

- Traslados entre sedes y sus plazos.
- Cierre de sedes y reubicación de alumnos.
- Jerarquía de profesores superiores.
- Liquidaciones, derechos de examen y distribución de ingresos.
- Suscripciones, pagos y límites por plan.
- Gestión completa de colaboradores de una sede.

### Incorporación de alumnos

- La fecha de nacimiento es obligatoria para quien se registra como ALUMNO. Hoy el alta la pide para cualquier cuenta. No se decidió volverla opcional para profesor u organizador.
- El alumno solicita incorporarse a una sede. El profesor responsable acepta o rechaza. El organizador no aprueba cada ingreso.
- El reconocimiento de categoría es otra operación. La categoría declarada al registrarse no es la categoría institucional.
- El profesor tendrá «Alumnos en espera» y «Categorías pendientes».
- El organizador consulta alumnos y categorías de cada sede, y puede modificar la categoría institucional. Eso avisa por dentro al alumno y al profesor. El mensaje explicativo es opcional.
- Un alumno tiene una sola sede activa por institución.

### Profesores

- Los únicos roles son ORGANIZADOR, PROFESOR y ALUMNO, y viven en la membresía.
- El profesor responsable administra los alumnos de su sede según estos permisos.
- Organizador y profesor responsable podrán ver los colaboradores de la sede cuando esa consulta exista.

### Exámenes

- El organizador crea un evento EXAMEN con fecha, hora, lugar y dirección.
- Puede definir un horario general o, de forma opcional, turnos por categoría.
- Puede limitar un rango de categorías y una edad mínima, máxima, ambas o ninguna. La edad se calcula con la fecha del examen.
- Puede fijar apertura y cierre de inscripciones. Si no lo hace, se inscribe desde la publicación hasta el inicio del examen.
- El alumno necesita categoría institucional reconocida y dentro del rango.
- El alumno cancela su inscripción dentro del período, sin permiso del profesor. Cancelado y AUSENTE son estados distintos.
- Si el organizador cambia el rango, vale para todos. No hay excepciones individuales. Antes se muestra el rango anterior, el nuevo y cuántas inscripciones se estiman afectadas. Las que dejan de cumplir pasan a EN REVISIÓN. No se cancelan solas. Solo el ORGANIZADOR resuelve EN REVISIÓN. Se avisa al alumno, al profesor responsable y al organizador. El organizador las ve en Notificaciones → Eventos. No se guarda historial de versiones del evento.

### Notas y libreta

- El examen es presencial. Después de su fecha, el profesor responsable carga las notas de sus alumnos inscriptos.
- Elige APROBADO, DESAPROBADO o AUSENTE. Antes de oficializar ve todas las notas y puede volver a corregirlas. Al confirmar, la nota queda oficial sin otra aprobación.
- El resultado entra en la libreta. Si corresponde un ascenso por examen aprobado, se actualiza la categoría institucional.
- **Pendiente:** no está definido cuándo «corresponde» el ascenso ni cómo se configura la escala de cada institución, más allá de esos tres resultados.
- El alumno recibe una notificación interna. El organizador también recibe los resultados oficiales de sus sedes.

### Corrección de una nota oficial

- El profesor la solicita. Solo el organizador la aprueba o la rechaza.
- Queda historial de lo modificado. **Pendiente:** no está definido qué campos exactos guarda ese historial.
- No hay recálculo retrospectivo de cinturones ni retroceso automático por exámenes viejos.
- Corregir la categoría institucional es otra operación.

### Notificaciones

- La actividad académica se avisa dentro de la aplicación, no por correo.
- La bandeja del organizador se agrupa como Institución → Fecha → Sede → Evento.
- Hay filtros por fecha, sede y tipo de actividad.
- Un aviso informativo no es lo mismo que un asunto que pide una acción.
- Un aviso agrupado se puede abrir en sus detalles.

---

## Funcionalidades futuras (solo documentadas)

**No implementar ahora.** Los exámenes, la libreta y las notificaciones internas pasaron al MVP académico. Siguen afuera:

- Relación jerárquica entre profesores y sus profesores superiores.
- Distribución de ingresos por derechos de examen.
- Suscripciones, pagos y límites por plan.
- Traslados entre sedes y cierre de sedes, con las reglas ya escritas arriba.
