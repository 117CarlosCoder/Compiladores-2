package com.compiladores.riscv.base;

import java.util.LinkedHashMap;
import java.util.Map;

public class DatosRiscV {

    private final Map<Float, String> flotantes = new LinkedHashMap<>();
    private final Map<String, String> cadenas = new LinkedHashMap<>();
    private int contadorFlotantes = 0;
    private int contadorCadenas = 0;

    public String registrarCadena(String texto) {
        String limpio = decodificarEscapes(texto);
        String existente = cadenas.get(limpio);
        if (existente != null) return existente;
        String etq = "str_" + (contadorCadenas++);
        cadenas.put(limpio, etq);
        return etq;
    }

    public String registrarFlotante(float valor) {
        String existente = flotantes.get(valor);
        if (existente != null) return existente;
        String etq = "flt_" + (contadorFlotantes++);
        flotantes.put(valor, etq);
        return etq;
    }

    public String construirSeccionData() {
        StringBuilder sb = new StringBuilder(".data\n");
        if (!flotantes.isEmpty()) {
            sb.append("    .align 2\n");
            for (Map.Entry<Float, String> e : flotantes.entrySet()) {
                sb.append(e.getValue()).append(": .float ").append(e.getKey()).append("\n");
            }
        }
        for (Map.Entry<String, String> e : cadenas.entrySet()) {
            sb.append(e.getValue()).append(": .asciz \"").append(escaparParaAsm(e.getKey())).append("\"\n");
        }
        return sb.toString();
    }

    private static String decodificarEscapes(String texto) {
        if (texto == null || texto.indexOf('\\') < 0) return texto != null ? texto : "";
        StringBuilder sb = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '\\' && i + 1 < texto.length()) {
                char sig = texto.charAt(++i);
                switch (sig) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case 'r' -> sb.append('\r');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default -> { sb.append('\\'); sb.append(sig); }
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String escaparParaAsm(String texto) {
        StringBuilder sb = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                case '\n' -> sb.append("\\n");
                case '\t' -> sb.append("\\t");
                case '\r' -> sb.append("\\r");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
