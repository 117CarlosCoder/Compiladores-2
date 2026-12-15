package com.compiladores.semantico.tabla;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TablaSimbolos {

    @Getter
    private final Ambito ambitoGlobal = new Ambito("GLOBAL", null);

    @Getter
    private Ambito ambitoActual = ambitoGlobal;

    private final List<Simbolo> historial = new ArrayList<>();
    private final Map<String, Integer> contadoresAmbitos = new HashMap<>();

    public void entrarAmbito(String nombre) {
        ambitoActual = new Ambito(nombre, ambitoActual);
    }

    public void entrarAmbitoNumerado(String etiquetaLenguaje) {
        String padre = ambitoActual.getNombre();
        String base = "GLOBAL".equals(padre) ? etiquetaLenguaje : padre + "-" + etiquetaLenguaje;
        int numero = contadoresAmbitos.merge(base, 1, Integer::sum);
        entrarAmbito(numero == 1 ? base : base + "_" + numero);
    }

    public void salirAmbito() {
        if (ambitoActual.getPadre() != null) {
            ambitoActual = ambitoActual.getPadre();
        }
    }

    public String nombreAmbitoActual() {
        return ambitoActual.getNombre();
    }

    public boolean guardarEnAmbitoActual(Simbolo simbolo) {
        boolean agregado = ambitoActual.guardarEnMapaSimbolos(simbolo);
        if (agregado) historial.add(simbolo);
        return agregado;
    }

    public List<Simbolo> getHistorial() {
        return Collections.unmodifiableList(historial);
    }
}
