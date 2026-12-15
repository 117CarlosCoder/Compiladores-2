package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

@Getter
public class CicloPara extends Instruccion {

    private final String etiqueta;
    private final Instruccion inicio;
    private final Expresion condicion;
    private final Instruccion paso;
    private final Bloque ambito;

    public CicloPara(String etiqueta, Instruccion inicio, Expresion condicion, Instruccion paso, Bloque ambito, int linea, int columna) {
        super(linea, columna);
        this.etiqueta = etiqueta;
        this.inicio = inicio;
        this.condicion = condicion;
        this.paso = paso;
        this.ambito = ambito;
    }
}
