package com.compiladores.ast;

import lombok.Getter;

@Getter
public abstract class NodoAST {

    private final int linea;
    private final int columna;

    public NodoAST(int linea, int columna) {
        this.linea = linea;
        this.columna = columna;
    }
}
