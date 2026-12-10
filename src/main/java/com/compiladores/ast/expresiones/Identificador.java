package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

@Getter
public class Identificador extends Expresion {

    private final String nombre;

    public Identificador(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

}
