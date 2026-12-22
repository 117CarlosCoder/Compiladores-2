package com.compiladores.semantico.tabla;

import com.compiladores.ast.instrucciones.TipoParametro;
import com.compiladores.semantico.tipos.Tipo;
import lombok.Getter;
import lombok.Setter;

import java.util.Collections;
import java.util.List;

@Getter
public class Simbolo {

    private final String nombre;
    private final CategoriaSimbolo categoria;
    private final Tipo tipo;
    private final String visibilidad;
    private final TipoParametro tipoParametro;
    private final List<Tipo> tiposParametros;
    private final String ambito;
    private final String archivo;
    private final int linea;
    private final int columna;

    @Setter
    private int id = -1;

    @Setter
    private int tipoId = -1;

    @Setter
    private List<Integer> idsTiposParametros = Collections.emptyList();

    @Setter
    private int posicion = -1;

    @Setter
    private int tamanio = 1;

    // Variables, arreglos, atributos, campos, clases y estructuras
    public Simbolo(String nombre, CategoriaSimbolo categoria, Tipo tipo, String visibilidad, String ambito, String archivo, int linea, int columna) {
        this(nombre, categoria, tipo, visibilidad, null, Collections.emptyList(), ambito, archivo, linea, columna);
    }

    // Parámetros
    public Simbolo(String nombre, Tipo tipo, TipoParametro tipoParametro, String ambito, String archivo, int linea, int columna) {
        this(nombre, CategoriaSimbolo.PARAMETRO, tipo, null, tipoParametro, Collections.emptyList(), ambito, archivo, linea, columna);
    }

    // Funciones, métodos y constructores
    public Simbolo(String nombre, CategoriaSimbolo categoria, Tipo tipo, String visibilidad, List<Tipo> tiposParametros, String ambito, String archivo, int linea, int columna) {
        this(nombre, categoria, tipo, visibilidad, null, tiposParametros, ambito, archivo, linea, columna);
    }

    private Simbolo(String nombre, CategoriaSimbolo categoria, Tipo tipo, String visibilidad, TipoParametro tipoParametro, List<Tipo> tiposParametros, String ambito, String archivo, int linea, int columna) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.tipo = tipo;
        this.visibilidad = visibilidad;
        this.tipoParametro = tipoParametro;
        this.tiposParametros = tiposParametros != null ? List.copyOf(tiposParametros) : Collections.emptyList();
        this.ambito = ambito;
        this.archivo = archivo;
        this.linea = linea;
        this.columna = columna;
    }

    public String getIdentificador() {
        boolean tieneParametros = categoria == CategoriaSimbolo.METODO || categoria == CategoriaSimbolo.CONSTRUCTOR || categoria == CategoriaSimbolo.FUNCION;
        if (!tieneParametros) return nombre;

        StringBuilder sb = new StringBuilder(nombre).append("(");
        for (int i = 0; i < tiposParametros.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(tiposParametros.get(i));
        }
        return sb.append(")").toString();
    }
}
