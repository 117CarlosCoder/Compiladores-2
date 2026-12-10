package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class CicloMientras extends Instruccion {

    private final Expresion condicion;
    private final Bloque ambito;

    public CicloMientras(Expresion condicion, Bloque ambito, int linea, int columna) {
        super(linea, columna);
        this.condicion = condicion;
        this.ambito = ambito;
    }
}
