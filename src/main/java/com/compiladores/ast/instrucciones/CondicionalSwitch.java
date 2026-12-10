package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class CondicionalSwitch extends Instruccion {

    private final Expresion expresion;
    private final List<CasoSwitch> casos;
    private final Bloque defecto;

    public CondicionalSwitch(Expresion expresion, List<CasoSwitch> casos, Bloque defecto, int linea, int columna) {
        super(linea, columna);
        this.expresion = expresion;
        this.casos = casos;
        this.defecto = defecto;
    }
}
