package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

import java.util.List;

@Getter
public class ListaValores extends Expresion {

    private final List<Expresion> elementos;

    public ListaValores(List<Expresion> elementos, int linea, int columna) {
        super(linea, columna);
        this.elementos = elementos;
    }

}
