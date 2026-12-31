package com.compiladores.c3d.base;

import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.EntradaTipo;
import com.compiladores.semantico.tipos.JerarquiaTipos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AnalizadorPolimorfismoC3D {

    private AnalizadorPolimorfismoC3D() {
    }

    public static List<String> detectarClasesConHerencia(TablaSimbolos tabla) {
        List<String> resultado = new ArrayList<>();
        if (tabla == null) return resultado;
        JerarquiaTipos jer = tabla.getJerarquiaTipos();

        for (String clase : jer.getAmbitosTipos().keySet()) {
            String padre = jer.obtenerPadre(clase);
            if (padre != null && !padre.isBlank()) {
                agregarSinDuplicar(resultado, clase);
                String ancestro = padre;
                List<String> visitados = new ArrayList<>();
                while (ancestro != null && !visitados.contains(ancestro)) {
                    visitados.add(ancestro);
                    agregarSinDuplicar(resultado, ancestro);
                    ancestro = jer.obtenerPadre(ancestro);
                }
            }
        }
        return resultado;
    }

    public static Map<String, Map<Integer, String>> construirOverridesPorMetodo(List<AnalizadorPilaC3D.BloqueFuncion> bloques, List<String> clasesConHerencia, TablaSimbolos tabla) {
        Map<String, Map<Integer, String>> overridesPorMetodo = new HashMap<>();
        if (tabla == null || clasesConHerencia.isEmpty()) return overridesPorMetodo;

        Map<String, String> procPorClaseYFirma = indexarMetodosPorClase(bloques);
        JerarquiaTipos jer = tabla.getJerarquiaTipos();

        for (AnalizadorPilaC3D.BloqueFuncion b : bloques) {
            String claseDuena = extraerClaseDeMetodo(b.simbolo());
            if (claseDuena == null || !clasesConHerencia.contains(claseDuena)) continue;

            String firma = firmaMetodo(b.simbolo());
            Map<Integer, String> mapaSubclases = new LinkedHashMap<>();

            for (String candidata : clasesConHerencia) {
                if (candidata.equals(claseDuena) || !jer.esSubclaseDe(candidata, claseDuena)) continue;
                String etiqueta = resolverEnJerarquia(candidata, firma, jer, procPorClaseYFirma);
                if (etiqueta != null && !etiqueta.equals(b.nombre())) {
                    EntradaTipo et = tabla.getTablaTipos().buscarPorNombre(candidata);
                    if (et != null) {
                        mapaSubclases.put(et.getId(), etiqueta);
                    }
                }
            }
            if (!mapaSubclases.isEmpty()) {
                overridesPorMetodo.put(b.nombre(), mapaSubclases);
            }
        }
        return overridesPorMetodo;
    }

    private static void agregarSinDuplicar(List<String> lista, String valor) {
        if (!lista.contains(valor)) {
            lista.add(valor);
        }
    }

    private static Map<String, String> indexarMetodosPorClase(List<AnalizadorPilaC3D.BloqueFuncion> bloques) {
        Map<String, String> mapa = new HashMap<>();
        for (AnalizadorPilaC3D.BloqueFuncion b : bloques) {
            String clase = extraerClaseDeMetodo(b.simbolo());
            if (clase != null) {
                mapa.put(clase + "::" + firmaMetodo(b.simbolo()), b.nombre());
            }
        }
        return mapa;
    }

    private static String extraerClaseDeMetodo(Simbolo sym) {
        if (sym == null || sym.getCategoria() != CategoriaSimbolo.METODO) return null;
        if (sym.getAmbito() == null || !sym.getAmbito().startsWith("class:")) return null;
        return sym.getAmbito().substring("class:".length());
    }

    private static String resolverEnJerarquia(String clase, String firma, JerarquiaTipos jer, Map<String, String> procs) {
        String actual = clase;
        List<String> visitados = new ArrayList<>();
        while (actual != null && !visitados.contains(actual)) {
            visitados.add(actual);
            String etq = procs.get(actual + "::" + firma);
            if (etq != null) return etq;
            actual = jer.obtenerPadre(actual);
        }
        return null;
    }

    private static String firmaMetodo(Simbolo sym) {
        return sym.getNombre() + "(" + sym.getTiposParametros() + ")";
    }

    public static int calcularOffsetCampo(Operando opCampo, List<String> clasesConHerencia) {
        if (opCampo == null || opCampo.getSimbolo() == null) return 0;
        Simbolo s = opCampo.getSimbolo();
        int pos = Math.max(0, s.getPosicion());
        String amb = s.getAmbito();
        if (amb != null && amb.startsWith("class:")) {
            String clase = amb.substring("class:".length());
            if (clasesConHerencia != null && clasesConHerencia.contains(clase)) {
                return pos + 1;
            }
        }
        return pos;
    }

    public static int obtenerTamanioTipoCompuesto(String nombreTipo, TablaSimbolos tabla) {
        if (tabla == null || nombreTipo == null) return 1;
        EntradaTipo et = tabla.getTablaTipos().buscarPorNombre(nombreTipo);
        return (et != null && et.getTamanio() > 0) ? et.getTamanio() : 1;
    }
}
