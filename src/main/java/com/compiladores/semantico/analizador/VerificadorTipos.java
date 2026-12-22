package com.compiladores.semantico.analizador;

import com.compiladores.semantico.tipos.JerarquiaTipos;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

import java.util.Objects;

public final class VerificadorTipos {

    public static final Tipo ENTERO = new Tipo(TipoBase.ENTERO, null, 0);
    public static final Tipo DECIMAL = new Tipo(TipoBase.DECIMAL, null, 0);
    public static final Tipo CARACTER = new Tipo(TipoBase.CARACTER, null, 0);
    public static final Tipo CADENA = new Tipo(TipoBase.CADENA, null, 0);
    public static final Tipo BOOLEANO = new Tipo(TipoBase.BOOLEANO, null, 0);
    public static final Tipo VACIO = new Tipo(TipoBase.VACIO, null, 0);
    public static final Tipo NULO = new Tipo(TipoBase.NULO, null, 0);

    private VerificadorTipos() {
    }

    public static boolean esEntero(Tipo t) {
        return t != null && t.getDimensiones() == 0 && t.getBase() == TipoBase.ENTERO;
    }

    public static boolean esDecimal(Tipo t) {
        return t != null && t.getDimensiones() == 0 && t.getBase() == TipoBase.DECIMAL;
    }

    public static boolean esNumerico(Tipo t) {
        return esEntero(t) || esDecimal(t);
    }

    public static boolean esBooleano(Tipo t) {
        return t != null && t.getDimensiones() == 0 && t.getBase() == TipoBase.BOOLEANO;
    }

    public static boolean esCadena(Tipo t) {
        return t != null && t.getDimensiones() == 0 && t.getBase() == TipoBase.CADENA;
    }

    public static boolean esCaracter(Tipo t) {
        return t != null && t.getDimensiones() == 0 && t.getBase() == TipoBase.CARACTER;
    }

    public static boolean esNulo(Tipo t) {
        return t != null && t.getBase() == TipoBase.NULO;
    }

    public static boolean esArreglo(Tipo t) {
        return t != null && t.getDimensiones() > 0;
    }

    public static boolean esCompuesto(Tipo t) {
        return t != null && t.getDimensiones() == 0
                && (t.getBase() == TipoBase.CLASE || t.getBase() == TipoBase.ESTRUCTURA);
    }

    public static boolean sonAsignables(Tipo destino, Tipo origen, JerarquiaTipos jerarquia) {
        if (destino == null || origen == null) return false;
        if (mismoTipo(destino, origen)) return true;

        // Promoción numérica implícita: ENTERO -> DECIMAL
        if (esDecimal(destino) && esEntero(origen)) return true;

        // NULO es compatible con referencias (clases, estructuras, cadenas y arreglos)
        if (esNulo(origen) && (esCompuesto(destino) || esCadena(destino) || esArreglo(destino))) {
            return true;
        }

        // Polimorfismo: Subclase -> Superclase
        if (esCompuesto(destino) && esCompuesto(origen) && jerarquia != null) {
            return jerarquia.esSubclaseDe(origen.getNombreTipo(), destino.getNombreTipo());
        }

        return false;
    }

    private static boolean mismoTipo(Tipo a, Tipo b) {
        if (a.getDimensiones() != b.getDimensiones()) return false;
        if (a.getBase() == b.getBase() && Objects.equals(a.getNombreTipo(), b.getNombreTipo())) {
            return true;
        }
        // Un tipo compuesto declarado en texto (CLASE) coincide con su ESTRUCTURA por nombre
        boolean ambosCompuestos = (a.getBase() == TipoBase.CLASE || a.getBase() == TipoBase.ESTRUCTURA)
                && (b.getBase() == TipoBase.CLASE || b.getBase() == TipoBase.ESTRUCTURA);
        return ambosCompuestos && Objects.equals(a.getNombreTipo(), b.getNombreTipo());
    }
}
