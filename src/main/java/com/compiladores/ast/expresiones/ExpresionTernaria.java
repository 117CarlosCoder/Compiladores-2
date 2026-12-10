package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

@Getter
public class ExpresionTernaria extends Expresion {

    private final Expresion condicion;
    private final Expresion siVerdadero;
    private final Expresion siFalso;

    public ExpresionTernaria(Expresion condicion, Expresion siVerdadero, Expresion siFalso, int linea, int columna) {
        super(linea, columna);
        this.condicion = condicion;
        this.siVerdadero = siVerdadero;
        this.siFalso = siFalso;
    }
}
