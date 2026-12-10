package com.compiladores.ast;

public abstract class Instruccion extends NodoAST {

    public Instruccion(int linea, int columna) {
        super(linea, columna);
    }
}
