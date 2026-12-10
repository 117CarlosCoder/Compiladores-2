package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class DeclaracionVariable extends Instruccion {

    private final String visibilidad;
    private final String tipo;
    private final String nombre;
    private final Expresion valorInicial;

    public DeclaracionVariable(String visibilidad, String tipo, String nombre, Expresion valorInicial, int linea, int columna) {
        super(linea, columna);
        this.visibilidad = visibilidad;
        this.tipo = tipo;
        this.nombre = nombre;
        this.valorInicial = valorInicial;
    }
}
