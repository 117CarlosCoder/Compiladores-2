package com.compiladores.cuartetas;

import com.compiladores.semantico.analizador.VerificadorTipos;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;
import lombok.Getter;

@Getter
public class Operando {

    public enum Categoria {
        LITERAL,
        VARIABLE,
        TEMPORAL,
        CAMPO,
        SUBRUTINA,
        ETIQUETA,
        REFERENCIA
    }

    private final Categoria categoria;
    private final Object valor;
    private final Tipo tipo;
    private final Simbolo simbolo;
    private final String texto;

    private Operando(Categoria categoria, Object valor, Tipo tipo, Simbolo simbolo, String texto) {
        this.categoria = categoria;
        this.valor = valor;
        this.tipo = tipo;
        this.simbolo = simbolo;
        this.texto = texto;
    }

    public static Operando literal(Object valor, Tipo tipo) {
        return new Operando(Categoria.LITERAL, valor, tipo, null, null);
    }

    public static Operando entero(int valor) {
        return literal(valor, VerificadorTipos.ENTERO);
    }

    public static Operando booleano(boolean valor) {
        return literal(valor, VerificadorTipos.BOOLEANO);
    }

    public static Operando cadena(String valor) {
        return literal(valor, VerificadorTipos.CADENA);
    }

    public static Operando variable(Simbolo simbolo) {
        Tipo t = (simbolo != null) ? simbolo.getTipo() : null;
        String nombre = (simbolo != null) ? simbolo.getNombre() : "";
        return new Operando(Categoria.VARIABLE, null, t, simbolo, nombre);
    }

    public static Operando temporal(int numero, Tipo tipo) {
        return new Operando(Categoria.TEMPORAL, numero, tipo, null, "t" + numero);
    }

    public static Operando campo(Simbolo atributo) {
        Tipo t = (atributo != null) ? atributo.getTipo() : null;
        String nombre = (atributo != null) ? atributo.getNombre() : "";
        return new Operando(Categoria.CAMPO, null, t, atributo, nombre);
    }

    public static Operando subrutina(Simbolo simbolo, String etiqueta) {
        Tipo t = (simbolo != null) ? simbolo.getTipo() : null;
        return new Operando(Categoria.SUBRUTINA, null, t, simbolo, etiqueta);
    }

    public static Operando etiqueta(String nombre) {
        return new Operando(Categoria.ETIQUETA, null, null, null, nombre);
    }

    public static Operando referencia(String nombre, Tipo tipo) {
        return new Operando(Categoria.REFERENCIA, null, tipo, null, nombre);
    }

    public int getNumeroTemporal() {
        return (valor instanceof Integer n) ? n : -1;
    }

    @Override
    public String toString() {
        if (categoria == Categoria.LITERAL) {
            if (tipo != null && tipo.getBase() == TipoBase.CADENA) return "\"" + valor + "\"";
            if (tipo != null && tipo.getBase() == TipoBase.CARACTER) return "'" + valor + "'";
            if (tipo != null && tipo.getBase() == TipoBase.NULO) return "null";
            return String.valueOf(valor);
        }
        return texto != null ? texto : "";
    }
}
