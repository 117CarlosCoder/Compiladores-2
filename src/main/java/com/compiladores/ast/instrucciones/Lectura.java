package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class Lectura extends Instruccion {

    private final Expresion destino;

    public Lectura(Expresion destino, int linea, int columna) {
        super(linea, columna);
        this.destino = destino;
    }

}
