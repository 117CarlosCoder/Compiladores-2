package com.compiladores.semantico.tipos;

import lombok.Getter;

import java.util.List;

@Getter
public enum TipoBase {
    ENTERO(true, "numerus (Pig) · entero (Y?) · int (Zetariano)", "numerus", "entero", "int", "ENTERO"),
    DECIMAL(true, "decimalis (Pig) · flotante (Y?) · double (Zetariano)", "decimalis", "flotante", "double", "DECIMAL"),
    CARACTER(true, "littera (Pig) · caracter (Y?) · char (Zetariano)", "littera", "caracter", "char", "CARACTER"),
    CADENA(true, "textum (Pig) · cadena (Y?) · String (Zetariano)", "textum", "cadena", "String", "CADENA"),
    BOOLEANO(true, "booleanus / bool (Pig) · bool (Y?) · boolean (Zetariano)", "booleanus", "bool", "boolean", "BOOLEANO"),
    VACIO(true, "void (Zetariano / Y? sin retorno)", "void", "VACIO"),
    NULO(false, null, "null", "NULO"),
    ESTRUCTURA(false, null),
    CLASE(false, null);

    private final boolean primitivo;
    private final String equivalencias;
    private final List<String> alias;

    TipoBase(boolean primitivo, String equivalencias, String... alias) {
        this.primitivo = primitivo;
        this.equivalencias = equivalencias;
        this.alias = List.of(alias);
    }

    public static TipoBase desdePalabra(String palabra) {
        for (TipoBase tipo : values()) {
            if (tipo.alias.contains(palabra)) {
                return tipo;
            }
        }
        return null;
    }
}
