package com.compiladores.semantico.tabla;

import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public class Ambito {

    private final String nombre;
    private final Ambito padre;
    private final Map<String, Simbolo> simbolos = new LinkedHashMap<>();
    private final List<Ambito> hijos = new ArrayList<>();

    public Ambito(String nombre, Ambito padre) {
        this.nombre = nombre;
        this.padre = padre;
        if (padre != null) {
            padre.hijos.add(this);
        }
    }

    public void recolectarSimbolos(List<Simbolo> destino) {
        Simbolo retorno = null;
        for (Simbolo s : simbolos.values()) {
            if (s.getCategoria() == CategoriaSimbolo.RETORNO) {
                retorno = s;
            } else {
                destino.add(s);
            }
        }
        for (Ambito hijo : hijos) {
            hijo.recolectarSimbolos(destino);
        }
        if (retorno != null) {
            destino.add(retorno);
        }
    }

    public boolean guardarEnMapaSimbolos(Simbolo simbolo) {
        String clave = simbolo.getIdentificador();
        if (simbolos.containsKey(clave)) {
            return false;
        }
        simbolos.put(clave, simbolo);
        return true;
    }

    public Simbolo buscarEnActual(String identificador) {
        return simbolos.get(identificador);
    }

    public Simbolo buscar(String identificador) {
        Ambito actual = this;
        while (actual != null) {
            Simbolo encontrado = actual.simbolos.get(identificador);
            if (encontrado != null) return encontrado;
            actual = actual.padre;
        }
        return null;
    }

    public List<Simbolo> buscarPorNombreEnActual(String nombreBuscado) {
        List<Simbolo> resultado = new ArrayList<>();
        for (Simbolo s : simbolos.values()) {
            if (s.getNombre().equals(nombreBuscado)) {
                resultado.add(s);
            }
        }
        return resultado;
    }

    public List<Simbolo> buscarPorNombre(String nombreBuscado) {
        List<Simbolo> resultado = new ArrayList<>();
        Ambito actual = this;
        while (actual != null) {
            for (Simbolo s : actual.simbolos.values()) {
                if (s.getNombre().equals(nombreBuscado)) {
                    resultado.add(s);
                }
            }
            actual = actual.padre;
        }
        return resultado;
    }
}
