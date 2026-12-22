package com.compiladores.semantico.analizador;

import com.compiladores.semantico.tipos.JerarquiaTipos;
import com.compiladores.semantico.tipos.Tipo;

import static com.compiladores.semantico.analizador.VerificadorTipos.*;

public final class ReglasOperadores {

    private ReglasOperadores() {
    }

    public static Tipo tipoOperacionBinaria(String operador, Tipo izq, Tipo der, JerarquiaTipos jerarquia) {
        if (operador == null || izq == null || der == null) return null;

        return switch (operador) {
            case "+" -> tipoSuma(izq, der);
            case "-", "*", "/", "%" -> tipoAritmetica(izq, der);
            case "<", "<=", ">", ">=" -> tipoRelacional(izq, der);
            case "==", "!=" -> tipoIgualdad(izq, der, jerarquia);
            case "&&", "||" -> tipoLogica(izq, der);
            default -> null;
        };
    }

    public static Tipo tipoOperacionUnaria(String operador, Tipo operando) {
        if (operador == null || operando == null) return null;

        return switch (operador) {
            case "!" -> esBooleano(operando) ? BOOLEANO : null;
            case "-", "+" -> esNumerico(operando) ? operando : null;
            default -> null;
        };
    }

    private static Tipo tipoSuma(Tipo izq, Tipo der) {
        if (esNumerico(izq) && esNumerico(der)) {
            return (esDecimal(izq) || esDecimal(der)) ? DECIMAL : ENTERO;
        }
        // Concatenación: CADENA + (CADENA | numérico | CARACTER), rechaza BOOLEANO
        if (esCadena(izq) && (esCadena(der) || esNumerico(der) || esCaracter(der))) {
            return CADENA;
        }
        if (esCadena(der) && (esNumerico(izq) || esCaracter(izq))) {
            return CADENA;
        }
        return null;
    }

    private static Tipo tipoAritmetica(Tipo izq, Tipo der) {
        if (esNumerico(izq) && esNumerico(der)) {
            return (esDecimal(izq) || esDecimal(der)) ? DECIMAL : ENTERO;
        }
        return null;
    }

    private static Tipo tipoRelacional(Tipo izq, Tipo der) {
        if ((esNumerico(izq) && esNumerico(der)) || (esCaracter(izq) && esCaracter(der))) {
            return BOOLEANO;
        }
        return null;
    }

    private static Tipo tipoIgualdad(Tipo izq, Tipo der, JerarquiaTipos jerarquia) {
        if (sonAsignables(izq, der, jerarquia) || sonAsignables(der, izq, jerarquia)) {
            return BOOLEANO;
        }
        return null;
    }

    private static Tipo tipoLogica(Tipo izq, Tipo der) {
        return (esBooleano(izq) && esBooleano(der)) ? BOOLEANO : null;
    }
}
