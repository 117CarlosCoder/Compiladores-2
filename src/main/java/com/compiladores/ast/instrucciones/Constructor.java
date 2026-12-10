package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class Constructor extends Instruccion {

    private final String visibilidad;
    private final String nombre;
    private final List<Parametro> parametros;
    private final Bloque ambito;

    public Constructor(String visibilidad, String nombre, List<Parametro> parametros, Bloque ambito, int linea, int columna) {
        super(linea, columna);
        this.visibilidad = visibilidad;
        this.nombre = nombre;
        this.parametros = parametros;
        this.ambito = ambito;
    }
}
