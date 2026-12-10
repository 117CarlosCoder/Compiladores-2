package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class InstruccionExpresion extends Instruccion {

    private final Expresion expresion;

    public InstruccionExpresion(Expresion expresion, int linea, int columna) {
        super(linea, columna);
        this.expresion = expresion;
    }

}
