# Despliegue de PikaFit en un servidor

Guía para publicar PikaFit en un servidor Linux (probada para AWS EC2 con Ubuntu 24.04). Todos los servicios corren con Docker Compose, Nginx los publica con HTTPS, los secretos se guardan en AWS Secrets Manager y los correos salen por SMTP (Amazon SES).

## 1. Arquitectura en el servidor

```text
Internet ──443──> Nginx (HTTPS)
                   ├── panel.<dominio>      -> admin-front   (puerto 3001)
                   ├── api-panel.<dominio>  -> admin-back    (puerto 8000)  Django + gunicorn
                   ├── socio.<dominio>      -> usuario-front (puerto 3000)
                   └── api.<dominio>        -> usuario-back  (puerto 8080)  Spring Boot
                                              └── mongo (127.0.0.1:27017, sin acceso desde internet)

AWS Secrets Manager ──(rol IAM de la instancia)──> .env del servidor
admin-back y usuario-back ──587/TLS──> Amazon SES (SMTP) ──> correos de activación y recuperación
```

Se usan cuatro subdominios (cambia `pikafit.pe` por el tuyo). Si no tienes dominio, puedes probar con la IP pública y los puertos, sin HTTPS.

## 2. Requisitos

| Recurso | Mínimo |
| --- | --- |
| Instancia | t3.medium (2 vCPU, 4 GB de RAM), Ubuntu 24.04 LTS |
| Disco | 20 GB |
| Security Group | Entrada solo 22 (SSH, desde tu IP), 80 y 443 |
| DNS | Registros A de los 4 subdominios apuntando a la IP elástica de la instancia |
| Rol IAM de la instancia | Permiso para leer el secreto de PikaFit en Secrets Manager (sección 5) |
| Correo | Dominio verificado en Amazon SES y credenciales SMTP (sección 7) |

Los puertos 3000, 3001, 8000 y 8080 **no** se abren en el Security Group: solo Nginx los alcanza desde dentro del servidor. Docker publica esos puertos sin pasar por el firewall de Ubuntu (`ufw`), así que el Security Group es lo que los protege. Mongo solo escucha en `127.0.0.1`.

## 3. Preparar el servidor

```bash
ssh -i pikafit.pem ubuntu@<IP-del-servidor>

sudo apt update && sudo apt upgrade -y
# Docker y Docker Compose
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER && newgrp docker
# Nginx, Certbot (HTTPS), Git, jq y la CLI de AWS (para leer los secretos)
sudo apt install -y nginx certbot python3-certbot-nginx git jq
sudo snap install aws-cli --classic

# 2 GB de swap: la compilación de Spring Boot y de los dos fronts no se queda sin memoria
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab

# Registros de los contenedores con tamaño máximo (sin esto crecen hasta llenar el disco)
echo '{"log-driver":"json-file","log-opts":{"max-size":"10m","max-file":"3"}}' | sudo tee /etc/docker/daemon.json
sudo systemctl restart docker
```

## 4. Descargar el proyecto

```bash
git clone https://github.com/DMillonnesZ/PIKAFIT-Project.git
cd PIKAFIT-Project
git checkout v1.0.0        # versión estable
```

El `.env` no se copia ni se edita a mano en el servidor: se genera desde Secrets Manager (sección 5).

## 5. Secretos con AWS Secrets Manager

Las contraseñas de Mongo, las claves JWT, la cuenta SMTP y las llaves de Google, Gemini y fal.ai no se guardan en el repositorio ni en archivos sueltos: viven en un secreto de AWS y el servidor arma el `.env` a partir de él.

**1. Crear el secreto** (consola de AWS > Secrets Manager > Store a new secret > Other type of secret > Plaintext):

- Nombre: `pikafit/produccion`
- Contenido: un JSON con **todas** las variables de `.env.example`, con los valores de producción de la sección 6. Por ejemplo:

```json
{
  "MONGO_DB": "pikafit",
  "MONGO_ROOT_USER": "pikafit_root",
  "MONGO_ROOT_PASSWORD": "<openssl rand -hex 24>",
  "DJANGO_SECRET_KEY": "<openssl rand -hex 32>",
  "EMAIL_MODO": "smtp",
  "EMAIL_HOST_PASSWORD": "<contraseña SMTP de SES>",
  "...": "..."
}
```

Genera cada contraseña y clave con `openssl rand -hex 32` (solo letras y números, así no hay caracteres que Docker Compose interprete). No reutilices las de desarrollo.

**2. Dar permiso a la instancia** (IAM > Roles > Create role > AWS service: EC2) con esta política, y asígnalo a la instancia (EC2 > Actions > Security > Modify IAM role):

```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Effect": "Allow",
    "Action": "secretsmanager:GetSecretValue",
    "Resource": "arn:aws:secretsmanager:<region>:<cuenta>:secret:pikafit/produccion-*"
  }]
}
```

Con el rol no hace falta guardar llaves de AWS en el servidor.

**3. Generar el `.env`** (desde la carpeta del proyecto):

```bash
aws secretsmanager get-secret-value --secret-id pikafit/produccion --region <region> \
  --query SecretString --output text \
  | jq -r 'to_entries[] | "\(.key)='"'"'\(.value)'"'"'"' > .env
chmod 600 .env    # solo lo lee el usuario del servidor
```

**Cambiar un secreto** (por ejemplo, rotar la contraseña SMTP): edítalo en Secrets Manager, vuelve a correr el comando anterior y `docker compose --profile apps up -d` (recrea solo los contenedores cuyas variables cambiaron). Si cambias `ADMIN_API_URL`, `USUARIO_API_URL`, `GOOGLE_WEB_CLIENT_ID` o las de Google Maps, agrega `--build`: los fronts las llevan dentro al compilarse.

> Alternativa sin costo: AWS Systems Manager Parameter Store con parámetros `SecureString` (el rol necesita `ssm:GetParametersByPath`). Secrets Manager cuesta unos US$ 0.40 al mes por secreto y permite rotación.

## 6. Variables de producción

Valores que cambian respecto de `.env.example` (cada variable está explicada en ese archivo):

| Variable | Valor en el servidor |
| --- | --- |
| `MONGO_*`, `ADMIN_DB_*`, `USUARIO_DB_*` | Usuarios propios y contraseñas generadas con `openssl` |
| `DJANGO_SECRET_KEY`, `DJANGO_JWT_SECRET`, `USUARIO_JWT_SECRET` | Claves nuevas con `openssl rand -hex 32`, distintas entre sí |
| `ADMIN_API_URL` | `https://api-panel.pikafit.pe` |
| `USUARIO_API_URL` | `https://api.pikafit.pe` |
| `ADMIN_CORS_ORIGINS` | `https://panel.pikafit.pe` |
| `USUARIO_FRONT_URL` | `https://socio.pikafit.pe` |
| `USUARIO_ARCHIVOS_URL` | Vacía (usa `ADMIN_API_URL` para las fotos de clínicas y sedes) |
| `DJANGO_ALLOWED_HOSTS` | `api-panel.pikafit.pe,admin-back` |
| `USUARIO_PERFIL` | `prod` (oculta Swagger) |
| `PROXIES_CONFIABLES` | `1` |
| `USUARIO_CABECERAS_PROXY` | `native` |
| `LIMITE_*`, `BLOQUEO_*` | Los valores de producción del `.env.example` |
| `EMAIL_ENABLED`, `EMAIL_MODO` | `True` y `smtp` |
| `EMAIL_HOST`, `EMAIL_PORT`, `EMAIL_USE_TLS` | `email-smtp.<region>.amazonaws.com`, `587`, `True` |
| `EMAIL_HOST_USER`, `EMAIL_HOST_PASSWORD` | Credenciales SMTP de SES (sección 7) |
| `DEFAULT_FROM_EMAIL` | `no-responder@pikafit.pe` (de un dominio verificado en SES) |
| `GOOGLE_CLIENT_IDS`, `GOOGLE_WEB_CLIENT_ID` | IDs de cliente OAuth de Google (sección 9) |
| `GOOGLE_MAPS_API_KEY`, `GOOGLE_MAPS_MAP_ID` | Llave restringida a `panel.` y `socio.`, y el Map ID |
| `GEMINI_API_KEY`, `GEMINI_MODELO` | Llave de Gemini (Coach IA y rutinas) y el modelo |
| `GOOGLE_RUTAS_LLAVE`, `FAL_KEY` | Opcionales: rutas de "Cómo llegar" con Google y videos de ejercicios con IA |

`DJANGO_DEBUG` no va en el `.env`: Docker Compose lo deja siempre en `False`. El archivo `docker-compose.override.yml` es solo para la PC de desarrollo y no se usa en el servidor.

## 7. Correo SMTP con Amazon SES

Los dos backs envían correos con las mismas variables `EMAIL_*`:

- **Panel (Django):** código de activación del personal registrado desde Personal y código de recuperación de contraseña.
- **Socio (Spring Boot):** código de activación de la cuenta al inscribirse en el gimnasio y código de recuperación de contraseña.

Con `EMAIL_MODO=consola` los correos solo se escriben en los registros (desarrollo). En el servidor va `smtp`.

**1. Verificar el dominio** (consola de AWS > Amazon SES, en la misma región del servidor > Identities > Create identity > Domain `pikafit.pe`). SES da 3 registros CNAME de DKIM: agrégalos al DNS y espera a que el dominio quede *Verified*. Agrega también un registro TXT de DMARC:

| Tipo | Nombre | Valor |
| --- | --- | --- |
| CNAME (×3) | Los que da SES (`..._domainkey.pikafit.pe`) | Los que da SES |
| TXT | `_dmarc.pikafit.pe` | `v=DMARC1; p=none;` |

**2. Salir del sandbox.** Una cuenta nueva de SES solo envía a correos verificados. Pide acceso de producción en SES > Account dashboard > Request production access (uso: correos transaccionales de activación y recuperación).

**3. Crear las credenciales SMTP** (SES > SMTP settings > Create SMTP credentials). Dan un usuario y una contraseña SMTP (no son las llaves de acceso de AWS): guárdalos en el secreto como `EMAIL_HOST_USER` y `EMAIL_HOST_PASSWORD`, y el host que muestra esa página como `EMAIL_HOST`.

EC2 bloquea el puerto 25 de salida, pero no el 587 que usa PikaFit con STARTTLS: no hace falta abrir nada en el Security Group.

> Alternativa para pruebas: una cuenta de Gmail con verificación en dos pasos y una *contraseña de aplicación* (`EMAIL_HOST=smtp.gmail.com`, `EMAIL_PORT=587`). Tiene un límite de unos 500 correos al día y el remitente será esa cuenta.

## 8. Levantar los servicios

```bash
docker compose --profile apps up -d --build
docker compose ps                     # todos deben quedar "running" / "healthy"

# Primera vez: crear las colecciones, índices y validaciones del panel
docker compose exec admin-back python manage.py migrate

# Primera vez: crear la cuenta del gerente general (pide la contraseña sin mostrarla)
docker compose exec admin-back python manage.py crear_administrador --rol administrador_gimnasio \
  --correo <correo> --nombres <nombres> --apellidos <apellidos>
```

Los usuarios y permisos de MongoDB por colección (`database/mongo/permisos.js`) se crean solos la primera vez que arranca el contenedor de Mongo. Todos los contenedores tienen `restart: unless-stopped`: vuelven a levantarse solos si el servidor se reinicia.

## 9. Google: inicio de sesión, mapas y Gemini

En Google Cloud Console (APIs y servicios > Credenciales):

| Credencial | Configuración |
| --- | --- |
| Cliente OAuth **web** | Orígenes autorizados de JavaScript: `https://socio.pikafit.pe`. Su ID va en `GOOGLE_WEB_CLIENT_ID`, en `GOOGLE_CLIENT_IDS` y en `google.web.client.id` de la app |
| Cliente OAuth **Android** | Paquete `com.pikafit.movil` y la huella SHA-1 de la llave con que se firma el APK (sección 11). Sin él, "Continuar con Google" falla en la app |
| Llave de Google Maps | Restricción por sitios web: `https://panel.pikafit.pe/*` y `https://socio.pikafit.pe/*`; APIs: Maps JavaScript, Places (New) y Geocoding |
| Llave de Routes (opcional) | Restringida a la Routes API y a la IP del servidor (la usa solo el back del socio) |
| Llave de Gemini | Se crea en aistudio.google.com, restringida a la Gemini API |

## 10. Nginx como proxy inverso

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

## 11. App Android

En `Usuario/front-movil/local.properties` apunta la app al servidor:

```properties
api.base.url=https://api.pikafit.pe/
google.web.client.id=<id>.apps.googleusercontent.com
```

Genera el APK firmado desde Android Studio (**Build > Generate Signed App Bundle / APK**). La primera vez crea la llave (`pikafit.jks`) y guárdala fuera del repositorio junto con sus contraseñas (por ejemplo, en el mismo Secrets Manager): sin ella no se pueden publicar actualizaciones. Saca su huella SHA-1 para el cliente OAuth Android de la sección 9:

```bash
keytool -list -v -keystore pikafit.jks -alias <alias>
```

En cada nueva versión sube `versionCode` y `versionName` en `app/build.gradle.kts`.

## 12. Verificación

| Prueba | Resultado esperado |
| --- | --- |
| `https://panel.pikafit.pe` | Login del panel |
| `https://socio.pikafit.pe` | Login del socio |
| `curl -I https://api-panel.pikafit.pe/api/v1/` | Responde la API (401 o 404, no 502) |
| `curl -I https://api.pikafit.pe/api/v1/` | Responde la API (401 o 404, no 502) |
| Login con el gerente general | Entra al Inicio del panel |
| "¿Olvidaste tu contraseña?" en el panel y en la web del socio | Llega el código al correo (SMTP funcionando) |
| Registrar un jefe de sede en Personal | Le llega el correo de activación |
| "Continuar con Google" en la web y en la app | Inicia sesión |
| `docker compose logs -f admin-back usuario-back` | Sin errores |
| `ls -l .env` | `-rw-------` (solo el dueño lo lee) |

## 13. Actualizar a una nueva versión

```bash
cd PIKAFIT-Project
git fetch --tags
git checkout v1.x.x
# Si la versión trae variables nuevas: agrégalas al secreto y vuelve a generar el .env (sección 5)
docker compose --profile apps up -d --build
docker compose exec admin-back python manage.py migrate
```

## 14. Respaldo de la base de datos y de las fotos

```bash
# Respaldo de la base (usa el usuario root del .env)
docker compose exec -T mongo sh -c 'mongodump -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --archive --gzip' > respaldo_$(date +%F).gz

# Respaldo de las fotos y videos del panel (volumen admin_media)
docker run --rm -v "$(docker volume ls -q | grep admin_media)":/media -v "$PWD":/respaldo alpine \
  tar czf /respaldo/media_$(date +%F).tar.gz -C /media .

# Restauración de la base
docker compose exec -T mongo sh -c 'mongorestore -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --archive --gzip --drop' < respaldo_AAAA-MM-DD.gz
```

Para hacerlo todos los días, guarda los dos comandos de respaldo en `~/respaldo.sh` (con `cd ~/PIKAFIT-Project` al inicio) y prográmalo con `crontab -e`:

```text
0 3 * * * bash ~/respaldo.sh
```

Copia los respaldos fuera del servidor (por ejemplo, a un bucket de S3 con `aws s3 cp`, dando al rol de la instancia el permiso `s3:PutObject` sobre ese bucket): si la instancia se pierde, se pierden con ella.
