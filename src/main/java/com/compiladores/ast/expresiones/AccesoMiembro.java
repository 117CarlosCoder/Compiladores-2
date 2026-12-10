package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

@Getter
public class AccesoMiembro extends Expresion {

    private final Expresion objeto;
    private final String miembro;

    public AccesoMiembro(Expresion objeto, String miembro, int linea, int columna) {
        super(linea, columna);
        this.objeto = objeto;
        this.miembro = miembro;
    }

}
