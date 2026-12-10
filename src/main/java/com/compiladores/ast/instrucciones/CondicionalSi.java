package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class CondicionalSi extends Instruccion {

    private final Expresion condicion;
    private final Bloque entonces;
    private final List<CondicionalSi> sinoSi;
    private final Bloque sino;

    public CondicionalSi(Expresion condicion, Bloque entonces, List<CondicionalSi> sinoSi, Bloque sino, int linea, int columna) {
        super(linea, columna);
        this.condicion = condicion;
        this.entonces = entonces;
        this.sinoSi = sinoSi;
        this.sino = sino;
    }

}
