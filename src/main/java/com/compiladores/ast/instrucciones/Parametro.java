package com.compiladores.ast.instrucciones;

import com.compiladores.ast.NodoAST;
import lombok.Getter;

@Getter
public class Parametro extends NodoAST {

    private final String tipo;
    private final String nombre;
    private final String tipoParametro;

    public Parametro(String tipo, String nombre, String tipoParametro, int linea, int columna) {
        super(linea, columna);
        this.tipo = tipo;
        this.nombre = nombre;
        this.tipoParametro = tipoParametro;
    }
}
