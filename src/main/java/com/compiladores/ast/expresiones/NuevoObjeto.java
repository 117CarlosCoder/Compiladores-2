package com.compiladores.ast.expresiones;

import com.compiladores.ast.Expresion;
import lombok.Getter;

import java.util.List;

@Getter
public class NuevoObjeto extends Expresion {

    private final String nombreClase;
    private final List<Expresion> argumentos;

    public NuevoObjeto(String nombreClase, List<Expresion> argumentos, int linea, int columna) {
        super(linea, columna);
        this.nombreClase = nombreClase;
        this.argumentos = argumentos;
    }

}
