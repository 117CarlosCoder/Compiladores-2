package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class CicloHacer extends Instruccion {

    private final String etiqueta;
    private final Bloque ambito;
    private final Expresion condicion;

    public CicloHacer(String etiqueta, Bloque ambito, Expresion condicion, int linea, int columna) {
        super(linea, columna);
        this.etiqueta = etiqueta;
        this.ambito = ambito;
        this.condicion = condicion;
    }
}
