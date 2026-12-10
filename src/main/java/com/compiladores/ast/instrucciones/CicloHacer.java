package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class CicloHacer extends Instruccion {

    private final Bloque ambito;
    private final Expresion condicion;

    public CicloHacer(Bloque ambito, Expresion condicion, int linea, int columna) {
        super(linea, columna);
        this.ambito = ambito;
        this.condicion = condicion;
    }
}
