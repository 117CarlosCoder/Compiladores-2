package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class Retorno extends Instruccion {

    private final Expresion valor;

    public Retorno(Expresion valor, int linea, int columna) {
        super(linea, columna);
        this.valor = valor;
    }
}
