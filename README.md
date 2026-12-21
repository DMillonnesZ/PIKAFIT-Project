# PIKAFIT-Project

Plataforma de gestión y bienestar físico para gimnasios: rutinas recomendadas con IA según el chequeo médico del socio, evaluación en clínicas afiliadas y gestión del gimnasio por sedes. Proyecto integrador desarrollado con Scrum en Tecsup.

## Integrantes

| Integrante                         | GitHub                                                     |
| ---------------------------------- | ---------------------------------------------------------- |
| Millones Vasquez, Daniel Alejandro | [@DMillonnesZ](https://github.com/DMillonnesZ)             |
| Castillo Sumire, Jesús José        | [@JesusCastillo2026](https://github.com/JesusCastillo2026) |
| Vasquez Flores, Luis Antonio       | [@AntonioPromaweb](https://github.com/AntonioPromaweb)     |

## Metodología

Ágil con Scrum, en sprints de 2 semanas desde el 2 de octubre de 2026. Cada integrante trabaja en su rama (`dev-daniel`, `dev-jesus`, `dev-antonio`) y cada sprint cierra con un PR a `develop`; `main` guarda las versiones estables (la actual es `v1.0.0`).

## Arquitectura

Monolitos modulares por capas sobre una sola base MongoDB, cada uno con su API REST versionada (`/api/v1`).

| Carpeta                  | Qué es                              | Tecnología                                        | Puerto |
| ------------------------ | ----------------------------------- | ------------------------------------------------- | ------ |
| `Administracion/back`    | API del panel de administración     | Django 5.2, Django REST Framework, JWT             | 8000   |
| `Administracion/front-web` | Panel de administración           | React 19, TypeScript, Vite                         | 3001   |
| `Usuario/back`           | API del socio (web y app)           | Spring Boot 4.1, Java 21, Spring Modulith          | 8080   |
| `Usuario/front-web`      | Web del socio                       | React 19, TypeScript, Vite                         | 3000   |
| `Usuario/front-movil`    | App Android del socio               | Kotlin, Jetpack Compose, MVVM, Hilt, Retrofit      | —      |
| `database/mongo`         | Usuarios y permisos de MongoDB      | MongoDB 8                                          | 27017  |

El panel escribe el catálogo (sedes, clínicas, planes, máquinas, rutinas y comunicados) y el back del socio lo lee; cada back tiene su propio usuario de base de datos con solo los permisos que necesita.

## Funcionalidades

### Panel de administración

- Acceso del personal con JWT, recuperación de contraseña con código por correo y bloqueo por intentos fallidos.
- Cargos: gerente general, jefe de sede, jefe de clínica y recepcionista, cada uno con su menú y permisos.
- Sedes y clínicas afiliadas con mapa de Google y horario de atención.
- Personal del gimnasio y de las clínicas, con activación de la cuenta por correo.
- Socios, planes y membresías (inicio, renovación y vencimiento según el plan).
- Máquinas con QR imprimible y catálogo de rutinas del gimnasio, con foto, GIF o video generado con IA.
- Comunicados para los socios (avisos, promociones, eventos y mantenimiento).
- Asistencias con escáner QR y recepción de la clínica para el chequeo general.
- Reportes con gráficas y descarga en Excel y PDF, bitácora de cambios y parámetros del sistema.

### Socio (web y app Android)

- Activación de la cuenta con el código que llega al correo al inscribirse en el gimnasio; acceso con correo y contraseña o con Google, y recuperación de contraseña.
- Clínicas afiliadas: carrusel, mapa, "Cómo llegar", pedido de atención en horario y escaneo del QR de la recepción.
- Chequeo general: al completarlo y subir los resultados se abre su espacio.
- Rutina: la IA (Gemini) lee sus resultados médicos y su objetivo, recomienda rutinas del catálogo del gimnasio y oculta las que podrían afectar su salud.
- Coach IA de nutrición: chat por texto o voz, con fotos de comida o PDF.
- QR: pase de un solo uso que se renueva cada 60 segundos para registrar la asistencia.
- Comunicados con contador de no leídos y notificaciones en el celular.
- Perfil con foto, datos físicos (IMC) y cambio de contraseña.

## Puesta en marcha

Requisitos: Docker Desktop y, para la app, Android Studio.

1. Copia `.env.example` a `.env` y completa los valores (cada variable está explicada en el archivo).
2. Levanta todo (los backs y los fronts están en el perfil `apps`):

   ```bash
   docker compose --profile apps up -d --build
   ```

3. La primera vez, crea las colecciones del panel y la cuenta del gerente general (pide la contraseña sin mostrarla):

   ```bash
   docker compose exec admin-back python manage.py migrate
   docker compose exec admin-back python manage.py crear_administrador --rol administrador_gimnasio --correo <correo> --nombres <nombres> --apellidos <apellidos>
   ```

4. Abre el panel en <http://localhost:3001> y la web del socio en <http://localhost:3000>.

En local, la documentación de las APIs está en <http://localhost:8000/api/v1/docs> (panel) y <http://localhost:8080/swagger-ui.html> (socio).

Para reconstruir solo un servicio después de un cambio:

```bash
docker compose --profile apps up -d --build usuario-back usuario-front
```

### Datos de prueba

Crean planes, sedes, clínicas, personal y socios con correos `@correo.test` (contraseña de todas las cuentas: `Prueba2026*`). Solo para desarrollo:

```bash
docker compose exec admin-back python manage.py sembrar_pruebas    # o sembrar_volumen: corre sembrar_pruebas y agrega unos 100 registros por sección
# Activa las cuentas de los socios en la app y crea atenciones en las clínicas
docker compose exec -T mongo sh -c 'cat > /tmp/pruebas.js' < database/mongo/pruebas.js
docker compose exec mongo sh -c 'mongosh --quiet -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin "$MONGO_DB" /tmp/pruebas.js'
```

### App Android

1. Abre `Usuario/front-movil` en Android Studio.
2. En `local.properties` agrega la URL del back del socio y el ID de cliente web de Google:

   ```properties
   api.base.url=http://<IP-de-tu-PC>:8080/
   google.web.client.id=<id>.apps.googleusercontent.com
   ```

   En el emulador usa `http://10.0.2.2:8080/`; en un celular, la IP de tu PC en la misma red Wi-Fi.
3. **Sync** y **Run**. Requiere Android 8.0 (API 26) o superior.

## Despliegue en servidor

Los pasos para publicar PikaFit en un servidor están en [DESPLIEGUE.md](DESPLIEGUE.md): AWS EC2 con Docker Compose, Nginx y HTTPS, secretos en AWS Secrets Manager, correos por SMTP con Amazon SES, credenciales de Google, firma de la app Android y respaldos.

## Pruebas

```bash
# Back del socio (Spring Boot): levanta su propio Mongo con Testcontainers (requiere Docker Desktop abierto)
cd Usuario/back && ./mvnw test

# Back del panel (Django)
docker compose exec admin-back python manage.py test
```

## Pruebas de interfaz

Cada pantalla se probó con el sistema completo levantado y tiene su captura como evidencia en
[docs/PRUEBAS_DE_INTERFAZ.md](docs/PRUEBAS_DE_INTERFAZ.md).

| Sistema | Casos | Resultado |
| --- | --- | --- |
| Panel del gimnasio (gerente general y jefes de sede) | 28 | ✅ 28 de 28 |
| Panel de la clínica (jefe de clínica y recepcionista) | 4 | ✅ 4 de 4 |
| Web del socio | 10 | ✅ 10 de 10 |
| App Android del socio | 11 | ✅ 11 de 11 |
| API y pruebas automáticas (Spring Boot 149, Django 427) | 6 | ✅ 6 de 6 |
