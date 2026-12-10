package com.compiladores.ast.instrucciones;

import com.compiladores.ast.Instruccion;
import lombok.Getter;

import java.util.List;

@Getter
public class DeclaracionClase extends Instruccion {

    private final String visibilidad;
    private final String nombre;
    private final String nombrePadre;
    private final List<Instruccion> atributos;
    private final List<Constructor> constructores;
    private final List<Funcion> metodos;

    public DeclaracionClase(String visibilidad, String nombre, String nombrePadre, List<Instruccion> atributos, List<Constructor> constructores, List<Funcion> metodos, int linea, int columna) {
        super(linea, columna);
        this.visibilidad = visibilidad;
        this.nombre = nombre;
        this.nombrePadre = nombrePadre;
        this.atributos = atributos;
        this.constructores = constructores;
        this.metodos = metodos;
    }
}
