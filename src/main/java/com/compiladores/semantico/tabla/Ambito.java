package com.compiladores.semantico.tabla;

import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
public class Ambito {

    private final String nombre;
    private final Ambito padre;
    private final Map<String, Simbolo> simbolos = new LinkedHashMap<>();

    public Ambito(String nombre, Ambito padre) {
        this.nombre = nombre;
        this.padre = padre;
    }

    public boolean guardarEnMapaSimbolos(Simbolo simbolo) {
        String clave = simbolo.getIdentificador();
        if (simbolos.containsKey(clave)) {
            return false;
        }
        simbolos.put(clave, simbolo);
        return true;
    }
}
