package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.NodoAST;
import lombok.Getter;

import java.util.List;

@Getter
public class CasoSwitch extends NodoAST {

    private final Expresion valor;
    private final List<Instruccion> instrucciones;

    public CasoSwitch(Expresion valor, List<Instruccion> instrucciones, int linea, int columna) {
        super(linea, columna);
        this.valor = valor;
        this.instrucciones = instrucciones;
    }
}
