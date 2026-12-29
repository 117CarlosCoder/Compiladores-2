package com.compiladores.cuartetas.modelo;

import lombok.Getter;

@Getter
public enum OpCuarteta {
    // Aritméticas y unaria
    SUMA("+"),
    RESTA("-"),
    MULT("*"),
    DIV("/"),
    MOD("%"),
    MENOS("MENOS"),

    // Asignación
    ASIG("="),

    // Control de flujo y saltos condicionales (slide 07 / Libro del Dragón)
    LABEL("LABEL"),
    GOTO("GOTO"),
    IF_IGUAL("IF=="),
    IF_DIFERENTE("IF!="),
    IF_MENOR("IF<"),
    IF_MENOR_IGUAL("IF<="),
    IF_MAYOR("IF>"),
    IF_MAYOR_IGUAL("IF>="),

    // Arreglos (lectura =[], escritura []= con arg1=valor, arg2=índice, res=arreglo)
    ARR_NEW("ARR_NEW"),
    ARR_GET("=[]"),
    ARR_SET("[]="),
    ARR_LEN("ARR_LEN"),

    // Objetos y estructuras
    NEW("NEW"),
    GET_FIELD("GET_FIELD"),
    SET_FIELD("SET_FIELD"),

    // Subrutinas (PROC/ENDPROC con nombre en arg1)
    PROC("PROC"),
    ENDPROC("ENDPROC"),
    PARAM("PARAM"),
    CALL("CALL"),
    RETURN("RETURN"),

    // Entrada / salida
    PRINT("PRINT"),
    PRINTLN("PRINTLN"),
    READ("READ");

    private final String simbolo;

    OpCuarteta(String simbolo) {
        this.simbolo = simbolo;
    }

    public static OpCuarteta desdeAritmetico(String op) {
        return switch (op) {
            case "+" -> SUMA;
            case "-" -> RESTA;
            case "*" -> MULT;
            case "/" -> DIV;
            case "%" -> MOD;
            default -> throw new IllegalArgumentException("Operador aritmético no soportado: " + op);
        };
    }

    public static OpCuarteta desdeSaltoRelacional(String op) {
        return switch (op) {
            case "==" -> IF_IGUAL;
            case "!=" -> IF_DIFERENTE;
            case "<"  -> IF_MENOR;
            case "<=" -> IF_MENOR_IGUAL;
            case ">"  -> IF_MAYOR;
            case ">=" -> IF_MAYOR_IGUAL;
            default -> throw new IllegalArgumentException("Operador relacional no soportado: " + op);
        };
    }

    public static boolean esRelacional(String op) {
        return switch (op) {
            case "==", "!=", "<", "<=", ">", ">=" -> true;
            default -> false;
        };
    }

    public static boolean esLogico(String op) {
        return "&&".equals(op) || "||".equals(op);
    }
}
