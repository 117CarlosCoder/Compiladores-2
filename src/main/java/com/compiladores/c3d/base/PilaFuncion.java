package com.compiladores.c3d.base;

import com.compiladores.semantico.tabla.Simbolo;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
public class PilaFuncion {

    private final String nombre;
    private final boolean esMain;
    private final boolean esMetodoOConstructor;
    private final String etiquetaSalida;

    private final Map<Simbolo, Integer> posicionesVariables = new HashMap<>();
    private final Map<Integer, Integer> posicionesTemporalesVivos = new HashMap<>();
    private final List<Integer> idsRetorno = new ArrayList<>();

    private int tamanio;

    public PilaFuncion(String nombre, boolean esMain, boolean esMetodoOConstructor) {
        this.nombre = nombre;
        this.esMain = esMain;
        this.esMetodoOConstructor = esMetodoOConstructor;
        this.etiquetaSalida = esMain ? "FIN" : ("RET_" + nombre);
        if (esMain) {
            this.tamanio = 0;
        } else if (esMetodoOConstructor) {
            this.tamanio = 3;
        } else {
            this.tamanio = 2;
        }
    }

    public int asignarVariable(Simbolo simbolo) {
        if (simbolo == null) return tamanio++;
        Integer existente = posicionesVariables.get(simbolo);
        if (existente != null) return existente;
        int pos = tamanio++;
        posicionesVariables.put(simbolo, pos);
        return pos;
    }

    public int obtenerPosicionVariable(Simbolo simbolo) {
        if (simbolo != null) {
            Integer pos = posicionesVariables.get(simbolo);
            if (pos != null) return pos;
        }
        return asignarVariable(simbolo);
    }

    public int asignarTemporalVivo(int numeroTemporal) {
        return posicionesTemporalesVivos.computeIfAbsent(numeroTemporal, k -> tamanio++);
    }

    public Integer obtenerPosicionTemporalVivo(int numeroTemporal) {
        return posicionesTemporalesVivos.get(numeroTemporal);
    }

    public void registrarIdRetorno(int idRetorno) {
        if (!idsRetorno.contains(idRetorno)) {
            idsRetorno.add(idRetorno);
        }
    }

    public int getTamanioSeguro() {
        return Math.max(1, tamanio);
    }
}
