package com.pikafit.usuario;

import com.pikafit.usuario.ia.application.port.ModeloIa;
import java.util.ArrayList;
import java.util.List;

/** Gemini de mentira: responde lo que la prueba le indica y guarda cada pedido para revisarlo. */
public class IaDePrueba implements ModeloIa {

    private final List<Pedido> pedidos = new ArrayList<>();
    private boolean habilitado = true;
    private String respuesta = "";

    @Override
    public boolean habilitado() {
        return habilitado;
    }

    @Override
    public synchronized String generar(String version, String instrucciones, List<Turno> conversacion,
                                       List<Documento> documentos, double temperatura) {
        pedidos.add(new Pedido(instrucciones, List.copyOf(conversacion), List.copyOf(documentos), version));
        return respuesta;
    }

    public void responder(String texto) {
        this.respuesta = texto;
    }

    public void deshabilitar() {
        this.habilitado = false;
    }

    public synchronized List<Pedido> pedidos() {
        return List.copyOf(pedidos);
    }

    synchronized void reiniciar() {
        pedidos.clear();
        habilitado = true;
        respuesta = "";
    }

    /** version: el modelo de Gemini elegido (null: el configurado). */
    public record Pedido(String instrucciones, List<Turno> conversacion, List<Documento> documentos, String version) {
    }
}
