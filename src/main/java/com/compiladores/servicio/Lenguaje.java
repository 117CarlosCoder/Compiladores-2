package com.compiladores.servicio;

import lombok.Getter;

@Getter
public enum Lenguaje {
    PIG_LATIN(".pig", "Pig Latin (.pig)"),
    ZETARIANO(".z", "Zetariano (.z)"),
    Y(".y", "Y? (.y)");

    private final String extension;
    private final String etiqueta;

    Lenguaje(String extension, String etiqueta) {
        this.extension = extension;
        this.etiqueta = etiqueta;
    }

    public static Lenguaje desdeExtension(String nombreArchivo) {
        if (nombreArchivo == null) return null;
        String lower = nombreArchivo.toLowerCase();
        for (Lenguaje l : values()) {
            if (lower.endsWith(l.extension)) return l;
        }
        return null;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
