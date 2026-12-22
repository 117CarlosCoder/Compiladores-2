package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

@Getter
public class AccesoAtributo extends Expresion {

    private final Expresion objeto;
    private final String atributo;

    public AccesoAtributo(Expresion objeto, String atributo, int linea, int columna) {
        super(linea, columna);
        this.objeto = objeto;
        this.atributo = atributo;
    }

}
