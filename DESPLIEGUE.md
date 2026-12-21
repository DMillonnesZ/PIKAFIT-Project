# Despliegue de PikaFit en un servidor

Guía para publicar PikaFit en un servidor Linux (probada para AWS EC2 con Ubuntu 24.04). Todos los servicios corren con Docker Compose y Nginx los publica con HTTPS.

## 1. Arquitectura en el servidor

```text
Internet ──443──> Nginx (HTTPS)
                   ├── panel.<dominio>      -> admin-front   (127.0.0.1:3001)
                   ├── api-panel.<dominio>  -> admin-back    (127.0.0.1:8000)  Django + gunicorn
                   ├── socio.<dominio>      -> usuario-front (127.0.0.1:3000)
                   └── api.<dominio>        -> usuario-back  (127.0.0.1:8080)  Spring Boot
                                              └── mongo (127.0.0.1:27017, sin acceso desde internet)
```

Se usan cuatro subdominios (cambia `pikafit.pe` por el tuyo). Si no tienes dominio, puedes probar con la IP pública y los puertos, sin HTTPS.

## 2. Requisitos

| Recurso | Mínimo |
| --- | --- |
| Instancia | t3.medium (2 vCPU, 4 GB de RAM), Ubuntu 24.04 LTS |
| Disco | 20 GB |
| Security Group | Entrada solo 22 (SSH, desde tu IP), 80 y 443 |
| DNS | Registros A de los 4 subdominios apuntando a la IP elástica de la instancia |

Los puertos 3000, 3001, 8000, 8080 y 27017 **no** se abren en el Security Group: solo Nginx los alcanza desde dentro del servidor.

## 3. Preparar el servidor

```bash
ssh -i pikafit.pem ubuntu@<IP-del-servidor>

sudo apt update && sudo apt upgrade -y
# Docker y Docker Compose
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER && newgrp docker
# Nginx y Certbot (HTTPS)
sudo apt install -y nginx certbot python3-certbot-nginx git
```

## 4. Descargar el proyecto

```bash
git clone https://github.com/DMillonnesZ/PIKAFIT-Project.git
cd PIKAFIT-Project
git checkout v1.0.0        # versión estable
cp .env.example .env
nano .env
```

## 5. Variables de producción del `.env`

Además de completar usuarios y contraseñas, cambia estos valores:

| Variable | Valor en el servidor |
| --- | --- |
| `ADMIN_API_URL` | `https://api-panel.pikafit.pe` |
| `USUARIO_API_URL` | `https://api.pikafit.pe` |
| `ADMIN_CORS_ORIGINS` | `https://panel.pikafit.pe` |
| `USUARIO_FRONT_URL` | `https://socio.pikafit.pe` |
| `DJANGO_ALLOWED_HOSTS` | `api-panel.pikafit.pe,admin-back` |
| `USUARIO_PERFIL` | `prod` (oculta Swagger) |
| `PROXIES_CONFIABLES` | `1` |
| `USUARIO_CABECERAS_PROXY` | `native` |
| `EMAIL_MODO` | `smtp`, con `EMAIL_HOST`, `EMAIL_PORT`, `EMAIL_HOST_USER` y `EMAIL_HOST_PASSWORD` reales |
| `LIMITE_*` | Valores de producción (los del `.env.example`) |
| `GOOGLE_CLIENT_IDS`, `GOOGLE_WEB_CLIENT_ID` | IDs de cliente OAuth de Google (web y Android) |
| `GEMINI_API_KEY` | Llave de Gemini (Coach IA y rutinas) |
| `GOOGLE_MAPS_API_KEY` | Restringida a `panel.` y `socio.` |
| `GOOGLE_RUTAS_LLAVE`, `FAL_KEY` | Opcionales: rutas de "Cómo llegar" con Google y videos de ejercicios con IA |

Genera claves nuevas para el servidor (no reutilices las de desarrollo):

```bash
openssl rand -hex 32   # DJANGO_SECRET_KEY
openssl rand -hex 32   # DJANGO_JWT_SECRET
openssl rand -hex 32   # USUARIO_JWT_SECRET
```

El archivo `docker-compose.override.yml` es solo para la PC de desarrollo y no se usa en el servidor.

## 6. Levantar los servicios

```bash
docker compose --profile apps up -d --build
docker compose ps                     # todos deben quedar "running" / "healthy"

# Primera vez: crear las colecciones, índices y validaciones del panel
docker compose exec admin-back python manage.py migrate

# Primera vez: crear la cuenta del gerente general (pide la contraseña sin mostrarla)
docker compose exec admin-back python manage.py crear_administrador --rol administrador_gimnasio \
  --correo <correo> --nombres <nombres> --apellidos <apellidos>
```

Los usuarios y permisos de MongoDB por colección (`database/mongo/permisos.js`) se crean solos la primera vez que arranca el contenedor de Mongo.

## 7. Nginx como proxy inverso

Crea `/etc/nginx/sites-available/pikafit`:

```nginx
# Panel de administración
server {
    listen 80;
    server_name panel.pikafit.pe;
    location / { proxy_pass http://127.0.0.1:3001; include /etc/nginx/proxy_params; }
}

# API del panel (Django)
server {
    listen 80;
    server_name api-panel.pikafit.pe;
    client_max_body_size 100m;
    location / { proxy_pass http://127.0.0.1:8000; include /etc/nginx/proxy_params; }
}

# Web del socio
server {
    listen 80;
    server_name socio.pikafit.pe;
    location / { proxy_pass http://127.0.0.1:3000; include /etc/nginx/proxy_params; }
}

# API del socio (Spring Boot): web y app Android
server {
    listen 80;
    server_name api.pikafit.pe;
    client_max_body_size 100m;   # subida de resultados médicos en PDF
    location / { proxy_pass http://127.0.0.1:8080; include /etc/nginx/proxy_params; }
}
```

`proxy_params` envía `X-Forwarded-For` y `X-Forwarded-Proto`, que los backs usan para la IP real (límites por IP y bloqueos).

```bash
sudo ln -s /etc/nginx/sites-available/pikafit /etc/nginx/sites-enabled/
sudo rm /etc/nginx/sites-enabled/default
sudo nginx -t && sudo systemctl reload nginx

# Certificados HTTPS gratuitos (Let's Encrypt) y redirección de HTTP a HTTPS
sudo certbot --nginx -d panel.pikafit.pe -d api-panel.pikafit.pe -d socio.pikafit.pe -d api.pikafit.pe --redirect
```

Certbot renueva los certificados solo.

## 8. App Android

En `Usuario/front-movil/local.properties` apunta la app al servidor y genera el APK firmado desde Android Studio (**Build > Generate Signed App Bundle / APK**):

```properties
api.base.url=https://api.pikafit.pe/
google.web.client.id=<id>.apps.googleusercontent.com
```

## 9. Verificación

| Prueba | Resultado esperado |
| --- | --- |
| `https://panel.pikafit.pe` | Login del panel |
| `https://socio.pikafit.pe` | Login del socio |
| `curl -I https://api-panel.pikafit.pe/api/v1/` | Responde la API (401 o 404, no 502) |
| `curl -I https://api.pikafit.pe/api/v1/` | Responde la API (401 o 404, no 502) |
| Login con el gerente general | Entra al Inicio del panel |
| `docker compose logs -f admin-back usuario-back` | Sin errores |

## 10. Actualizar a una nueva versión

```bash
cd PIKAFIT-Project
git fetch --tags
git checkout v1.x.x
docker compose --profile apps up -d --build
docker compose exec admin-back python manage.py migrate
```

## 11. Respaldo de la base de datos

```bash
# Respaldo (usa el usuario root del .env)
docker compose exec -T mongo sh -c 'mongodump -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --archive --gzip' > respaldo_$(date +%F).gz

# Restauración
docker compose exec -T mongo sh -c 'mongorestore -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --archive --gzip --drop' < respaldo_AAAA-MM-DD.gz
```

Las fotos y videos del panel están en el volumen `admin_media`; respáldalo junto con la base.
