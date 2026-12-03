# EcoTrack Chem

Proyecto Integrador — Sistema de trazabilidad química y gestión de residuos para pymes industriales.
Aporta al **ODS 9** (Industria, Innovación e Infraestructura).

* **Backend:** Spring Boot 4.1, Spring Data JPA, MySQL 8, Spring Security con JWT y Swagger/OpenAPI (esta carpeta).
* **Frontend:** Angular 22 + Bootstrap 5 (carpeta [`frontend/`](frontend/README.md)).
* **Despliegue:** contenedores Docker (MySQL + API + Nginx). Guía en [`docs/DESPLIEGUE.md`](docs/DESPLIEGUE.md).

## Evaluación Final — cumplimiento de requerimientos

| Requerimiento | Implementación |
|---|---|
| Backend en Spring Boot | API REST por capas: `api`, `service`, `repository`, `model`, `dto`, `mapper`, `config`, `components`, `handler` |
| Frontend en Angular | Componentes standalone, signals, formularios reactivos, lazy loading por módulo |
| Integración completa | Todas las pantallas consumen la API real; servicios tipados sobre `CrudService` |
| Autenticación JWT | `POST /auth/authenticate`; el token lleva `rol`, `nombre` e `id`; filtro `JwtAuthFilter` en cada petición |
| Endpoints protegidos | `authInterceptor` agrega `Authorization: Bearer <token>`; `SecurityConfig` restringe por rol |
| CRUD en todos los módulos | Insumos, Lotes, Residuos y **Usuarios** (registro, edición, eliminación y consulta) |
| Validaciones de negocio | Bean Validation en los DTO y reglas en los servicios (tabla de abajo) |
| Manejo de errores | `GlobalExceptionHandler` y `RestSecurityErrorHandler` responden JSON uniforme; Angular muestra toasts y errores por campo |
| Paginación | `GET /api/v1/{insumos,lotes,residuos,usuarios}/paginado` con búsqueda, filtro y orden en el servidor |
| Swagger/OpenAPI | `/swagger-ui.html` y `/v3/api-docs` con esquema `bearerAuth` |
| Buenas prácticas | DTO por entidad, mappers, excepciones propias, configuración por variables de entorno, pruebas automatizadas |
| Aplicación desplegada | `Dockerfile` de la API, `frontend/Dockerfile` con Nginx, `docker-compose.yml` y `render.yaml` |
| Trabajo colaborativo en Git | Ramas por funcionalidad (`feature/*`) integradas a `main` mediante pull requests |

## Ejecución local

Requisitos: JDK 25, MySQL 8 en `localhost:3306` y Node.js 22+.

```bash
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

La conexión se configura con variables de entorno (los valores por defecto sirven para desarrollo):

| Variable | Por defecto | Uso |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/db_ecotrackchem?createDatabaseIfNotExist=true&serverTimezone=UTC` | URL JDBC |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `cope` | Credenciales de MySQL |
| `JWT_SECRET` | clave de desarrollo | Firma HS256 (mínimo 32 caracteres) |
| `CORS_ORIGINS` | `http://localhost:4200,http://127.0.0.1:4200` | Orígenes permitidos separados por coma |
| `DATOS_DEMO` | `true` | Carga datos de demostración si no hay lotes registrados |
| `PORT` | `8080` | Puerto HTTP |

Cuentas creadas al arrancar:

| Correo | Clave | Rol |
|---|---|---|
| `admin@ecotrackchem.com` | `password123` | ADMINISTRADOR |
| `operador@ecotrackchem.com` | `operador123` | OPERADOR_LABORATORIO (con `DATOS_DEMO=true`) |
| `auditor@ecotrackchem.com` | `auditor123` | AUDITOR_AMBIENTAL (con `DATOS_DEMO=true`) |

Documentación interactiva: <http://localhost:8080/swagger-ui.html>. Ejecutar `POST /auth/authenticate`,
copiar el `access_token`, pulsar **Authorize** y pegarlo.

El frontend se levanta con `npm install` y `npm start` dentro de `frontend/` (ver su README).

## Endpoints

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/auth/register` | Público. Crea un `OPERADOR_LABORATORIO` (201) |
| POST | `/auth/authenticate` | Público. Devuelve el JWT |
| GET | `/api/v1/usuarios/me` | Cualquier usuario autenticado |
| GET, POST, PUT, DELETE | `/api/v1/usuarios/**` | Solo `ADMINISTRADOR` |
| GET | `/api/v1/{recurso}` | Autenticado. Lista completa (combos y panel) |
| GET | `/api/v1/{recurso}/paginado` | Autenticado. Lista paginada |
| GET | `/api/v1/{recurso}/{id}` | Autenticado |
| POST / PUT | `/api/v1/{recurso}` | Autenticado (201 / 200) |
| DELETE | `/api/v1/{recurso}/{id}` | Solo `ADMINISTRADOR` (204) |

`{recurso}` = `insumos`, `lotes` o `residuos`.

### Paginación

`GET /api/v1/lotes/paginado?pagina=0&tamanio=10&ordenarPor=fechaFabricacion&direccion=desc&buscar=LOT&estado=EN_PROCESO`

| Parámetro | Por defecto | Notas |
|---|---|---|
| `pagina` | 0 | Empieza en 0 |
| `tamanio` | 10 | Entre 1 y 50 |
| `ordenarPor` | depende del recurso | Solo campos permitidos (si no, 400) |
| `direccion` | `asc` | `asc` o `desc` |
| `buscar` | vacío | Insumos: nombre o CAS · Lotes: código, insumo o responsable · Residuos: tipo o código de lote · Usuarios: nombre o correo |
| filtro | — | `nivelPeligrosidad` (insumos), `estado` (lotes), `disposicionFinal` (residuos), `rol` (usuarios) |

Respuesta:

```json
{ "contenido": [ ... ], "pagina": 0, "tamanio": 10, "totalElementos": 23,
  "totalPaginas": 3, "primera": true, "ultima": false }
```

## Reglas de negocio

| Módulo | Regla | Respuesta |
|---|---|---|
| Insumos | El código CAS no se repite | 409 |
| Insumos | No se elimina un insumo usado en lotes | 409 |
| Lotes | El código de lote no se repite (se guarda en mayúsculas) | 409 |
| Lotes | Un lote nuevo no puede nacer `AUDITADO` | 409 |
| Lotes | El estado solo avanza: `EN_PROCESO` → `FINALIZADO` → `AUDITADO` | 409 |
| Lotes | Solo `AUDITOR_AMBIENTAL` o `ADMINISTRADOR` marcan un lote como `AUDITADO` | 403 |
| Lotes | Un lote `AUDITADO` ya no se edita ni se elimina | 409 |
| Lotes | No se elimina un lote con residuos | 409 |
| Lotes | Solo el administrador registra lotes a nombre de otro usuario | 403 |
| Residuos | No se registran, editan ni eliminan residuos de un lote `AUDITADO` | 409 |
| Residuos | `RECOGIDA_ESPECIAL` exige `requiereCertificado = true` | 400 |
| Usuarios | El correo no se repite | 409 |
| Usuarios | La clave es obligatoria al registrar; al editar, si se envía vacía se conserva | 400 |
| Usuarios | El administrador no puede eliminarse ni quitarse su propio rol | 409 |
| Usuarios | Siempre debe quedar al menos un administrador | 409 |
| Usuarios | No se elimina un usuario que autorizó lotes | 409 |
| Registro | La clave tiene 6–60 caracteres con letras y números | 400 |

## Formato de errores

```json
{ "timestamp": "2026-12-02T10:15:30", "status": 400, "error": "Error de validacion",
  "details": { "codigoCas": "El codigo CAS debe tener el formato NN-NN-N, ej. 7732-18-5" } }
```

| Código | Cuándo |
|---|---|
| 400 | Validación de campos, JSON mal formado, enums o parámetros inválidos |
| 401 | Sin token, token inválido/expirado o credenciales incorrectas |
| 403 | El rol del usuario no permite la acción |
| 404 | El registro no existe |
| 409 | Se viola una regla de negocio o un dato único |

## Pruebas

```bash
./mvnw test                     # backend: JUnit 5 + MockMvc + H2 en memoria
cd frontend && npm test         # frontend: Vitest + Angular TestBed
```

`postman_collection.json` reúne las peticiones de todos los módulos con sus validaciones.
Detalle de los casos en [`docs/EVIDENCIAS_PRUEBAS.md`](docs/EVIDENCIAS_PRUEBAS.md).

## Problemas frecuentes

| Síntoma | Causa | Solución |
|---|---|---|
| `Communications link failure` al arrancar | MySQL apagado o en otro puerto | Iniciar MySQL o definir `DB_URL` con el puerto correcto |
| `Port 8080 was already in use` | Otro programa usa el puerto | Cerrarlo (`netstat -ano \| findstr :8080`) o arrancar con `PORT=8081` |
| El login de Angular dice "No se pudo conectar con el servidor" | El backend no está levantado o el origen no está en `CORS_ORIGINS` | Levantar el backend y abrir el frontend en `http://localhost:4200` |
