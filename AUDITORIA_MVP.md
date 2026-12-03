# Auditoría del MVP — Cami-Do

Fecha: 2026-12-02. Solo lectura. No se modificó código, permisos, migraciones ni datos. No se aplican correcciones hasta que se revise este informe.

## Acceso a los repositorios

Los dos proyectos están disponibles en este workspace:

- Backend: `camido-backend` (`backend/pom.xml`, Java, Flyway V1–V6).
- Frontend: `camido-frontend` (`angular.json`, rutas y pantallas en `src/app`).

La auditoría cubre ambos. No es un informe parcial.

`SPEC.md` no existe. El alcance se tomó de `DECISIONS.md`, `PROGRESS.md` y `backend/AGENTS.md`.

## Cómo leer la evidencia

Cada afirmación usa una sola de estas fuentes. No se mezclan.

| Marca | Significado |
|---|---|
| **Código** | Lectura del fuente, de una migración o de una plantilla. No demuestra que la pantalla se vea bien en el navegador. |
| **Test automático** | `./mvnw test`, `npx ng build` o `npx ng test --watch=false` ejecutados el 2026-12-02. Compilar no equivale a que el flujo funcione. |
| **Manual previa** | Validación que ya consta en `PROGRESS.md`, hecha por el responsable del proyecto antes de esta auditoría. Esta pasada no la repitió en el navegador. |
| **Falta navegador** | El código muestra un comportamiento de interfaz que hay que confirmar haciendo clic. |
| **Decisión pendiente** | No hay regla de negocio suficiente. No se eligió una interpretación. |

No hay un hallazgo **P0** demostrado (fuga entre instituciones, pérdida de datos o historial corrupto por la API actual). Eso sale del **código**, no de una prueba de intrusión en el navegador.

---

## 1. Checklist del MVP

Estados: **IMPLEMENTADA Y VALIDADA**, **IMPLEMENTADA, PENDIENTE DE VALIDAR**, **IMPLEMENTADA PARCIALMENTE**, **NO IMPLEMENTADA**, **FUTURA / FUERA DEL MVP**, **INCONSISTENCIA DETECTADA**.

Las pruebas unitarias no cuentan como validación completa. Donde el checklist dice **VALIDADA**, la fuente es la **manual previa** anotada en `PROGRESS.md`, no una pasada de navegador de esta auditoría. Compilar y pasar Vitest no se usó para marcar una pantalla como validada.

### Autenticación y registro

| Funcionalidad | Estado | Evidencia |
|---|---|---|
| Registro con intención ALUMNO / PROFESOR / ORGANIZADOR, sin rol global | IMPLEMENTADA Y VALIDADA | `RegistroUsuarioService`, `DECISIONS.md` (cuenta). E2E de registro documentado en `PROGRESS.md`. |
| Categoría declarada en `declaraciones_categoria`, catálogo `GET /api/categorias` | IMPLEMENTADA Y VALIDADA | V3. No se pisa una declaración existente al crear institución o al solicitar ser profesor. |
| Verificación de email y login con correo verificado | IMPLEMENTADA, PENDIENTE DE VALIDAR en producción | Pausada solo con perfil `local` y `CAMIDO_VERIFICACION_EMAIL_OBLIGATORIA=false`. Falta dominio, Resend de producción y E2E real. |
| Sesión, CSRF (`XSRF-TOKEN` / `X-XSRF-TOKEN`) y guard de rutas autenticadas | IMPLEMENTADA Y VALIDADA en los flujos manuales ya hechos | `SecurityConfig`, `auth.guard.ts`. |
| Cierre de sesión usable cuando hay una sola institución organizada | INCONSISTENCIA DETECTADA | **Código** + **falta navegador**. Ver NAV-01. |
| Recuperación de contraseña y consentimiento de menores | NO IMPLEMENTADA | Quedan en la lista histórica de `PROGRESS.md`. No hay regla de producto cerrada en `DECISIONS.md`. |

### Instituciones

| Funcionalidad | Estado |
|---|---|
| Alta con fundador ORGANIZADOR+PROFESOR, código único y Sede Principal | IMPLEMENTADA Y VALIDADA (4.1) |
| Dashboard solo para membresía ACTIVA + ORGANIZADOR | IMPLEMENTADA Y VALIDADA (4.2) |
| Conteos de sedes, profesores y alumnos activos | IMPLEMENTADA Y VALIDADA (4.2). El conteo de alumnos es por rol, porque no existe alumno-sede. |
| `GET /api/instituciones/mias` solo instituciones organizadas | IMPLEMENTADA. Coincide con la decisión. No lista instituciones donde la persona es solo PROFESOR. |

### Sedes

| Funcionalidad | Estado |
|---|---|
| Listado, ficha, dirección, Maps, horarios, edición administrativa | IMPLEMENTADA Y VALIDADA (4.3) |
| Crear sede secundaria con un PROFESOR activo de la misma institución | IMPLEMENTADA Y VALIDADA (4.3) |
| Fotografías: metadatos y API de subida/baja/descarga | IMPLEMENTADA PARCIALMENTE. Sin `CAMIDO_SEDE_FOTOS_DIR` la subida responde 503 y el input queda deshabilitado. No hay Supabase Storage. |
| Cambio de profesor responsable e historial | IMPLEMENTADA Y VALIDADA (4.4) |
| Cierre de sede | NO IMPLEMENTADA. Reglas cerradas en `DECISIONS.md`, sin código. |

### Profesores

| Funcionalidad | Estado |
|---|---|
| Búsqueda de institución, solicitud, aprobación y aparición en selectores | IMPLEMENTADA Y VALIDADA (5.1, según la prueba manual del 2026-11-29) |
| Rechazo de solicitud | IMPLEMENTADA, PENDIENTE DE VALIDAR. Hay API, confirmación en el panel y test unitario. La validación manual citada no incluye el rechazo. |
| Conservar ALUMNO al agregar PROFESOR | IMPLEMENTADA, PENDIENTE DE VALIDAR de forma manual. El caso está en `SolicitudProfesorServiceTest.aprobacionAgregaProfesorYConservaAlumno`. No existe todavía el alta de alumnos. |
| Profesor aprobado sin sede asignada | IMPLEMENTADA en backend (no se crea sede). No hay pantalla para que ese profesor vea sus instituciones. Ver DEC-01. |
| Invitaciones, colaboradores, solicitud de sede por un profesor, bajas de profesores | FUTURA / FUERA DEL MVP. Están nombradas en `DECISIONS.md` y no hay código. |

### Núcleo académico

El propósito indicado para esta revisión es que el alumno consulte su trayectoria y que el profesor registre evaluaciones, exámenes y notas. Ese propósito no está escrito así en `AGENTS.md`, `DECISIONS.md` ni `PROGRESS.md`. La clasificación anterior de este informe, que los dejaba fuera del MVP, se corrige aquí. No se reescribe el alcance en los otros documentos.

| Funcionalidad | Estado |
|---|---|
| Ingreso del alumno y pertenencia a una sede | ESENCIAL DEL MVP, NO IMPLEMENTADA. `DECISIONS.md` (Alumnos) ya lo confirma. Plazos y estados de la solicitud siguen sin definir. |
| Categoría oficial por institución, distinta de la declaración inicial | ESENCIAL PARA LA TRAYECTORIA, PERO EL MODELO ESTÁ INCOMPLETO. Ver decisiones a confirmar. |
| Evaluaciones, exámenes y notas registradas por el profesor | ESENCIAL DEL MVP, NO IMPLEMENTADA. `DECISIONS.md` las supone al hablar de historial, cierre de sede y cambio de responsable, y a la vez las agrupa en «No implementar ahora». |
| Consulta de trayectoria y libreta por el alumno | ESENCIAL DEL MVP, NO IMPLEMENTADA. La misma contradicción documental. |
| Traslados entre sedes | REGLAS CONFIRMADAS, NO IMPLEMENTADAS. No están en «Funcionalidades futuras». No se decide aquí si entran en el primer corte académico. |
| Cierre de sede sin perder historial ni evaluaciones | REGLAS CONFIRMADAS, NO IMPLEMENTADAS. Igual que los traslados. |

### Lo que los documentos postergan expresamente

| Funcionalidad | Estado |
|---|---|
| Jerarquía de profesor superior | POSTERGADA. `DECISIONS.md`, «No implementar ahora». |
| Distribución de ingresos por derechos de examen | POSTERGADA. Es dinero, no el registro del examen. |
| Suscripciones, límites y precios | POSTERGADA. |
| Pagos y liquidaciones | POSTERGADA en esa misma lista, mezclados en un solo ítem con exámenes y libretas. Hay que separar ese ítem. Ver contradicción C-01. |
| Invitaciones, colaboradores, solicitud de sede por un profesor, bajas de profesores | NOMBRADOS COMO PENDIENTES DE MÓDULOS POSTERIORES en `DECISIONS.md` (post 4.3) y en el fuera de alcance del 5.1. No están en el propósito académico central. Su lugar en el MVP queda para confirmar. |

### Preparación de producción

| Funcionalidad | Estado |
|---|---|
| Verificación de email obligatoria, dominio y Resend | PENDIENTE |
| Almacenamiento persistente de fotos | PENDIENTE |
| Pruebas de integración `DB_TEST_*` | PENDIENTE. En esta auditoría `DB_TEST_HOST` no está definida. No se ejecutó `-Pintegration`. |
| Límite de login en memoria | IMPLEMENTADA, no compartida entre instancias. Documentado en `PROGRESS.md`. |

---

## 2. Pantallas, rutas y acciones

El guard (`auth.guard.ts`) solo comprueba sesión. El rol lo exige el backend. Cualquier usuario autenticado puede abrir una URL de organizador; la API responde 403 o 404.

| Ruta | Quién la usa | Qué muestra | Acciones | ¿La operación existe? |
|---|---|---|---|---|
| `/` | Público | Marca y accesos | Iniciar sesión, Crear cuenta | Sí |
| `/registro` | Público | Alta e intención | Enviar registro; ir a login o a verificación | Sí |
| `/verificar-email` | Público | Resultado del enlace | Verificación | Sí. El uso real depende del correo. |
| `/login` | Público | Email y contraseña | Entrar → `/bienvenida` | Sí |
| `/bienvenida` | Autenticado | Instituciones que organiza | Abrir una, crear, solicitar ser profesor, reintentar, cerrar sesión | Sí. Con una sola institución redirige al panel y esta pantalla no permanece. |
| `/profesor/solicitar` | Autenticado | Búsqueda, código, categoría, estado de la solicitud | Buscar, elegir, solicitar | Sí. Validado en 5.1. |
| `/instituciones/nueva` | Autenticado | Alta | Crear institución | Sí. Validado en 4.1. |
| `/instituciones/:id` | Pensada para ORGANIZADOR | Indicadores, solicitudes, accesos | Aprobar/rechazar, abrir sede principal, listado de sedes, volver, crear otra, solicitar ser profesor | Sí, salvo los dos directorios. |
| `/instituciones/:id/sedes` | ORGANIZADOR | Listado | Abrir sede, crear sede, volver | Sí |
| `/instituciones/:id/sedes/nueva` | ORGANIZADOR | Nombre y profesor | Crear | Sí |
| `/instituciones/:id/sedes/:sedeId` | ORGANIZADOR | Ficha | Cambiar responsable, historial, Maps, horarios, fotos, editar, volver | Sí. Fotos operativas solo con almacenamiento configurado. |

No hay pantalla de «detalle de institución» distinta del dashboard. `GET /api/instituciones/{id}` existe en `InstitucionController.obtener` y el frontend no lo llama.

### Panel del organizador que también es profesor

Acciones que el contexto institucional necesita y que ya están visibles:

- Principales: Sede Principal, Sedes institucionales, Solicitudes de profesores.
- De la ficha: ver responsable, cambiarlo con confirmación, editar datos administrativos, horarios, Maps.
- Secundarias, y coherentes con varias instituciones: Crear otra institución, Solicitar ser profesor (busca otra institución; si pide la actual y ya es profesor, el backend responde 409 `YA_ES_PROFESOR`).

No son botones operativos a medias:

- «Directorio de profesores» y «Directorio de alumnos» son `div`, no enlaces. El texto dice «Disponible en un módulo posterior» (`detalle-institucion.html`). Coinciden con módulos no implementados. No recomiendo quitarlos sin una decisión de presentación.

No corresponde ocultar «Solicitar ser profesor» ni «Crear otra institución» por ser organizador de esta institución: puede incorporarse a otra.

Falta una acción de sesión en el panel. El único «Cerrar sesión» está en `/bienvenida`.

### Experiencia visual

Títulos y términos («Sede Principal», «profesor responsable», «categoría declarada») coinciden con las decisiones. Los cambios de responsable y de solicitud piden confirmación y bloquean el doble envío. Hay estados de carga. El CSS de marca, botones y formularios está copiado en cada componente; no hay hojas que se contradigan de forma funcional. No hace falta un rediseño.

El aviso de fotografías muestra el nombre de la variable `CAMIDO_SEDE_FOTOS_DIR` al organizador. Es correcto como estado, y es más técnico que el resto de la interfaz.

---

## 3. Matriz de autorización

El backend mira membresía `ACTIVA` y rol en `membresia_roles`. Una solicitud `PENDIENTE` no agrega el rol.

| Perfil | Qué puede hacer ahora | Qué no puede | Comprobable hoy |
|---|---|---|---|
| Autenticado sin instituciones | Registrarse ya hecho, buscar institución, solicitar PROFESOR, crear institución | Dashboard y sedes ajenas | Sí |
| ORGANIZADOR y PROFESOR de una institución | Panel, sedes, cambio de responsable, aprobar profesores | Entrar a otra institución cambiando el id | Sí, por código. El aislamiento está en cada servicio (`exigirOrganizador` + id de institución). |
| PROFESOR aprobado sin sede | Aparece en los selectores del organizador | Ver un panel propio | El alta está validada. La ausencia de panel es decisión abierta (DEC-01). |
| PROFESOR de varias sedes | El modelo lo permite. El organizador lo asigna. | El profesor no administra esas sedes | La asignación múltiple está en la regla y en el 4.4. No hay UI de profesor. |
| Roles distintos en varias instituciones | `mias` lista solo las que organiza. Con dos o más, `/bienvenida` muestra selector. | Ver las que solo lo tienen como PROFESOR | Selector: pendiente el E2E de navegador ya anotado en `PROGRESS.md`. |
| ALUMNO | No hay flujo | — | Prueba futura. El test unitario solo cubre conservar el rol al aprobar PROFESOR. |
| Membresía PENDIENTE | Ningún permiso de profesor ni de organizador | Dashboard: 404 si no hay membresía ACTIVA | Sí, por código |
| Membresía BAJA | No puede pedir PROFESOR (`MEMBRESIA_NO_DISPONIBLE`) | — | Solo código. No hay pantalla de baja. |
| Sin autorización sobre una institución | 404 si no tiene membresía ACTIVA; 403 `ACCESO_DENEGADO` si está activo sin rol ORGANIZADOR | Operar por un id ajeno | Sí, por código. No reejecuté un ataque manual en esta auditoría. |

---

## 4. Inconsistencias

Categorías: **ERROR CONFIRMADO**, **REQUIERE DECISIÓN FUNCIONAL**, **MEJORA OPCIONAL**.

| Id | Clase | Módulo | Dónde | Problema | Regla o evidencia | Impacto | Prioridad | Recomendación | Riesgo de tocarlo | Cómo se comprobó |
|---|---|---|---|---|---|---|---|---|---|---|
| NAV-01 | CORREGIDO el 2026-12-02 y cubierto por pruebas automáticas. Falta el recorrido en el navegador. | Navegación | `bienvenida.ts` no redirige si el estado de navegación trae `permanecer`. `detalle-institucion` manda ese estado en «Volver» y ofrece `AuthService.logout`. | Con una sola institución, entrar desde el login sigue yendo al panel. «Volver» se queda en la bienvenida. El panel tiene «Cerrar sesión». | `DECISIONS.md`: con una institución se entra al dashboard. | Quedaba inalcanzable el cierre de sesión. | P1 | Hecho en frontend. | Bajo. | **Código** y pruebas de `bienvenida.spec.ts` y `detalle-institucion.spec.ts`. **Falta navegador.** |
| ERR-01 | CORREGIDO el 2026-12-02 y cubierto por pruebas automáticas. Falta el recorrido en el navegador. | Sedes e institución | Cargas de `detalle-institucion`, `listado-sedes`, `detalle-sede` y `crear-sede` | «No tenés permiso» solo si el cuerpo trae `codigo: ACCESO_DENEGADO`. Un 403 distinto y un HTTP 500 no usan ese texto. | Criterio ya usado al guardar la ficha y al cambiar responsable. | Un 403 ajeno al permiso ya no se presenta como falta de autorización. | P2 | Hecho en esas pantallas. | Bajo. | **Código** y specs de esas pantallas. **Falta navegador.** |
| DB-01 | ERROR CONFIRMADO como hueco de esquema, no como fallo de la API | Sedes | `V4__create_sedes.sql`: `fk_sedes_profesor_responsable_membresia` apunta a `membresias(id)` y no exige la misma `institucion_id` | La base no impide un responsable de otra institución. | `SedeService.exigirProfesorResponsable` sí lo rechaza. La API no escribe ese caso. | Solo importa si alguien escribe SQL fuera del servicio. | P2 | No cambiar V4. Si se quiere cerrar, una migración nueva. No es bloqueo para seguir. | Medio si se agrega un check sobre datos ya cargados. | **Código** (SQL y servicio). No hay test de integración que lo ejecute contra PostgreSQL. |
| DEC-01 | REQUIERE DECISIÓN FUNCIONAL | Profesores | `InstitucionService.listarOrganizadas`; `/bienvenida` | Quien es solo PROFESOR no ve esa institución. La bienvenida le ofrece crear una. | `DECISIONS.md`: `mias` lista instituciones donde es ORGANIZADOR. Con ninguna, ofrece crear. No hay regla de un inicio para el profesor. | Puede parecer que la aprobación no lo incorporó, aunque el organizador sí lo ve en los selectores. | P2 de producto | Decidir si el profesor necesita una pantalla propia antes del módulo de alumnos. No es código muerto. | Ninguno hasta decidir. | **Decisión pendiente**. El código cumple la regla escrita de `mias`. |
| UX-01 | MEJORA OPCIONAL | Panel | `detalle-institucion.html` directorios | Bloques que anuncian módulos futuros. | No hay decisión que pida mostrarlos ni ocultarlos. | Pueden leerse como funciones rotas, aunque el texto dice que son posteriores. | P3 | Dejarlos hasta decidir la presentación. No eliminarlos en silencio. | Ninguno si no se tocan. | **Código** (son `div`, no enlaces). **Falta navegador** si se quiere juzgar si confunden. |
| UX-02 | MEJORA OPCIONAL | 5.1 | Enlace «Solicitar ser profesor» en el panel | No dice que la búsqueda es para otra institución. | El flujo busca cualquier institución activa. Pedir la propia, siendo ya profesor, da 409. | Confusión, no un permiso de más. | P3 | Aclarar el texto si se quiere. No quitar el enlace. | Bajo. | **Código**. **Decisión pendiente** solo si se quiere cambiar el texto. |
| API-01 | REQUIERE DECISIÓN FUNCIONAL | API | `SaludoController` `GET /api/saludo`, `permitAll` | Responde un texto fijo y no lo usa Angular. | No hay regla que lo exija ni que lo prohíba. No expone datos. | Ninguno de seguridad de datos. | P3 | Decidir si queda como prueba de vida. No borrarlo solo por estar solo. | Bajo. | **Código**. **Decisión pendiente** sobre si el endpoint se conserva. |

No hay contradicción entre las reglas confirmadas de `DECISIONS.md` y el comportamiento del backend en roles, sede responsable, historial y solicitudes. Lo que está «pendiente de definir» (categoría oficial, plazos de ingreso, notificaciones de traslado, precios) sigue sin implementarse, y eso es coherente.

---

## 5. Pendiente de verificar en uso real

- Rechazo de una solicitud de profesor.
- Cierre de sesión desde el panel y regreso sin rebote: corregidos en código; falta repetirlos en el navegador.
- Subida real de una foto con directorio local, y después el almacenamiento de producción.
- E2E de login con una institución y con varias (ya está anotado en `PROGRESS.md`).
- Profesor que también organiza otra institución: el selector de bienvenida.
- Que un id de institución o de sede ajeno no altere datos, con dos instituciones reales. El código lo impide; no se repitió la prueba manual en esta auditoría.
- Integración PostgreSQL cuando exista `DB_TEST_*`.

---

## 6. Código duplicado u obsoleto

No hay código de diagnóstico (`System.out`, TODOs de depuración) en `src/main/java`.

Duplicación real, sin recomendar un framework nuevo:

- `exigirOrganizador` está copiado en `InstitucionService`, `SedeService` y `SolicitudProfesorService`.
- La comprobación de categoría declarada está en `InstitucionService.asegurarCategoriaDeclarada` y en `SolicitudProfesorService.asegurarCategoriaDeclarada`.
- El CSS de shell, botones y formularios se repite por pantalla.

No es código muerto:

- Directorios del panel: son marcadores de módulos futuros.
- `GET /api/instituciones/{id}`: lo usa el backend y los tests; Angular usa el dashboard.
- Tablas de solicitudes, categorías y fotos: reservadas o ya usadas.

No conviene extraer capas ni partir el monolito.

---

## 7. Base de datos

Migraciones V1–V6. Entidades JPA alineadas con esas tablas. No se consultó Supabase en esta auditoría.

| Tabla | Relación relevante | Observación |
|---|---|---|
| `usuarios` | Identidad global | Sin rol. Correcto. |
| `instituciones` | Tenant | Código único sin distinguir mayúsculas. |
| `membresias` | Una por usuario e institución | Estados PENDIENTE, ACTIVA, RECHAZADA, BAJA. ACTIVA exige `fecha_aprobacion`. |
| `membresia_roles` | Única fuente de permisos | Solo ORGANIZADOR, PROFESOR, ALUMNO. `ON DELETE RESTRICT`. |
| `membresia_rol_solicitudes` | No otorgan permiso | Un pendiente por membresía y rol. Resolver exige fecha, usuario y motivo. El servicio guarda un motivo fijo. |
| `declaraciones_categoria` | Una por usuario | Declarada, no oficial. Coincide con la decisión. La categoría por institución sigue sin modelo. |
| `categorias` | Catálogo ITF | Global. |
| `sedes` | Una principal por institución | Responsable = membresía. Ver DB-01. |
| `sede_horarios` | Varios por sede | Día 1–7 e inicio anterior al fin. |
| `sede_fotografias` | Metadatos | El archivo no está en PostgreSQL. |
| `sede_responsable_historial` | Histórico | No reemplaza al responsable vigente. Sin relleno de asignaciones anteriores a V6. |
| `tokens_verificacion_email` | V2 | Sigue vigente para el correo. |

No hay tablas extra en las migraciones. No hay columnas que se puedan dar por obsoletas. El historial y las solicitudes hay que conservarlas.

---

## 8. Pruebas ejecutadas el 2026-12-02

| Suite | Resultado |
|---|---|
| `./mvnw test` en `backend` | Código de salida 0. No abre PostgreSQL. `PROGRESS.md` registró 102 unitarias en el cierre del 5.1; esta corrida no volvió a imprimir el total. |
| `npx ng build` | Correcto. |
| `npx ng test --watch=false` | 7 archivos, 31 tests, 0 fallos. |
| `./mvnw test -Pintegration` | No ejecutada. `DB_TEST_HOST` ausente. |

Huecos:

- Ningún test de frontend cubre el regreso desde el panel a la bienvenida (NAV-01). El spec de bienvenida exige el redirect con una institución, así que el rebote queda fuera de la aserción.
- El falso 403 histórico no lo atraparon los tests de entonces: faltaba el caso CORS PUT. El guardado ya distingue `ACCESO_DENEGADO`; las cargas no tienen esa aserción.
- No hay test de autorización de cada endpoint de sedes contra un id de otra institución. Hay tests de servicio para profesor ajeno y para quien no es organizador.
- Rechazo de profesor: cubierto en unidad, no en navegador.
- Fotos e integración JDBC: sin entorno.

---

## 9. Pendientes técnicos que ya estaban

- `DB_TEST_*` y `./mvnw test -Pintegration`.
- `CAMIDO_SEDE_FOTOS_DIR` en local y, después, almacenamiento persistente. No implementar Storage dentro de un arreglo de navegación.
- Verificación de email, dominio y Resend antes de publicar.
- Límite de login solo en memoria.
- Usuarios de prueba: no limpiarlos sin autorización.

---

## 10. Orden de corrección sugerido

1. **NAV-01.** Cierre de sesión alcanzable y «Volver» que no rebote. Es lo único que hoy corta un recorrido ya validado.
2. **ERR-01.** Mismo criterio de `codigo` en las pantallas que todavía tratan todo 403 como falta de permiso.
3. Dejar **DB-01** para una migración nueva solo si se quiere esa garantía en la base. No reescribir V4.
4. **DEC-01** antes de construir la pantalla del profesor. No implementarla dentro de esta corrección.
5. Validar a mano el rechazo de profesor y, cuando haya directorio, las fotos.
6. Recién después, el corte académico que se confirme en la sección 11. NAV-01 y ERR-01 no autorizan empezar alumnos, evaluaciones ni libreta.

Nada de esto pide borrar botones, roles ni tablas.

---

## 11. Checklist de alcance

Esta sección reemplaza la lectura anterior que trataba evaluaciones, exámenes y libreta como fuera del MVP. Los hallazgos NAV-01, ERR-01, DB-01 y DEC-01 no cambian.

Las líneas «fuera de alcance» de `PROGRESS.md` en los módulos 4.3, 4.4 y 5.1 limitan **ese módulo**, no el producto. El 4.3 decía que el cambio de responsable estaba fuera, y el 4.4 después lo implementó.

### 1. Implementadas y validadas

Fuente: **manual previa** en `PROGRESS.md`. Esta auditoría no las recorrió en el navegador.

- Registro, intención de incorporación y categoría declarada.
- Sesión y CSRF en los flujos ya usados.
- Alta de institución, Sede Principal y dashboard de organizador (4.1 y 4.2).
- Listado, ficha, sede secundaria, edición y Maps (4.3). Fotos: no validadas.
- Cambio de profesor responsable e historial (4.4).
- Búsqueda de institución, solicitud de profesor, aprobación y aparición en los selectores de sedes (5.1). El rechazo no está en esa validación.

### 2. Esenciales del MVP, todavía no implementadas

Salen del propósito de registrar y consultar la trayectoria académica. No hay código.

- El alumno pertenece a una sede y pide el ingreso. El profesor responsable de la sede lo acepta. El organizador no aprueba cada ingreso (`DECISIONS.md`, Alumnos).
- El profesor registra evaluaciones, exámenes y notas.
- El alumno consulta su trayectoria y su libreta.
- Ese historial se conserva si cambia el profesor responsable o la sede. La regla del 4.4 ya lo dice y aclara que se implementa cuando exista alumno-sede.

Sin modelo de notas, el MVP académico no está completo aunque las sedes y los profesores ya funcionen.

### 3. Inclusión en el MVP a confirmar

No se resuelven aquí.

- **C-01.** `DECISIONS.md` («Funcionalidades futuras», «No implementar ahora») dice en un solo ítem: «Inscripción a exámenes, cinturones, libretas y pagos». Eso mezcla el núcleo académico con los pagos. El mismo documento supone exámenes, notas y evidencias en el cierre de sede y en el cambio de responsable. Hay que decir qué parte de ese ítem sigue postergada y qué parte es el MVP.
- **C-02.** `AGENTS.md` describe Cami-Do como gestión de instituciones de artes marciales. No menciona notas, exámenes ni libreta. Falta una frase de alcance que coincida con el propósito académico, sin borrar lo ya construido de instituciones y sedes.
- **C-03.** Categoría vigente oficial por institución frente a `declaraciones_categoria`. `DECISIONS.md` lo deja pendiente de definir y, a la vez, exige conservar la categoría vigente.
- **C-04.** Traslados y cierre de sede tienen reglas confirmadas y están marcados como no implementados. No figuran en «No implementar ahora». No está dicho si el primer corte con notas los incluye o si van después.
- **C-05.** Invitaciones, colaboradores, solicitud de sede por un profesor y bajas de profesores: pendientes de módulos posteriores, no del propósito de notas. Falta decir si entran en este MVP.
- **DEC-01.** Pantalla del profesor aprobado que no organiza. Sigue abierta.
- Recuperación de contraseña y consentimiento de menores: `PROGRESS.md` los nombra como fuera de un bloque viejo. No hay regla de producto.

### 4. Postergadas de forma expresa

Texto de `DECISIONS.md`, «No implementar ahora», salvo el ítem mezclado de C-01:

- Relación con un profesor superior.
- Distribución de ingresos por derechos de examen.
- Suscripciones, límites y precios.
- Pagos y liquidaciones, en la medida en que se confirmen como la parte económica de C-01 y no como el registro de la nota.

Preparación de producción (correo real, fotos persistentes, `DB_TEST_*`) sigue pendiente y no es una funcionalidad académica.

## 12. Qué confirmar antes de seguir

1. Separar el ítem «Inscripción a exámenes, cinturones, libretas y pagos»: qué es MVP y qué queda postergado.
2. Si traslados y cierre de sede entran en el primer corte académico o después de las notas.
3. Si hace falta una pantalla para el profesor que no es organizador (DEC-01) antes de las notas.
4. El modelo de categoría oficial frente a la declaración inicial.
5. Si invitaciones, colaboradores y solicitud de sede por un profesor entran en este MVP.

NAV-01, ERR-01 y DB-01 quedan como estaban. No se corrigen hasta que se apruebe el informe. No se modifica código, base de datos, permisos ni otras funcionalidades.
