package com.compiladores.semantico.tabla;

import com.compiladores.semantico.tipos.JerarquiaTipos;

import java.util.HashSet;
import java.util.Set;

public class AsignadorPosiciones {

    public void asignar(TablaSimbolos tabla) {
        if (tabla == null) return;
        asignarEnAmbito(tabla.getAmbitoGlobal(), new int[]{0}, tabla.getJerarquiaTipos());
    }

    private void asignarEnAmbito(Ambito amb, int[] contador, JerarquiaTipos jerarquia) {
        String nombre = amb.getNombre();

        if (nombre.startsWith("class:")) {
            String clase = nombre.substring("class:".length());
            int posAtributo = contarAtributosHeredados(clase, jerarquia);
            for (Simbolo s : amb.getSimbolos().values()) {
                if (s.getCategoria() == CategoriaSimbolo.ATRIBUTO) {
                    s.setPosicion(posAtributo++);
                }
            }
            for (Ambito hijo : amb.getHijos()) {
                asignarEnAmbito(hijo, new int[]{0}, jerarquia);
            }
            return;
        }

        if (nombre.startsWith("struct:")) {
            int posCampo = 0;
            for (Simbolo s : amb.getSimbolos().values()) {
                if (s.getCategoria() == CategoriaSimbolo.CAMPO) {
                    s.setPosicion(posCampo++);
                }
            }
            return;
        }

        int[] contadorLocal = esInicioSubrutina(amb) ? new int[]{0} : contador;
        for (Simbolo s : amb.getSimbolos().values()) {
            if (esDatoLocalOGlobal(s.getCategoria())) {
                s.setPosicion(contadorLocal[0]++);
            }
        }
        for (Ambito hijo : amb.getHijos()) {
            asignarEnAmbito(hijo, contadorLocal, jerarquia);
        }
    }

    private int contarAtributosHeredados(String nombreClase, JerarquiaTipos jerarquia) {
        int total = 0;
        Set<String> visitados = new HashSet<>();
        visitados.add(nombreClase);

        String actual = jerarquia.obtenerPadre(nombreClase);
        while (actual != null && visitados.add(actual)) {
            Ambito ambPadre = jerarquia.obtenerAmbito(actual);
            if (ambPadre != null) {
                for (Simbolo s : ambPadre.getSimbolos().values()) {
                    if (s.getCategoria() == CategoriaSimbolo.ATRIBUTO) {
                        total++;
                    }
                }
            }
            actual = jerarquia.obtenerPadre(actual);
        }
        return total;
    }

    private boolean esInicioSubrutina(Ambito amb) {
        String nombre = amb.getNombre();
        Ambito padre = amb.getPadre();
        if (padre == null) return false;
        if (nombre.startsWith("function:") && "GLOBAL".equals(padre.getNombre())) {
            return true;
        }
        return (nombre.startsWith("method:") || nombre.startsWith("constructor:"))
                && padre.getNombre().startsWith("class:");
    }

    private boolean esDatoLocalOGlobal(CategoriaSimbolo categoria) {
        return categoria == CategoriaSimbolo.VARIABLE
                || categoria == CategoriaSimbolo.ARREGLO
                || categoria == CategoriaSimbolo.PARAMETRO;
    }
}
