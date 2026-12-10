package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class Bloque extends Instruccion {

    private final List<Instruccion> instrucciones;

    public Bloque(List<Instruccion> instrucciones, int linea, int columna) {
        super(linea, columna);
        this.instrucciones = instrucciones;
    }

}
