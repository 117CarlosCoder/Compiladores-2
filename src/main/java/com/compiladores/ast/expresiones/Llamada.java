package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

import java.util.List;

@Getter
public class Llamada extends Expresion {

    private final Expresion funcion;
    private final List<Expresion> argumentos;

    public Llamada(Expresion funcion, List<Expresion> argumentos, int linea, int columna) {
        super(linea, columna);
        this.funcion = funcion;
        this.argumentos = argumentos;
    }

}
