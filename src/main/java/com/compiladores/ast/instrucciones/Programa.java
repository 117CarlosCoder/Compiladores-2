package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class Programa extends Instruccion {

    private final String lenguaje;
    private final List<String> imports;
    private final List<Instruccion> globales;
    private final List<Instruccion> ambito;

    public Programa(String lenguaje, List<String> imports, List<Instruccion> globales, List<Instruccion> ambito, int linea, int columna) {
        super(linea, columna);
        this.lenguaje = lenguaje;
        this.imports = imports;
        this.globales = globales;
        this.ambito = ambito;
    }

}
