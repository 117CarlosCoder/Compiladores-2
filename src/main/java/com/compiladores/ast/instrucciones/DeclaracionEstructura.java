package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class DeclaracionEstructura extends Instruccion {

    private final String nombre;
    private final List<Instruccion> campos;

    public DeclaracionEstructura(String nombre, List<Instruccion> campos, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.campos = campos;
    }
}
