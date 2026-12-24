package com.compiladores.semantico.tabla;

import com.compiladores.ast.NodoAST;
import com.compiladores.semantico.tipos.JerarquiaTipos;
import com.compiladores.semantico.tipos.TablaTipos;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class TablaSimbolos {

    @Getter
    private final Ambito ambitoGlobal = new Ambito("GLOBAL", null);

    @Getter
    private Ambito ambitoActual = ambitoGlobal;

    @Getter
    private final JerarquiaTipos jerarquiaTipos = new JerarquiaTipos();

    @Getter
    private final TablaTipos tablaTipos = new TablaTipos();

    private final Map<String, Integer> contadoresAmbitos = new HashMap<>();
    private final Map<NodoAST, Ambito>  ambitosPorNodo = new IdentityHashMap<>();
    private final Map<NodoAST, Simbolo> simbolosResueltos = new IdentityHashMap<>();

    public void asociarAmbito(NodoAST nodo, Ambito ambito) {
        if (nodo != null && ambito != null) {
            ambitosPorNodo.put(nodo, ambito);
        }
    }

    public Ambito obtenerAmbito(NodoAST nodo) {
        return ambitosPorNodo.get(nodo);
    }

    public void asociarSimbolo(NodoAST nodo, Simbolo simbolo) {
        if (nodo != null && simbolo != null) {
            simbolosResueltos.put(nodo, simbolo);
        }
    }

    public Simbolo obtenerSimboloResuelto(NodoAST nodo) {
        return simbolosResueltos.get(nodo);
    }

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
        return ambitoActual.guardarEnMapaSimbolos(simbolo);
    }

    public Map<String, Integer> getContadoresAmbitos() {
        return Collections.unmodifiableMap(contadoresAmbitos);
    }

    public Map<NodoAST, Ambito> getAmbitosPorNodo() {
        return Collections.unmodifiableMap(ambitosPorNodo);
    }

    public List<Simbolo> obtenerTodosLosSimbolos() {
        List<Simbolo> todos = new ArrayList<>();
        ambitoGlobal.recolectarSimbolos(todos);
        return Collections.unmodifiableList(todos);
    }
}
