package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

@Getter
public class OperacionBinaria extends Expresion {

    private final Expresion izquierda;
    private final String operador;
    private final Expresion derecha;

    public OperacionBinaria(Expresion izquierda, String operador, Expresion derecha, int linea, int columna) {
        super(linea, columna);
        this.izquierda = izquierda;
        this.operador = operador;
        this.derecha = derecha;
    }

}
