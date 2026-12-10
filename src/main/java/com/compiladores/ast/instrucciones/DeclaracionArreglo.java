package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class DeclaracionArreglo extends Instruccion {

    private final String visibilidad;
    private final String tipo;
    private final String nombre;
    private final List<Expresion> dimensiones;
    private final Expresion valorInicial;

    public DeclaracionArreglo(String visibilidad, String tipo, String nombre, List<Expresion> dimensiones, Expresion valorInicial, int linea, int columna) {
        super(linea, columna);
        this.visibilidad = visibilidad;
        this.tipo = tipo;
        this.nombre = nombre;
        this.dimensiones = dimensiones;
        this.valorInicial = valorInicial;
    }
}
