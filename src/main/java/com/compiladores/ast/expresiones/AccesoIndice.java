package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

@Getter
public class AccesoIndice extends Expresion {

    private final Expresion arreglo;
    private final Expresion indice;

    public AccesoIndice(Expresion arreglo, Expresion indice, int linea, int columna) {
        super(linea, columna);
        this.arreglo = arreglo;
        this.indice = indice;
    }
}
