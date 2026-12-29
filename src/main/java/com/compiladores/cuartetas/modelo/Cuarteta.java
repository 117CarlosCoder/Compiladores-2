package com.compiladores.cuartetas.modelo;

public record Cuarteta(
        OpCuarteta op,
        Operando arg1,
        Operando arg2,
        Operando resultado
) {
    public static final String VACIO = "";

    public String arg1Texto() {
        return formatear(arg1);
    }

    public String arg2Texto() {
        return formatear(arg2);
    }

    public String resultadoTexto() {
        return formatear(resultado);
    }

    @Override
    public String toString() {
        return "(" + op.getSimbolo() + ", " + arg1Texto() + ", " + arg2Texto() + ", " + resultadoTexto() + ")";
    }

    private static String formatear(Operando valor) {
        return (valor == null) ? VACIO : valor.toString();
    }
}
