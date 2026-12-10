package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class ControlCiclo extends Instruccion {

    private final String tipo;

    public ControlCiclo(String tipo, int linea, int columna) {
        super(linea, columna);
        this.tipo = tipo;
    }

}
