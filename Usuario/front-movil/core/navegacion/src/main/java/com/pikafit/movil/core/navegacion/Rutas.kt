package com.pikafit.movil.core.navegacion

import kotlinx.serialization.Serializable

/*
 * Rutas de la app, con tipo (sin textos sueltos): cada sección navega a otra usando estas clases, sin depender de
 * ella. Un grafo agrupa pantallas que comparten datos (los pasos de la recuperación comparten el correo).
 */

// Acceso (sin sesión)
@Serializable data object GrafoAcceso

@Serializable data object IniciarSesion

/** Recuperar la contraseña: correo → código → nueva contraseña. */
@Serializable data object GrafoRecuperacion

@Serializable data object RecuperarAcceso

@Serializable data object VerificarCodigo

@Serializable data object NuevaContrasena

@Serializable data object RecuperacionVencida

@Serializable data object ContrasenaActualizada

/** Activar la cuenta: correo y código → crear la contraseña. Llega con el correo desde el aviso del login. */
@Serializable data class GrafoActivacion(val correo: String = "")

@Serializable data object ActivarCuenta

@Serializable data object CrearContrasena

@Serializable data object ActivacionVencida

// Socio (con sesión)
@Serializable data object GrafoSocio

/** Clínicas afiliadas: el chequeo general. Es el inicio del socio. */
@Serializable data object Clinicas

/** Detalle de una clínica: cómo llegar, horario y qué llevar. */
@Serializable data class Clinica(val identificador: String)

/** Espacio del socio: solo con el chequeo general completo. Lleva la barra de secciones abajo. */
@Serializable data object GrafoEspacio

/** Rutina de hoy: lo que la IA recomienda de las rutinas de su sede. */
@Serializable data object Rutina

/** Mis resultados: los PDF del chequeo. */
@Serializable data object Resultados

/** Su pase QR para entrar al gimnasio. */
@Serializable data object Qr

/** Coach IA de nutrición. */
@Serializable data object Coach

/** Comunicados del gimnasio. ver: el que se abre desde una notificación (queda abierto y a la vista). */
@Serializable data class Comunicados(val ver: String? = null)

/** Mi perfil: datos, ficha, foto y contraseña. */
@Serializable data object Perfil
