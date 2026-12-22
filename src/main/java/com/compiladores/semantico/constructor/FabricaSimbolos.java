package com.compiladores.semantico.constructor;

import com.compiladores.ast.instrucciones.*;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.Tipo;

import java.util.ArrayList;
import java.util.List;

public final class FabricaSimbolos {

    private FabricaSimbolos() {
    }

    public static Simbolo variable(DeclaracionVariable dv, CategoriaSimbolo categoria, String ambito, String archivo) {
        return new Simbolo(dv.getNombre(), categoria, Tipo.desdeTexto(dv.getTipo()), dv.getVisibilidad(),
                ambito, archivo, dv.getLinea(), dv.getColumna());
    }

    public static Simbolo arreglo(DeclaracionArreglo da, CategoriaSimbolo categoriaBase, String ambito, String archivo) {
        CategoriaSimbolo cat = (categoriaBase == CategoriaSimbolo.VARIABLE) ? CategoriaSimbolo.ARREGLO : categoriaBase;
        Tipo tipo = Tipo.desdeTexto(da.getTipo(), da.getDimensiones().size());
        return new Simbolo(da.getNombre(), cat, tipo, da.getVisibilidad(),
                ambito, archivo, da.getLinea(), da.getColumna());
    }

    public static Simbolo estructura(DeclaracionEstructura de, String ambito, String archivo) {
        return new Simbolo(de.getNombre(), CategoriaSimbolo.ESTRUCTURA, Tipo.estructura(de.getNombre()), null,
                ambito, archivo, de.getLinea(), de.getColumna());
    }

    public static Simbolo clase(DeclaracionClase dc, String archivo) {
        return new Simbolo(dc.getNombre(), CategoriaSimbolo.CLASE, Tipo.clase(dc.getNombre()), dc.getVisibilidad(),
                "GLOBAL", archivo, dc.getLinea(), dc.getColumna());
    }

    public static Simbolo constructor(Constructor cons, String ambito, String archivo) {
        return new Simbolo(cons.getNombre(), CategoriaSimbolo.CONSTRUCTOR, Tipo.clase(cons.getNombre()),
                cons.getVisibilidad(), extraerTipos(cons.getParametros()), ambito, archivo, cons.getLinea(), cons.getColumna());
    }

    public static Simbolo funcion(Funcion fn, CategoriaSimbolo categoria, String ambito, String archivo) {
        return new Simbolo(fn.getNombre(), categoria, Tipo.desdeTexto(fn.getTipoRetorno()),
                fn.getVisibilidad(), extraerTipos(fn.getParametros()), ambito, archivo, fn.getLinea(), fn.getColumna());
    }

    public static Simbolo parametro(Parametro p, String ambito, String archivo) {
        return new Simbolo(p.getNombre(), tipoDeParametro(p), p.getTipoParametro(),
                ambito, archivo, p.getLinea(), p.getColumna());
    }

    public static Simbolo retorno(Funcion fn, Tipo tipoRetorno, String ambito, String archivo) {
        return new Simbolo("return", CategoriaSimbolo.RETORNO, tipoRetorno, null,
                ambito, archivo, fn.getLinea(), fn.getColumna());
    }

    public static List<Tipo> extraerTipos(List<Parametro> parametros) {
        List<Tipo> tipos = new ArrayList<>();
        for (Parametro p : parametros) {
            tipos.add(tipoDeParametro(p));
        }
        return tipos;
    }

    public static Tipo tipoDeParametro(Parametro p) {
        Tipo tipo = Tipo.desdeTexto(p.getTipo());
        if (tipo != null && p.getTipoParametro() == TipoParametro.ARREGLO && tipo.getDimensiones() == 0) {
            return new Tipo(tipo.getBase(), tipo.getNombreTipo(), 1);
        }
        return tipo;
    }
}
