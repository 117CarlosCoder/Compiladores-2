package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class LlamadaSuper extends Instruccion {

    private final List<Expresion> argumentos;

    public LlamadaSuper(List<Expresion> argumentos, int linea, int columna) {
        super(linea, columna);
        this.argumentos = argumentos;
    }
}
