package com.compiladores.semantico.tipos;

import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class JerarquiaTipos {

    private final Map<String, Ambito> ambitosTipos = new LinkedHashMap<>();
    private final Map<String, String> padresClase = new HashMap<>();
    private final Map<String, String> paquetesTipos = new HashMap<>();

    public void registrarTipo(String nombreTipo, Ambito ambito) {
        if (nombreTipo != null && ambito != null) {
            ambitosTipos.put(nombreTipo, ambito);
        }
    }

    public void registrarPaquete(String nombreTipo, String paquete) {
        if (nombreTipo != null) {
            paquetesTipos.put(nombreTipo, paquete != null ? paquete : "");
        }
    }

    public String obtenerPaquete(String nombreTipo) {
        return paquetesTipos.getOrDefault(nombreTipo, "");
    }

    public boolean mismoPaquete(String claseA, String claseB) {
        if (claseA == null || claseB == null) return false;
        return obtenerPaquete(claseA).equals(obtenerPaquete(claseB));
    }

    public Ambito obtenerAmbito(String nombreTipo) {
        return ambitosTipos.get(nombreTipo);
    }

    public void registrarHerencia(String claseHija, String clasePadre) {
        if (claseHija != null && clasePadre != null && !clasePadre.isBlank()) {
            padresClase.put(claseHija, clasePadre);
        }
    }

    public String obtenerPadre(String nombreClase) {
        return padresClase.get(nombreClase);
    }

    public boolean esSubclaseDe(String posibleHija, String ancestro) {
        if (posibleHija == null || ancestro == null) return false;
        if (posibleHija.equals(ancestro)) return true;

        Set<String> visitados = new HashSet<>();
        String actual = padresClase.get(posibleHija);
        while (actual != null && visitados.add(actual)) {
            if (actual.equals(ancestro)) return true;
            actual = padresClase.get(actual);
        }
        return false;
    }

    public Simbolo buscarAtributo(String nombreTipo, String nombreAtributo) {
        Set<String> visitados = new HashSet<>();
        String actual = nombreTipo;
        while (actual != null && visitados.add(actual)) {
            Ambito amb = ambitosTipos.get(actual);
            if (amb != null) {
                Simbolo s = amb.buscarEnActual(nombreAtributo);
                if (s != null) return s;
            }
            actual = padresClase.get(actual);
        }
        return null;
    }

    public Map<String, Ambito> getAmbitosTipos() {
        return Collections.unmodifiableMap(ambitosTipos);
    }

    public Map<String, String> getPadresClase() {
        return Collections.unmodifiableMap(padresClase);
    }

    public List<Simbolo> buscarMetodos(String nombreTipo, String nombreMetodo) {
        List<Simbolo> resultado = new ArrayList<>();
        Set<String> visitados = new HashSet<>();
        String actual = nombreTipo;
        while (actual != null && visitados.add(actual)) {
            Ambito amb = ambitosTipos.get(actual);
            if (amb != null) {
                for (Simbolo s : amb.buscarPorNombreEnActual(nombreMetodo)) {
                    if (s.getCategoria() == CategoriaSimbolo.METODO) {
                        resultado.add(s);
                    }
                }
            }
            actual = padresClase.get(actual);
        }
        return resultado;
    }
}
