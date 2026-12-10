package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

@Getter
public class OperacionUnaria extends Expresion {

    private final String operador;
    private final Expresion operando;

    public OperacionUnaria(String operador, Expresion operando, int linea, int columna) {
        super(linea, columna);
        this.operador = operador;
        this.operando = operando;
    }

}
