package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

@Getter
public class Literal extends Expresion {

    private final Object valor;
    private final String tipoLiteral;

    public Literal(Object valor, String tipoLiteral, int linea, int columna) {
        super(linea, columna);
        this.valor = valor;
        this.tipoLiteral = tipoLiteral;
    }

}
