package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class IncrementoDecremento extends Instruccion {

    private final Expresion destino;
    private final String operador;

    public IncrementoDecremento(Expresion destino, String operador, int linea, int columna) {
        super(linea, columna);
        this.destino = destino;
        this.operador = operador;
    }
}
