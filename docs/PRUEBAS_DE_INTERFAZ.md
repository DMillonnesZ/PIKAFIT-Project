# Pruebas de interfaz

Pruebas manuales de las pantallas de PikaFit, con la evidencia de cada una. Se hicieron con todo el sistema levantado en
Docker Compose (panel, web y back del socio, Mongo) y la app Android instalada en un celular de la misma red, usando los
datos de prueba del proyecto.

| Sistema | Quién lo usa | Casos | Resultado |
| --- | --- | --- | --- |
| [Panel del gimnasio](#1-panel-del-gimnasio) | Gerente general y jefes de sede | 28 | ✅ 28 de 28 |
| [Panel de la clínica](#2-panel-de-la-clínica) | Jefe de clínica y recepcionista | 4 | ✅ 4 de 4 |
| [Web del socio](#3-web-del-socio) | Socio | 10 | ✅ 10 de 10 |
| [App Android del socio](#4-app-android-del-socio) | Socio | 11 | ✅ 11 de 11 |
| [API y pruebas automáticas](#5-api-y-pruebas-automáticas) | Equipo | 6 | ✅ 6 de 6 |

**Ambiente:** `docker compose --profile apps up -d --build`, panel en <http://localhost:3001>, web del socio en
<http://localhost:3000> y app apuntando a la IP de la PC (`api.base.url` en `local.properties`). Las cuentas de prueba
usan correos `@correo.test`.

---

## 1. Panel del gimnasio

| # | Caso de prueba | Resultado esperado | Resultado |
| --- | --- | --- | --- |
| 01 | Iniciar sesión del personal | Entra con correo y contraseña; muestra el ojo para ver la contraseña | ✅ |
| 02 | Recuperar contraseña | Envía un código de 6 dígitos al correo | ✅ |
| 03 | Activar cuenta | Pide el correo y el código de 6 dígitos antes de crear la contraseña | ✅ |
| 04 | Inicio del gimnasio | Indicadores de socios, membresías y máquinas, gráfico de membresías y accesos rápidos | ✅ |
| 05 | Gestión del personal | Lista por cargo (gerencia, jefes de sede, jefes de clínica) con su estado | ✅ |
| 06 | Registrar sede | Formulario con departamento, provincia, distrito y punto en el mapa de Google | ✅ |
| 07 | Ficha de una clínica afiliada | Foto, estado, dirección, contacto, horario y ubicación | ✅ |
| 08 | Gestión de socios | Indicadores, búsqueda, filtros y lista con plan, estado y última asistencia | ✅ |
| 09 | Planes y membresías | Detalle del plan con la tarjeta que ve el socio, precio y suscripciones | ✅ |
| 10 | Renovación presencial | Elige el nuevo plan y calcula las fechas de inicio y de renovación | ✅ |
| 11 | Gestión de máquinas | Tarjetas por estado con menú de mantenimiento, fuera de servicio, QR y eliminar | ✅ |
| 12 | Detalle de máquina con QR | Datos de la máquina y su código QR para descargar | ✅ |
| 13 | Subir rutina | Portada opcional (foto, GIF, video o generada con IA) y ejercicios con su máquina | ✅ |
| 14 | Catálogo de rutinas | Rutinas de todas las sedes con filtros por objetivo y clasificación con IA | ✅ |
| 15 | Asistencia con QR | Escanea el pase del socio o registra por DNI | ✅ |
| 16 | Historial de asistencias | Ingresos y salidas por fecha, socio, sede, responsable y método | ✅ |
| 17 | Nuevo comunicado | Tipo (aviso, promoción, evento, mantenimiento), título, mensaje e imagen | ✅ |
| 18 | Lista de comunicados | Publicados y borradores con su tipo, sede y aviso | ✅ |
| 19 | Reporte resumen | Indicadores del periodo, evolución y distribución de planes; descarga en Excel y PDF | ✅ |
| 20 | Reporte de asistencias | Evolución, asistencias por plan, por día y mapa por horario | ✅ |
| 21 | Reporte de ventas | Ingresos, membresías vendidas, precio promedio y renovaciones | ✅ |
| 22 | Reporte de socios | Nuevos, renovaciones, vencidas y socios activos por plan | ✅ |
| 23 | Reporte de personal | Cuentas por rol y por estado, y lista del personal | ✅ |
| 24 | Reporte de instalaciones | Máquinas y socios activos por sede | ✅ |
| 25 | Reporte de actividad (bitácora) | Acciones por módulo y por persona, y el detalle de cada cambio | ✅ |
| 26 | Configuración: membresías y evaluación médica | Cambia los parámetros con su rango y confirma "Cambios guardados" | ✅ |
| 27 | Configuración: carga por RPE | Umbrales de RPE y zonas para subir, mantener o bajar la carga | ✅ |
| 28 | Clínica con su jefe de clínica | Ficha de la clínica con pestañas de resumen, guía y personal | ✅ |

### Acceso

| 01 · Inicio de sesión | 02 · Recuperar contraseña |
| --- | --- |
| ![Inicio de sesión del personal](capturas/panel-gimnasio/01-inicio-de-sesion-personal.png) | ![Recuperar contraseña](capturas/panel-gimnasio/02-recuperar-contrasena.png) |

| 03 · Activar cuenta | 04 · Inicio del gimnasio |
| --- | --- |
| ![Activar cuenta](capturas/panel-gimnasio/03-activar-cuenta.png) | ![Inicio del gimnasio](capturas/panel-gimnasio/04-inicio-del-gimnasio.png) |

### Gestión

| 05 · Personal | 06 · Nueva sede |
| --- | --- |
| ![Gestión del personal](capturas/panel-gimnasio/05-gestion-del-personal.png) | ![Nueva sede](capturas/panel-gimnasio/06-nueva-sede.png) |

| 07 · Clínica afiliada | 08 · Socios |
| --- | --- |
| ![Clínica afiliada](capturas/panel-gimnasio/07-clinica-afiliada.png) | ![Gestión de socios](capturas/panel-gimnasio/08-gestion-de-socios.png) |

| 09 · Planes y membresías | 10 · Renovación presencial |
| --- | --- |
| ![Planes y membresías](capturas/panel-gimnasio/09-planes-y-membresias.png) | ![Renovación presencial](capturas/panel-gimnasio/10-renovacion-presencial.png) |

### Máquinas y rutinas

| 11 · Máquinas | 12 · Máquina con QR |
| --- | --- |
| ![Gestión de máquinas](capturas/panel-gimnasio/11-gestion-de-maquinas.png) | ![Máquina con QR](capturas/panel-gimnasio/12-maquina-con-qr.png) |

| 13 · Subir rutina | 14 · Catálogo de rutinas |
| --- | --- |
| ![Subir rutina con GIF](capturas/panel-gimnasio/13-subir-rutina-con-gif.png) | ![Catálogo de rutinas](capturas/panel-gimnasio/14-catalogo-de-rutinas.png) |

### Asistencias y comunicados

| 15 · Asistencia con QR | 16 · Historial de asistencias |
| --- | --- |
| ![Asistencia con QR](capturas/panel-gimnasio/15-asistencia-con-qr.png) | ![Historial de asistencias](capturas/panel-gimnasio/16-historial-de-asistencias.png) |

| 17 · Nuevo comunicado | 18 · Lista de comunicados |
| --- | --- |
| ![Nuevo comunicado](capturas/panel-gimnasio/17-nuevo-comunicado.png) | ![Lista de comunicados](capturas/panel-gimnasio/18-lista-de-comunicados.png) |

### Reportes

| 19 · Resumen | 20 · Asistencias |
| --- | --- |
| ![Reporte resumen](capturas/panel-gimnasio/19-reporte-resumen.png) | ![Reporte de asistencias](capturas/panel-gimnasio/20-reporte-asistencias.png) |

| 21 · Ventas | 22 · Socios |
| --- | --- |
| ![Reporte de ventas](capturas/panel-gimnasio/21-reporte-ventas.png) | ![Reporte de socios](capturas/panel-gimnasio/22-reporte-socios.png) |

| 23 · Personal | 24 · Instalaciones |
| --- | --- |
| ![Reporte de personal](capturas/panel-gimnasio/23-reporte-personal.png) | ![Reporte de instalaciones](capturas/panel-gimnasio/24-reporte-instalaciones.png) |

| 25 · Actividad (bitácora) | 28 · Clínica con su jefe de clínica |
| --- | --- |
| ![Reporte de actividad](capturas/panel-gimnasio/25-reporte-actividad-bitacora.png) | ![Clínica y jefe de clínica](capturas/panel-gimnasio/28-clinica-y-jefe-de-clinica.png) |

### Configuración

| 26 · Membresías y evaluación médica | 27 · Carga por RPE |
| --- | --- |
| ![Configuración 1](capturas/panel-gimnasio/26-configuracion-01.png) | ![Configuración 2](capturas/panel-gimnasio/27-configuracion-02.png) |

---

## 2. Panel de la clínica

El jefe de clínica y la recepcionista entran al mismo panel, con el menú de su clínica.

| # | Caso de prueba | Resultado esperado | Resultado |
| --- | --- | --- | --- |
| 01 | Inicio de la clínica | Solicitudes pendientes, atendidas hoy, atenciones por día y por recepcionista | ✅ |
| 02 | Recepción | Genera el QR de atención del socio (vence a los 15 minutos) y lista las solicitudes pendientes | ✅ |
| 03 | Socios atendidos | Historial por socio con número de visitas y última visita | ✅ |
| 04 | Agregar recepcionista | Registra nombres, apellidos, DNI y correo, y le envía su código de activación | ✅ |

| 01 · Inicio | 02 · Recepción |
| --- | --- |
| ![Inicio de la clínica](capturas/panel-clinica/01-inicio.png) | ![Recepción](capturas/panel-clinica/02-recepcion.png) |

| 03 · Socios atendidos | 04 · Recepcionistas |
| --- | --- |
| ![Socios atendidos](capturas/panel-clinica/03-socios-atendidos.png) | ![Agregar recepcionista](capturas/panel-clinica/04-recepcionistas.png) |

---

## 3. Web del socio

| # | Caso de prueba | Resultado esperado | Resultado |
| --- | --- | --- | --- |
| 01 | Iniciar sesión | Entra con correo y contraseña o con Google | ✅ |
| 02 | Activar cuenta | Verifica el código de 6 dígitos que recibió al inscribirse | ✅ |
| 03 | Clínicas afiliadas | Carrusel de la más cercana a la más lejana y pasos del chequeo general | ✅ |
| 04 | Pedir atención | Confirma "¡Atención solicitada!" y avanza al paso de recepción | ✅ |
| 05 | Mis resultados | Sube y lista los PDF del chequeo | ✅ |
| 06 | Rutina | Marca las rutinas recomendadas por la IA con el motivo de cada una | ✅ |
| 07 | Coach IA | Responde según el objetivo y los cuidados de salud del socio, con lectura en voz | ✅ |
| 08 | Pase QR | Muestra el QR de un solo uso con su cuenta regresiva | ✅ |
| 09 | Comunicados | Agrupados por día, con filtros por tipo y marca de nuevos | ✅ |
| 10 | Mi perfil | Foto, datos físicos con IMC, objetivo y cambio de contraseña | ✅ |

| 01 · Inicio de sesión | 02 · Activar cuenta |
| --- | --- |
| ![Inicio de sesión](capturas/socio-web/01-inicio-de-sesion.png) | ![Activar cuenta](capturas/socio-web/02-activar-cuenta.png) |

| 03 · Clínicas afiliadas | 04 · Atención solicitada |
| --- | --- |
| ![Clínicas afiliadas](capturas/socio-web/03-clinicas-afiliadas.png) | ![Atención solicitada](capturas/socio-web/04-atencion-solicitada.png) |

| 05 · Mis resultados | 06 · Rutina |
| --- | --- |
| ![Mis resultados](capturas/socio-web/05-mis-resultados.png) | ![Rutina](capturas/socio-web/06-rutina.png) |

| 07 · Coach IA | 08 · Pase QR |
| --- | --- |
| ![Coach IA](capturas/socio-web/07-coach-ia.png) | ![Pase QR](capturas/socio-web/08-pase-qr.png) |

| 09 · Comunicados | 10 · Mi perfil |
| --- | --- |
| ![Comunicados](capturas/socio-web/09-comunicados.png) | ![Mi perfil](capturas/socio-web/10-mi-perfil.png) |

---

## 4. App Android del socio

| # | Caso de prueba | Resultado esperado | Resultado |
| --- | --- | --- | --- |
| 01 | Iniciar sesión | Entra con correo y contraseña o con Google | ✅ |
| 02 | Activar cuenta | Verifica el código de 6 dígitos | ✅ |
| 03 | Recuperar contraseña | Envía un código de 6 dígitos al correo | ✅ |
| 04 | Permiso de ubicación | Lo pide para ordenar las clínicas por cercanía | ✅ |
| 05 | Permiso de notificaciones | Lo pide para avisar de los comunicados | ✅ |
| 06 | Rutinas recomendadas | Rutinas del gimnasio recomendadas por la IA con su motivo | ✅ |
| 07 | Coach IA | Chat con sugerencias, adjuntos (foto o PDF) y modelo de IA | ✅ |
| 08 | Mis resultados | Sube y lista los PDF del chequeo | ✅ |
| 09 | Pase QR | QR de un solo uso que cambia cada 60 segundos | ✅ |
| 10 | Comunicados | Agrupados por día, con filtros y marca de nuevos | ✅ |
| 11 | Mi perfil | Foto, plan, sede y medidas con IMC | ✅ |

<table>
  <tr>
    <th>01 · Inicio de sesión</th>
    <th>02 · Activar cuenta</th>
    <th>03 · Recuperar contraseña</th>
    <th>04 · Permiso de ubicación</th>
  </tr>
  <tr>
    <td><img src="capturas/socio-app/01-inicio-de-sesion.png" width="200" alt="Inicio de sesión"></td>
    <td><img src="capturas/socio-app/02-activar-cuenta.png" width="200" alt="Activar cuenta"></td>
    <td><img src="capturas/socio-app/03-recuperar-contrasena.png" width="200" alt="Recuperar contraseña"></td>
    <td><img src="capturas/socio-app/04-permiso-ubicacion.png" width="200" alt="Permiso de ubicación"></td>
  </tr>
  <tr>
    <th>05 · Permiso de notificaciones</th>
    <th>06 · Rutinas recomendadas</th>
    <th>07 · Coach IA</th>
    <th>08 · Mis resultados</th>
  </tr>
  <tr>
    <td><img src="capturas/socio-app/05-permiso-notificaciones.png" width="200" alt="Permiso de notificaciones"></td>
    <td><img src="capturas/socio-app/06-rutina-recomendadas.png" width="200" alt="Rutinas recomendadas"></td>
    <td><img src="capturas/socio-app/07-coach-ia.png" width="200" alt="Coach IA"></td>
    <td><img src="capturas/socio-app/08-mis-resultados.png" width="200" alt="Mis resultados"></td>
  </tr>
  <tr>
    <th>09 · Pase QR</th>
    <th>10 · Comunicados</th>
    <th>11 · Mi perfil</th>
    <th></th>
  </tr>
  <tr>
    <td><img src="capturas/socio-app/09-pase-qr.png" width="200" alt="Pase QR"></td>
    <td><img src="capturas/socio-app/10-comunicados.png" width="200" alt="Comunicados"></td>
    <td><img src="capturas/socio-app/11-mi-perfil.png" width="200" alt="Mi perfil"></td>
    <td></td>
  </tr>
</table>

---

## 5. API y pruebas automáticas

| # | Prueba | Resultado esperado | Resultado |
| --- | --- | --- | --- |
| 01 | Pruebas del back del socio (Spring Boot) | `./mvnw test` sin fallos | ✅ 149 de 149 |
| 02 | Pruebas del back del panel (Django) | `python manage.py test` sin fallos | ✅ 427 de 427 |
| 03 | Contenedores de Docker Compose | Los 5 servicios arriba y Mongo en estado *healthy* | ✅ |
| 04 | Nombres de los contenedores | `pikafit-admin-back`, `-usuario-back`, `-usuario-front`, `-admin-front` y `-mongo` | ✅ |
| 05 | Swagger de la API del socio: Coach IA y comunicados | Endpoints documentados y protegidos | ✅ |
| 06 | Swagger de la API del socio: máquinas y perfil | Endpoints documentados y protegidos | ✅ |

| 01 · Spring Boot: 149 pruebas | 02 · Django: 427 pruebas |
| --- | --- |
| ![Pruebas Spring Boot](capturas/pruebas/01-pruebas-spring-boot-149-ok.png) | ![Pruebas Django](capturas/pruebas/02-pruebas-django-427-ok.png) |

| 03 · Contenedores | 04 · Nombres de los contenedores |
| --- | --- |
| ![Docker Compose](capturas/pruebas/03-docker-compose-contenedores.png) | ![Nombres de los contenedores](capturas/pruebas/04-docker-nombres-contenedores.png) |

| 05 · Swagger: Coach IA y comunicados | 06 · Swagger: máquinas y perfil |
| --- | --- |
| ![Swagger Coach IA y comunicados](capturas/api/01-coach-ia-y-comunicados.png) | ![Swagger máquinas y perfil](capturas/api/02-maquinas-y-perfil.png) |
