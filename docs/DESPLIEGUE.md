# Despliegue de EcoTrack Chem

La aplicación se despliega en tres contenedores:

| Contenedor | Imagen base | Función |
|---|---|---|
| `mysql` | `mysql:8.0` | Base de datos `db_ecotrackchem` con volumen persistente |
| `backend` | `eclipse-temurin:25-jre` | API REST Spring Boot (puerto 8080) |
| `frontend` | `nginx:1.29-alpine` | Sirve el build de Angular y reenvía `/api`, `/auth`, `/swagger-ui` y `/v3/api-docs` a la API |

Como Nginx actúa de proxy, el navegador usa un solo dominio para la interfaz y la API: no hay problemas de CORS
y el JWT viaja siempre al mismo origen. El build de producción de Angular usa `environment.production.ts`
(`apiUrl` vacío, rutas relativas).

## Opción A: Docker Compose (servidor propio, VM o PC del laboratorio)

Requisitos: Docker y Docker Compose.

```bash
git clone https://github.com/FabrizioAeme/ECOTRACK-CHEM.git
cd ECOTRACK-CHEM
cp .env.example .env        # cambiar DB_PASSWORD y JWT_SECRET
docker compose up -d --build
```

| URL | Contenido |
|---|---|
| `http://<servidor>/` | Aplicación Angular |
| `http://<servidor>/swagger-ui.html` | Documentación de la API |
| `http://<servidor>:8080/v3/api-docs` | Especificación OpenAPI en JSON |

Comandos útiles: `docker compose ps`, `docker compose logs -f backend`, `docker compose down`
(agregar `-v` para borrar también la base de datos).

## Opción B: Render + MySQL en la nube

1. **Base de datos.** Crear un MySQL 8 gestionado (por ejemplo Aiven, Railway o Clever Cloud) y anotar host,
   puerto, usuario, clave y nombre de la base. Si el proveedor exige SSL, agregar `&sslMode=REQUIRED` a la URL.
2. **Blueprint.** En Render: *New → Blueprint* y elegir este repositorio. Render lee `render.yaml` y crea
   `ecotrackchem-api` y `ecotrackchem-web`.
3. **Variables de `ecotrackchem-api`:**

   | Variable | Valor |
   |---|---|
   | `DB_URL` | `jdbc:mysql://<host>:<puerto>/<base>?createDatabaseIfNotExist=true&serverTimezone=UTC` |
   | `DB_USERNAME` / `DB_PASSWORD` | Credenciales del MySQL |
   | `CORS_ORIGINS` | URL pública de `ecotrackchem-web` |
   | `JWT_SECRET` | Lo genera Render |

4. **Variables de `ecotrackchem-web`:** `API_URL` = URL pública de `ecotrackchem-api`
   (por ejemplo `https://ecotrackchem-api.onrender.com`).
5. Esperar a que ambos servicios queden en *Live* y abrir la URL de `ecotrackchem-web`.

En el plan gratuito los servicios se suspenden tras unos minutos sin tráfico; la primera petición después de
eso tarda alrededor de un minuto. Conviene abrir la aplicación antes de la sustentación.

## Verificación después de desplegar

1. Abrir la URL pública e iniciar sesión con `admin@ecotrackchem.com` / `password123`.
2. Revisar que el panel muestre los indicadores y que Insumos tenga dos páginas (datos de demostración).
3. Registrar, editar y eliminar un usuario desde **Usuarios**.
4. Abrir `/swagger-ui.html`, ejecutar `POST /auth/authenticate`, pulsar **Authorize** y probar un endpoint.
5. Cerrar sesión e ingresar como `operador@ecotrackchem.com` / `operador123`: el menú ya no muestra Usuarios y
   `GET /api/v1/usuarios` responde 403.
