package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class CondicionalSi extends Instruccion {

    private final String etiqueta;
    private final String etiquetaSino;
    private final Expresion condicion;
    private final Bloque entonces;
    private final List<CondicionalSi> sinoSi;
    private final Bloque sino;

    public CondicionalSi(String etiqueta, String etiquetaSino, Expresion condicion, Bloque entonces,
                         List<CondicionalSi> sinoSi, Bloque sino, int linea, int columna) {
        super(linea, columna);
        this.etiqueta = etiqueta;
        this.etiquetaSino = etiquetaSino;
        this.condicion = condicion;
        this.entonces = entonces;
        this.sinoSi = sinoSi;
        this.sino = sino;
    }

}
