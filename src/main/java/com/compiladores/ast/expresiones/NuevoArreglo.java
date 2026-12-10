package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

import java.util.List;

@Getter
public class NuevoArreglo extends Expresion {

    private final String tipoBase;
    private final List<Expresion> dimensiones;

    public NuevoArreglo(String tipoBase, List<Expresion> dimensiones, int linea, int columna) {
        super(linea, columna);
        this.tipoBase = tipoBase;
        this.dimensiones = dimensiones;
    }
}
