# Evidencias de pruebas — Evaluación Final

Proyecto: **EcoTrack Chem** · Grupo 07

| Capa | Comando | Herramienta |
|---|---|---|
| Backend | `mvnw test` | JUnit 5 + MockMvc + H2 en memoria: **32 / 32 aprobadas** |
| Frontend | `cd frontend && npm test` | Vitest + Angular TestBed + HttpTestingController: **28 / 28 aprobadas** |
| API manual | `postman_collection.json` | Postman, pestaña *Tests* en cada petición (34 peticiones) |

## 1. Pruebas de integración del backend

Cada prueba levanta la aplicación completa (filtro JWT, Spring Security, controladores, servicios y JPA) contra
una base H2, así que no modifica la base MySQL.

| ID | Escenario | Resultado esperado |
|---|---|---|
| CP01 | Login con credenciales correctas (correo en mayúsculas) | 200 con `access_token` y `refresh_token` |
| CP02 | Login con clave incorrecta | 401 "Correo o clave incorrectos" |
| CP03 | `GET /api/v1/insumos` sin token | 401 en JSON |
| CP04 | Token manipulado | 401 "Token invalido" |
| CP05 | `GET /api/v1/insumos` con token válido | 200 |
| CP06 | Registro con correo ya existente | 409 |
| CP07 | Registro con clave débil | 400 con `details.clave` |
| CP08 | Operador lista usuarios | 403 |
| CP09 | Operador consulta su perfil `/usuarios/me` | 200 con rol `OPERADOR_LABORATORIO` |
| CP10 | Operador elimina un insumo | 403 |
| CP11 | Administrador lista usuarios | 200 |
| CP12 | `/v3/api-docs` sin token | 200 con esquema de seguridad `bearerAuth` |
| CP13 | Insumos paginados (3 registros, tamaño 2) | Página 0 con 2 elementos y `totalPaginas = 2`; página 1 con 1 elemento y `ultima = true` |
| CP14 | Lotes filtrados por estado y residuos paginados | 200 con metadatos de paginación |
| CP15 | `tamanio=500`, `ordenarPor=clave`, `estado=INEXISTENTE` | 400 en los tres casos |
| CP16 | Insumo con código CAS repetido | 409 |
| CP17 | Insumo con CAS, nombre, pureza y stock inválidos | 400 con un mensaje por campo |
| CP18 | Lote nuevo con estado `AUDITADO` | 409 |
| CP19 | Ciclo del lote: avanzar, retroceder, auditar, editar auditado y registrarle un residuo | 200 / 409 / 200 / 409 / 409 |
| CP20 | Residuo con recogida especial sin certificado y luego con certificado | 400 y luego 201 |
| CP21 | Eliminar insumo con lotes asociados | 409 |
| CP22 | Eliminar insumo sin lotes y volver a consultarlo | 204 y luego 404 |
| CP23 | Operador registra un lote a nombre de otro usuario | 403 |
| CP24 | Administrador registra un usuario con rol y este inicia sesión | 201 y login 200 |
| CP25 | Registrar usuario sin clave o con datos inválidos | 400 con mensaje por campo |
| CP26 | Registrar usuario con correo existente | 409 |
| CP27 | Usuarios paginados con filtro por rol y búsqueda | 200 con `totalElementos = 1` |
| CP28 | Actualizar usuario sin clave | 200, cambia el rol y la clave anterior sigue funcionando |
| CP29 | Administrador intenta eliminarse o quitarse su rol | 409 |
| CP30 | Eliminar usuario con lotes y luego uno sin lotes | 409; luego 204 y 404 |
| CP31 | Operador intenta registrar o eliminar usuarios | 403 |
| — | `contextLoads` | Contexto de Spring sin errores |

```
[        32 tests found           ]
[        32 tests successful      ]
[         0 tests failed          ]
```

## 2. Pruebas unitarias del frontend

| Archivo | Qué comprueba | Pruebas |
|---|---|---|
| `services/auth.service.spec.ts` | Login guarda el JWT en la cookie y lee correo, nombre y rol; rechaza tokens vencidos o mal formados; cerrar sesión borra todo | 5 |
| `guards/auth.guard.spec.ts` | `authGuard` redirige al login con `returnUrl`; `invitadoGuard` envía al panel; `rolGuard` bloquea al operador | 5 |
| `interceptors/interceptores.spec.ts` | Se envía `Authorization: Bearer` a la API y no a `/auth`; un 401 cierra sesión; un 403 no | 4 |
| `services/crud.service.spec.ts` | `listarPaginado` envía página, tamaño, orden, búsqueda y filtro; omite los vacíos | 2 |
| `services/usuario.service.spec.ts` | Paginado filtrado por rol; POST, PUT y DELETE de usuarios; perfil `/me` | 3 |
| `components/shared/paginacion/paginacion.spec.ts` | Rango "11–20 de 25", páginas con puntos suspensivos y botón siguiente | 3 |
| `utils/validadores.spec.ts` | Validadores de formularios, incluido `claveSegura` | 5 |
| `app.spec.ts` | La aplicación se crea | 1 |

```
 Test Files  8 passed (8)
      Tests  28 passed (28)
```

## 3. Colección Postman

`postman_collection.json` cubre login, 401 sin token, 401 con clave incorrecta, perfil `/me`, CRUD y listados
paginados de los cuatro módulos, paginación inválida (400), CAS duplicado (409), correo duplicado (409), lote
nuevo auditado (409) y recogida especial sin certificado (400). El login guarda el token en la variable
`access_token` y las peticiones protegidas lo usan como *Bearer Token*. Para correrla: **Run collection**.

## 4. Documentación de la API

Con el backend levantado: `/swagger-ui.html`. Cada endpoint indica su descripción, parámetros, esquemas de
entrada y salida y códigos de respuesta (200/201/204/400/401/403/404/409). El botón **Authorize** recibe el
`access_token` y lo recuerda al recargar la página.
