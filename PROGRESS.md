# PROGRESS.md — Cami-Do

Última actualización: 2026-12-02 (módulo 5.2, panel institucional del profesor)

## Alcance a esta fecha

### Implementado

- Cuenta, intención de incorporación y categoría declarada.
- Sesión, CSRF y logout.
- Institución, Sede Principal, sedes secundarias, ficha, edición, Maps y cambio de responsable.
- Solicitud, aprobación y rechazo de profesor. El profesor aprobado no queda a cargo de una sede.
- Panel del profesor: instituciones con rol PROFESOR activo y sedes donde es responsable. Sin alumnos, categorías oficiales ni exámenes.

### Validado a mano

- Registro y verificación de correo (2026-11-23), con la limitación posterior de `onboarding@resend.dev`.
- Módulos 4.1, 4.2, lo principal de 4.3, 4.4 y 5.1, según la auditoría. Las fotos de sede no.
- NAV-01 y ERR-01 quedaron corregidos en código y cubiertos por pruebas automáticas. Falta recorrerlos en el navegador.

### Definido y todavía no desarrollado

El circuito del MVP académico de `DECISIONS.md`, salvo el panel del profesor ya implementado: alumnos por sede, reconocimiento de categoría, exámenes, inscripciones, notas, ascensos, libreta, notificaciones internas y corrección de notas.

### Futuro

Traslados, cierre de sedes, jerarquía de profesores, liquidaciones, suscripciones y pagos. Las reglas ya cerradas de traslados y de cierre siguen vigentes y no están construidas.

## Tecnologías configuradas

- Backend: Java 21, Spring Boot 4.1.2, Maven.
- Persistencia: Spring Data JPA + Hibernate (`ddl-auto=none`).
- Flyway + PostgreSQL (Supabase Session Pooler).
- Datasource vía `DB_*` (archivo local `.env` gitignored).
- Frontend: Angular 22 + TypeScript + CSS tradicional (`camido-frontend`).
- Correo: Resend (`EMAIL_PROVIDER=resend`) + `spring-boot-starter-restclient`.

## Módulo completado: Registro y verificación de correo

**Estado:** implementado, probado y validado de extremo a extremo (2026-11-23).

Flujo manual comprobado:

1. Registro exitoso vía `POST /api/usuarios/registro` (HTTP 201, solo UUID).
2. Persistencia correcta del usuario en PostgreSQL (Supabase): `ACTIVO`, `email_verificado=false` al alta.
3. Generación de token seguro (en claro solo en el correo; en BD únicamente hash SHA-256).
4. Envío y recepción del correo con Resend (desde `onboarding@resend.dev` en desarrollo).
5. Apertura del enlace desde el cliente de correo hacia Angular (`/verificar-email`).
6. Verificación exitosa Angular ↔ Spring Boot → UI «Correo verificado» y `email_verificado=true` en PostgreSQL.
7. Reapertura del mismo enlace → UI «Inválido o vencido» (token de un solo uso; queda con `usado_en`).

Verificaciones de calidad asociadas al módulo:

| Verificación | Resultado |
|---|---|
| Backend Java 21 + Spring Boot 4.1.2 | Arranque y endpoints OK |
| Frontend Angular 22 | `ng serve` + ruta `/verificar-email` OK |
| Flyway V1 y V2 | Aplicadas (`success=true`); schema en versión 2 |
| Build Angular development | OK |
| Build Angular production | OK (`apiBaseUrl=/api`, sin localhost) |
| Pruebas frontend (Vitest) | **5/5** OK en ese momento (`verificar-email.spec.ts`). Luego subió a 17 con login y registro. |
| Pruebas backend relevantes | Registro + verificación (unitarias/controller) e integración PostgreSQL OK |

## Verificado (infra / esquema)

- Conexión a Supabase Session Pooler / DB `postgres`: OK.
- `flyway_schema_history`: V1 `create core tables` y V2 tokens de verificación de email, ambas con `success=true`.
- Tablas en `public` (entre otras): `usuarios`, `instituciones`, `membresias`, `membresia_roles`, `membresia_rol_solicitudes`, `categorias`, `tokens_verificacion_email` (+ `flyway_schema_history`).
- Categorías ITF: **19** (incluye «Azul punta rojo» y «Rojo punta negro»).
- Solicitudes: columnas `resuelto_por_usuario_id`, `motivo_decision` presentes.
- Instituciones: índice `uq_instituciones_codigo_lower` (`LOWER(codigo)`).

## Nota histórica

- Un arranque de validación falló solo por **puerto 8080 ocupado**; Flyway ya había validado bien antes de ese error.
- El arranque tras Resend falló primero por credenciales DB y luego por falta de `RestClient.Builder`; se resolvió con `spring-boot-starter-restclient` (sin beans manuales).

## SPEC.md

- No encontrado.

## Entidades JPA

| Entidad | Estado |
|---|---|
| `Usuario` (`com.camido.backend.usuario`) | Alineada con V1; `fechaRegistro` con `@CreationTimestamp`; `UsuarioEstado` = ACTIVO/INACTIVO/SUSPENDIDO. Compilación OK. |
| `UsuarioRepository` | `JpaRepository<Usuario, UUID>`; búsquedas por email case-insensitive; marcado de email verificado. |
| `TokenVerificacionEmail` + repositorio | Alineados con V2; hash, vigencia, usado/invalidado. |
| Controllers / services | `RegistroUsuarioController` / `RegistroUsuarioService`; `VerificacionEmailController` / `VerificacionEmailService`. |

## Seguridad (parcial)

| Ítem | Estado |
|---|---|
| `spring-boot-starter-security` | Sesión HTTP + CSRF + BCrypt. Sin JWT. |
| Bean `PasswordEncoder` (`BCryptPasswordEncoder`) | En `PasswordEncoderConfig`. |
| Verificación de email | Token de un solo uso; sin loguear token ni secretos. |
| Login / sesión | Implementado y probado en automático. E2E en navegador **pendiente**. |

## Registro (detalle histórico)

| Ítem | Estado |
|---|---|
| `spring-boot-starter-validation` | Agregado. |
| `RegistroUsuarioRequest` | Password: mínimo 8 caracteres y máximo 72 bytes UTF-8. JSON de entrada deserializa `password`; la salida no lo incluye. |
| `RegistroUsuarioService` | Cuenta nueva: `ACTIVO` y `emailVerificado=false` (decisión en `AGENTS.md`). Hash BCrypt. Duplicados → 409. |
| `RegistroUsuarioController` | `POST /api/usuarios/registro`: 201 (UUID), 409, 400. Sin exponer hash ni detalles de PostgreSQL. |
| Pruebas | `RegistroUsuarioServiceTest` y `RegistroUsuarioControllerTest` OK (2026-11-23). |
| Registro E2E temprano | 2026-11-23: alta con email sintético de ejemplo; 409 al reintentar; 400 con datos inválidos. Usuario sintético no eliminado aún. |

## Verificación de email (backend — detalle)

| Ítem | Estado |
|---|---|
| Diseño | Token SHA-256, un pendiente por usuario, 24 h. |
| Flujo | Emisión tras registro; verificar/reenviar. UPDATE atómico + `emailVerificado` en la misma `@Transactional`. Envío **después del commit**. |
| Reenvío | Lock pesimista; límites 1/2 min y 5/h; respuesta genérica. |
| Correo | `NoEmailSender` solo fuera de prod; `ResendEmailSender` si `EMAIL_PROVIDER=resend`. |
| CORS | `http://localhost:4200` con credenciales; headers `Content-Type`, `Accept`, `X-XSRF-TOKEN`. Sin origen `*`. |
| Pruebas | Unitarias + `VerificacionEmailIntegrationTest` OK (2026-11-23). |

## Frontend Angular (`camido-frontend`)

| Ítem | Estado |
|---|---|
| Estructura | Standalone; `features/auth` (verificación, login, registro, bienvenida). |
| Entornos | Dev y prod usan `/api`. En desarrollo `ng serve` proxea `/api` a `localhost:8080` para que la cookie de sesión sea del mismo sitio. |
| UI verificación | Estados: verificando / ok / inválido / ausente / errorRed. Token fuera de la URL tras procesar. |
| Login UI | `/login` (Reactive Forms) y `/bienvenida` protegida con guard. `AuthService` + `withCredentials`. Sin secretos en storage. |
| Strict | TypeScript `strict` + `strictTemplates`. |
| Registro UI | `/registro` con Reactive Forms, catálogo ITF desde `GET /api/categorias` y enlace desde login. |
| Pruebas | Vitest **17/17** OK (5 verificación + 6 login/sesión/guard + 6 registro). |
| Builds | Development y production OK tras el registro web. |
| Git | Configurado y publicado (ver sección siguiente). |

## Git y GitHub (2026-11-23)

| Ítem | Estado |
|---|---|
| Estrategia | Repositorios **independientes** (backend y frontend). |
| Backend remoto | `https://github.com/emmanuelalbe/camido-backend.git` |
| Frontend remoto | `https://github.com/emmanuelalbe/camido-frontend.git` |
| Rama | `main` en ambos, con seguimiento a `origin/main`. |
| Commit inicial backend | `chore: initial backend baseline` (publicado). |
| Commit inicial frontend | `chore: initial frontend baseline` (publicado). |
| Seguridad | `.env` / secretos excluidos; `target/`, `node_modules/`, `dist/`, `.angular/`, `.cursor/` ignorados; `.env.example` solo con placeholders. Sin `push --force`. |

## Login y sesión (2026-11-23)

**Implementado y probado automáticamente. No validado E2E en el navegador.**

| Ítem | Estado |
|---|---|
| Estrategia | Sesión de servidor (`JSESSIONID` HttpOnly, `SameSite=Lax`). `Secure` solo en perfil `prod`. CSRF con cookie `XSRF-TOKEN` (no HttpOnly) y header `X-XSRF-TOKEN`. |
| Endpoints | `GET /api/auth/csrf`, `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout`. |
| Reglas | Email normalizado. Un mismo mensaje si no existe, contraseña incorrecta, email no verificado o cuenta no activa. Límite en memoria: 5 fallos / 15 min por IP+email (una sola instancia). |
| Públicos | Registro, verificación, reenvío, saludo, login y `GET /api/categorias`. El resto de `/api/**` exige sesión. |
| Sesión | `changeSessionId` al autenticar. Logout invalida la sesión. No hay tabla nueva ni cambios a V1/V2. |
| Pruebas backend | `AuthServiceTest` + `AuthControllerTest` OK (login, rechazo genérico, 401 sin sesión, logout, CSRF 403, límite 429). Registro y verificación de controllers/servicios sin regresión. |
| E2E navegador | **Pendiente.** Hace falta autorización para usar o crear una cuenta de prueba. |

## Registro web y categoría declarada (2026-11-23)

**Implementado y probado automáticamente. E2E con correo real pendiente de autorización.**

| Ítem | Estado |
|---|---|
| Pantalla | `/registro` pide el recorrido inicial. Alumno y profesor deben elegir cinturón. Organizador puede omitirlo. La intención no se guarda como rol. |
| Backend | Se reutiliza `POST /api/usuarios/registro`. `intencion` es obligatoria y no se persiste. `categoriaId` es obligatorio para ALUMNO y PROFESOR, opcional para ORGANIZADOR. Si viene, tiene que existir y estar activa. Ver `DECISIONS.md`. |
| Catálogo | `GET /api/categorias` público: id, código, nombre y orden. Solo categorías activas. |
| Persistencia | Flyway **V3** aplicada en Supabase (`declaraciones_categoria`): una declaración por usuario, estado fijo `DECLARADA`, FK a `usuarios` y `categorias`. No es grado oficial ni membresía. V1 y V2 no se modificaron. Schema en versión 3. |
| Transacción | Usuario y declaración se guardan en la misma transacción. El correo se intenta después del commit, como antes. |
| Pruebas backend | Registro, categoría inválida sin alta, fallo de declaración sin commit, login/CSRF y verificación sin regresión. |
| Pruebas frontend | Formulario, catálogo, coincidencia de contraseñas, fecha, alta, duplicado, conexión y doble envío. |
| E2E navegador | **Pendiente.** No se creó una cuenta nueva ni se envió correo. `onboarding@resend.dev` solo entrega a destinatarios autorizados. |
| Menores | El registro no bloquea por edad. Falta definir consentimiento y representación antes de uso real con menores. |

## Pausa local de la verificación de email (2026-11-24)

**Excepción temporal. No está reactivada ni probada de extremo a extremo.**

| Ítem | Estado |
|---|---|
| Valor por defecto | `camido.verificacion-email.obligatoria=true`. El login sigue exigiendo correo verificado y el alta intenta enviar el enlace. |
| Pausa | Solo con perfil Spring `local` y `CAMIDO_VERIFICACION_EMAIL_OBLIGATORIA=false`. Cuenta `ACTIVA` + contraseña correcta entra con `email_verificado=false`. No se envía correo ni se modifican usuarios o tokens existentes. |
| Arranque | Si la pausa se pide sin perfil `local`, o con `prod` / `production`, el backend no arranca. |
| Proveedor | Resend no se modificó. Sigue seleccionándose con `EMAIL_PROVIDER=resend`. |
| Datos | No se crearon usuarios ni se enviaron correos reales en esta etapa. |
| Pruebas | Modo obligatorio y modo pausado cubiertos en `AuthServiceTest`, `VerificacionEmailServiceTest` y `VerificacionEmailStartupValidatorTest`. |

## Módulo 4.1: creación de instituciones + Sede Principal (2026-11-28)

**Estado:** implementado y validado (pruebas automáticas y uso manual del alta y de la Sede Principal).

| Ítem | Estado |
|---|---|
| Decisiones | Consolidadas en `DECISIONS.md` (roles, sedes, alumnos, traslados, cierre, futuros). |
| Flyway | **V4** `create_sedes` aplicada en Supabase. Schema en versión **4**. V1–V3 no se modificaron. |
| Reutilizado | Tablas `instituciones`, `membresias`, `membresia_roles`; sesión/`UsuarioPrincipal`; CSRF; `declaraciones_categoria` + `GET /api/categorias`. |
| Nuevo | Entidades/repos `Institucion`, `Membresia`, `Sede`; `POST/GET /api/instituciones`; generación de código único; transacción única de alta. |
| Reglas de alta | Fundador desde sesión; roles ORGANIZADOR+PROFESOR; una Sede Principal; profesor responsable = membresía con PROFESOR; categoría declarada obligatoria (sin sobrescribir). |
| Frontend | `/instituciones/nueva` y `/instituciones/:id` (protegidas); enlace desde `/bienvenida`; anti doble envío; mensaje 422 `CATEGORIA_REQUERIDA`. |
| Pruebas backend | `InstitucionServiceTest`, `InstitucionControllerTest`, `CodigoInstitucionGeneratorTest`, `InstitucionIntegrationTest` + suite existente. `mvn test` OK. |
| Pruebas frontend | Vitest **21/21** OK (incluye 3 de crear institución). |
| No implementado (a propósito) | Traslados, cierre de sedes, sedes adicionales, colaboradores, suscripciones, jerarquías. |

## Módulo 4.2: dashboard institucional (2026-11-28)

**Estado:** implementado y validado (pruebas automáticas y uso manual del panel, conteos y acceso a Sede Principal).

| Ítem | Estado |
|---|---|
| Endpoint | `GET /api/instituciones/{id}/dashboard` — solo membresía `ACTIVA` + rol ORGANIZADOR. |
| Sede (4.2) | Detalle mínimo de sede; en 4.3 pasó al mismo contrato ampliado en `SedeController`. |
| Conteos | Sedes `ACTIVA`; usuarios distintos con rol PROFESOR/ALUMNO en membresías `ACTIVA` (`COUNT DISTINCT`). |
| Migraciones | Ninguna. El modelo V1–V4 alcanza. |
| Frontend | `/instituciones/:id` ampliado a panel; `/instituciones/:institucionId/sedes/:sedeId` mínimo; accesos futuros visibles sin enlaces rotos. |
| Seguridad | Identidad desde sesión; 401 sin sesión; 403 sin ORGANIZADOR; 404 sin membresía/institución. |
| Pruebas backend 4.2 | `InstitucionDashboardServiceTest` (4), controller (+4), `InstitucionDashboardIntegrationTest` (6) OK. |
| Pruebas frontend | Vitest **24/24** OK (incluye 3 del dashboard). |
| Limitación | No hay asignación alumno↔sede en el esquema; alumnos = membresías activas con rol ALUMNO (hoy suele ser 0). |
| Infra | `hikari.maximum-pool-size=5` para no saturar el Session Pooler (pool_size 15). |

## Corrección: navegación post-login (2026-11-28)

**Causa comprobada:** el login iba a `/bienvenida`, que solo ofrecía «Crear institución». No existía API ni UI para recuperar instituciones organizadas. El dashboard por URL directa ya funcionaba.

| Ítem | Estado |
|---|---|
| Endpoint nuevo | `GET /api/instituciones/mias` — membresía `ACTIVA` + rol ORGANIZADOR + institución `ACTIVA`, desde la sesión. |
| Frontend | `/bienvenida` consulta `mias`: 0 → crear; 1 → redirect al dashboard; N → selector; error de red ≠ lista vacía. |
| Limpieza | Se eliminó instrumentación temporal de debug (fetch ingest / debugLog). |
| Pruebas | Backend listado (unit + controller + integración). Frontend: 4 specs de bienvenida. Vitest **28/28**. |

## Limpieza controlada y validación 4.2 (2026-11-28)

**Estado de esa fecha:** limpieza del 4.2. El 4.3 se implementó después (ver sección siguiente).

| Ítem | Estado |
|---|---|
| Debug temporal | Ya no quedaba instrumentación en main; confirmado ausente. |
| Código muerto removido | `SedeRepository.countByInstitucion_IdAndEsPrincipalTrue`; `InstitucionService.obtener` del frontend (sin callers); signal `errorAcceso` no usado en template. |
| Conservado | `GET /api/instituciones/{id}` backend (detalle con roles/sede; usado en tests/integración); handlers de excepción por módulo; todas las pruebas de regresión. |
| BD / Flyway | Sin cambios. Schema v4. Nada destructivo. Sin tablas/columnas obsoletas a eliminar. |
| Excepciones | Sin reorganización; advice global queda como mejora futura documentada. |
| Suites | Backend **88** tests, 0 fallos. Frontend Vitest **28/28**. |

## Módulo 4.3: administración de sedes (2026-11-28)

**Estado:** funcionalidades principales implementadas y comprobadas a mano (listado, ficha, creación de sede secundaria, edición de nombre/dirección/localidad/horarios, enlace a Google Maps, profesor responsable visible). Fotos siguen deshabilitadas sin `CAMIDO_SEDE_FOTOS_DIR`.

| Ítem | Detalle |
|---|---|
| Flyway **V5** | `sedes.direccion`, `sedes.localidad`; tablas `sede_horarios`, `sede_fotografias`. |
| Backend | `SedeService`, `SedeController`, `SedeFotoAlmacenamiento` (disco local opcional). |
| API | Listado, detalle, crear secundaria, PUT datos admin + horarios, multipart fotos, descarga autorizada. |
| Frontend | `/instituciones/:id/sedes`, `.../sedes/nueva`, ficha ampliada con edición, Maps, galería. |
| Fotografías | Subida **deshabilitada** hasta `CAMIDO_SEDE_FOTOS_DIR` o Supabase Storage (UI informa). |
| Fuera de alcance | Cambio de responsable, solicitudes por profesor, colaboradores, cierre de sedes, límites por suscripción. |
| Edición | No toca `estado`, `es_principal`, institución ni profesor responsable. |
| Pruebas | `./mvnw test` no usa Supabase (ver aislamiento). Frontend Vitest **31/31** tras el enlace de Maps. Integración JDBC pendiente de `DB_TEST_*`. |

### Correcciones del 4.3 comprobadas (2026-11-28)

| Corrección | Causa |
|---|---|
| Tipado en `detalle-sede.ts` | `FormArray` sin genérico: `getRawValue().horarios` era `unknown[]` (`TS18046`). Quedó `FormArray<HorarioFormGroup>`. `ng build` OK. |
| Falso 403 en profesores disponibles | `SELECT DISTINCT` + `ORDER BY` de otra tabla era SQL inválido. La excepción iba a `/error` y `denyAll` la devolvía como 403 vacío. Consulta con `MEMBER OF`. `/error` autenticado para no enmascarar 500. |
| Mensajes y navegación de sedes | «Nueva sede» y el guardado mostraban falta de permiso ante cualquier 403. El texto de organizador solo si el cuerpo trae `codigo: ACCESO_DENEGADO`. 404 y 5xx tienen mensaje propio. |
| CORS en desarrollo | Solo `GET`/`POST`/`OPTIONS`. El proxy reenvía `Origin: http://localhost:4200` y el `PUT` respondía `Invalid CORS request`. Ahora también `PUT` y `DELETE`. CSRF y el origen único no cambiaron. Comprobado: el PUT entra al controller y guarda (incluidos 2 horarios). |
| Enlace Google Maps | URL `https://www.google.com/maps/search/?api=1&query=` con `encodeURIComponent`. Sin dirección ni localidad no hay enlace. Se quitó `noreferrer` (rompía el esquema `api=1`); queda `noopener`. |

### Pruebas automatizadas y base de datos (aislamiento — 2026-11-28)

| Ítem | Estado |
|---|---|
| `./mvnw test` | Excluye `*IntegrationTest` y `BackendApplicationTests`. No conecta a Supabase aunque existan `DB_*`. |
| `./mvnw test -Pintegration` | Solo pruebas de integración; perfil `integration-test` + `DB_TEST_*`; Flyway migra **solo** esa base. |
| Bloqueo | Sin `DB_TEST_*` o con mismo host/`DB_NAME` que `DB_*` → fallo explícito en `@BeforeAll` (`TestDatabaseEnvironment`). |
| Limpieza | `IntegrationTestDbCleanup` borra `sede_fotografias` / `sede_horarios` antes de `sedes`. |
| Arranque app | `./mvnw spring-boot:run` sigue usando `application.properties` y `DB_*` sin cambios. |
| Configurar | Crear base PostgreSQL dedicada (p. ej. local `camido_test` o proyecto Supabase distinto) y definir `DB_TEST_*` en `.env` local (no versionar). |
| Verificado | `./mvnw test` → **85** tests, 0 fallos, sin Hikari/Flyway. `./mvnw test -Pintegration` sin `DB_TEST_*` → **BUILD FAILURE** con mensaje explícito (4 clases). |

## Pendientes

- [ ] Reactivar la verificación de email (`CAMIDO_VERIFICACION_EMAIL_OBLIGATORIA=true`) antes de publicar Cami-Do.
- [ ] Confirmar en un arranque real que el backend rechaza la pausa fuera del perfil `local` y también con `prod`.
- [ ] Prueba E2E real de registro, verificación de correo y login.
- [ ] Disponer de un dominio propio y verificarlo en Resend antes de ese E2E con destinatarios reales.
- [ ] Configurar `RESEND_FROM` con el dominio verificado y `EMAIL_PROVIDER=resend` en producción.
- [ ] Comprobar que los correos llegan a distintos destinatarios.
- [ ] Verificar que no se exponen claves ni tokens.
- [x] Uso manual del 4.1 (alta de institución y Sede Principal).
- [x] Uso manual del 4.2 (dashboard y acceso a Sede Principal).
- [x] Uso manual del 4.3 (listado, ficha, sede secundaria, edición y Maps). Fotos: pendiente de `CAMIDO_SEDE_FOTOS_DIR`.
- [x] Uso manual del 4.4 (cambio de profesor responsable e historial).
- [x] Uso manual del 5.1 (búsqueda de institución, solicitud de profesor, aprobación y aparición en los selectores de sedes).
- [ ] E2E navegador: login → redirect automático al dashboard (1 institución) y selector (varias).
- [ ] Configurar `CAMIDO_SEDE_FOTOS_DIR` solo en **desarrollo local** para probar subida de fotografías (producción: Supabase Storage, pendiente).
- [ ] Crear base `DB_TEST_*` y ejecutar `./mvnw test -Pintegration` antes de confiar en regresión JDBC.

1. E2E de registro + verificación + login con una cuenta y un destinatario autorizados.
2. Flyway: V1–V6 aplicadas en el entorno de desarrollo usado en la validación manual.
3. Revisar y limpiar usuarios de prueba, **previa autorización**.
4. **Módulos 4.4 y 5.1** validados manualmente. El 5.2 está implementado; falta la comprobación manual del panel.

## Módulo 4.4: cambio de profesor responsable (2026-11-28)

**Estado:** implementado y validado manualmente (cambio de profesor responsable e historial en la ficha).

| Ítem | Detalle |
|---|---|
| Flyway **V6** | `sede_responsable_historial`. No rellena responsables anteriores. Vigente sigue en `sedes.profesor_responsable_membresia_id`. |
| API | `PUT .../sedes/{sedeId}/profesor-responsable`. `GET .../responsables-historial`. Misma autorización ORGANIZADOR. |
| Concurrencia | `PESSIMISTIC_WRITE` sobre la fila de la sede en la misma transacción que el historial. |
| Mismo profesor | No inserta historial. |
| Frontend | Acción en la ficha, selector reutilizando profesores disponibles, confirmación e historial. Permiso solo si `codigo` es `ACCESO_DENEGADO`. |
| Fuera de alcance | Alumnos, traslados, colaboradores, bajas de profesores. |
| Pruebas | `./mvnw test`: **92** unitarias en su momento. Integración `DB_TEST_*` no ejecutada. |

## Módulo 5.1: solicitud y aprobación de profesores (2026-11-28)

**Estado:** implementado y validado manualmente (búsqueda, solicitud, aprobación del organizador y profesor disponible en los selectores de sedes). No hay migración nueva.

| Ítem | Detalle |
|---|---|
| Reutilizado | `membresias`, `membresia_roles`, `membresia_rol_solicitudes`, `declaraciones_categoria`. |
| API | `GET /api/instituciones/buscar`. `POST/GET .../solicitudes-profesor`. `GET .../mia`. `POST .../{id}/aprobar` y `.../rechazar`. |
| Permisos | La solicitud pendiente no inserta `PROFESOR`. Solo un ORGANIZADOR activo aprueba o rechaza. |
| Alumno existente | Se conserva el rol `ALUMNO`. `PROFESOR` se agrega al aprobar. |
| 4.4 | El aprobado queda `ACTIVA` + `PROFESOR` y entra al selector. No se le asigna sede. |
| Concurrencia | Índice único de pendiente + `PESSIMISTIC_WRITE` al resolver. |
| Frontend | `/profesor/solicitar` y sección en el panel. Confirmación antes de aprobar o rechazar. |
| Pruebas | `./mvnw test`: **102** unitarias, 0 fallos, sin Supabase. `npx ng build` correcto. `npx ng test --watch=false`: **31**. Integración `DB_TEST_*` pendiente. |
| Fuera de alcance | Invitaciones, colaboradores, solicitudes de sede, alumnos, traslados, evaluaciones, pagos. |

## Módulo 5.2: panel institucional del profesor (2026-12-02)

**Estado:** implementado. Falta la comprobación manual en el navegador. No hay migración nueva.

| Ítem | Detalle |
|---|---|
| Reutilizado | `membresias` con rol `PROFESOR` y estado `ACTIVA`, `sedes.profesor_responsable_membresia_id`, `declaraciones_categoria`. `GET /api/instituciones/mias` sigue listando solo lo que el usuario organiza. |
| API | `GET /api/instituciones/como-profesor`. `GET /api/instituciones/{id}/panel-profesor`. `GET /api/instituciones/{id}/panel-profesor/sedes/{sedeId}`. |
| Permisos | Sesión, membresía `ACTIVA` y rol `PROFESOR` de esa institución. Sin sede: lista vacía. Otra institución o sede ajena: 404. Sin rol: 403 `ACCESO_DENEGADO`. Ser profesor no administra solicitudes ni cambia responsables. |
| Navegación | `/bienvenida` muestra las instituciones de profesor sin redirigir solo por ese rol. Un organizador con una institución sigue entrando a su dashboard. «Volver» usa `permanecer`. El dashboard ofrece «Panel de profesor» si la misma persona también lo es en esa institución. |
| Frontend | `/profesor/instituciones/:institucionId` y `.../sedes/:sedeId`. Categoría rotulada como declarada. Sin botones de alumnos, evaluaciones ni colaboradores. |
| Pruebas automáticas | `./mvnw test`: **113** unitarias, 0 fallos, sin PostgreSQL. Incluye `ProfesorPanelServiceTest` (9) y `ProfesorPanelControllerTest` (2): acceso, sede vacía, una y varias sedes, institución ajena, sin rol, membresía no activa, organizador+profesor, cambio de responsable y que `/como-profesor` no se interpreta como id. `npx ng build` correcto. `npx ng test --watch=false`: 12 archivos, **46** pruebas, 0 fallos. |
| Integración | `./mvnw test -Pintegration` no se ejecutó: no hay `DB_TEST_*` aislada. No se usó Supabase de desarrollo. |
| No desarrollado | Alumnos, alumnos en espera, categorías pendientes u oficiales, evaluaciones, eventos, exámenes, profesores colaboradores. |
5. Consentimiento de menores, recuperación de contraseña e incorporación de profesores/alumnos: fuera de este bloque.
6. El límite de login es en memoria: no se comparte entre varias instancias.
7. Pendiente de revisión: posibles usuarios sintéticos históricos de pruebas anteriores (no tocados en 4.1/4.2).
8. `VerificacionEmailIntegrationTest` puede fallar por `EMAXCONNSESSION` del Session Pooler si hay muchas conexiones concurrentes; no es regresión del 4.2.
