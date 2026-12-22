package com.compiladores.servicio.modelo;

public record ErrorCompilacion(
        String tipo,
        String archivo,
        int linea,
        int columna,
        String descripcion
) {
    public static final String TIPO_LEXICO = "Léxico";
    public static final String TIPO_SINTACTICO = "Sintáctico";
    public static final String TIPO_SEMANTICO = "Semántico";
    public static final String TIPO_IMPORT = "Import";
    public static final String TIPO_SISTEMA = "Sistema";

    @Override
    public String toString() {
        String ubicacion = linea > 0 ? String.format("%s %d:%d", archivo, linea, columna) : archivo;
        return String.format("[%s %s] %s", tipo, ubicacion, descripcion);
    }
}
