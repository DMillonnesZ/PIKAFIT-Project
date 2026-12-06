package com.pikafit.usuario.sede.api;

/** Datos mínimos de una sede para mostrarla junto a otros datos (perfil, máquinas, clínicas). */
public record SedeResumen(String id, String identificador, String nombre) {
}
