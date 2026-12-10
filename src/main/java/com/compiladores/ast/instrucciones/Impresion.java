package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class Impresion extends Instruccion {

    private final List<Expresion> expresiones;
    private final boolean saltoLinea;

    public Impresion(List<Expresion> expresiones, boolean saltoLinea, int linea, int columna) {
        super(linea, columna);
        this.expresiones = expresiones;
        this.saltoLinea = saltoLinea;
    }

}
