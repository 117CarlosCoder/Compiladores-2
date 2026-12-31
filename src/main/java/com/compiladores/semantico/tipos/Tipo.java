package com.compiladores.semantico.tipos;

import lombok.Getter;

import java.util.Objects;

@Getter
public class Tipo {

    private final TipoBase base;
    private final String nombreTipo;
    private final int dimensiones;

    public Tipo(TipoBase base, String nombreTipo, int dimensiones) {
        this.base = base;
        this.nombreTipo = nombreTipo;
        this.dimensiones = Math.max(0, dimensiones);
    }

    public static Tipo clase(String nombreClase) {
        return new Tipo(TipoBase.CLASE, nombreClase, 0);
    }

    public static Tipo estructura(String nombreEstructura) {
        return new Tipo(TipoBase.ESTRUCTURA, nombreEstructura, 0);
    }

    public static Tipo desdeTexto(String texto) {
        return desdeTexto(texto, 0);
    }

    public static Tipo desdeTexto(String texto, int dimensionesExtra) {
        if (texto == null || texto.isBlank()) return null;

        String limpio = texto.trim();
        int dims = Math.max(0, dimensionesExtra);
        while (limpio.endsWith("[]")) {
            dims++;
            limpio = limpio.substring(0, limpio.length() - 2).trim();
        }

        TipoBase baseDetectada = TipoBase.desdePalabra(limpio);
        if (baseDetectada != null) {
            return new Tipo(baseDetectada, null, dims);
        }
        return new Tipo(TipoBase.CLASE, limpio, dims);
    }

    public boolean esEntero() {
        return dimensiones == 0 && base == TipoBase.ENTERO;
    }

    public boolean esDecimal() {
        return dimensiones == 0 && base == TipoBase.DECIMAL;
    }

    public boolean esCadena() {
        return dimensiones == 0 && base == TipoBase.CADENA;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tipo otro)) return false;
        return dimensiones == otro.dimensiones
                && base == otro.base
                && Objects.equals(nombreTipo, otro.nombreTipo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(base, nombreTipo, dimensiones);
    }

    @Override
    public String toString() {
        String raiz = (nombreTipo != null) ? nombreTipo : base.name();
        return dimensiones > 0 ? raiz + "[]".repeat(dimensiones) : raiz;
    }
}
