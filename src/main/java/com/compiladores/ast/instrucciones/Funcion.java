package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class Funcion extends Instruccion {

    private final String visibilidad;
    private final boolean override;
    private final String tipoRetorno;
    private final String nombre;
    private final List<Parametro> parametros;
    private final Bloque ambito;

    public Funcion(String visibilidad, boolean override, String tipoRetorno, String nombre, List<Parametro> parametros, Bloque ambito, int linea, int columna) {
        super(linea, columna);
        this.visibilidad = visibilidad;
        this.override = override;
        this.tipoRetorno = tipoRetorno;
        this.nombre = nombre;
        this.parametros = parametros;
        this.ambito = ambito;
    }
}
