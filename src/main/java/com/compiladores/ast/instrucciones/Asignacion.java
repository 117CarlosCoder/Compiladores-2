package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class Asignacion extends Instruccion {

    private final Expresion destino;
    private final String operador;
    private final Expresion valor;

    public Asignacion(Expresion destino, String operador, Expresion valor, int linea, int columna) {
        super(linea, columna);
        this.destino = destino;
        this.operador = operador;
        this.valor = valor;
    }
}
