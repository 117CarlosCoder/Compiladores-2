package com.compiladores.semantico.tipos;

import lombok.Getter;
import lombok.Setter;

@Getter
public class EntradaTipo {

    private final int id;
    private final String nombre;
    private final Integer tipoBaseId;
    private final Integer dimension;
    private final Integer minimo;
    private final Integer maximo;
    private final String ambito;

    @Setter
    private Integer padreId;

    @Setter
    private int tamanio;

    public EntradaTipo(int id, String nombre, Integer tipoBaseId, Integer padreId,
                       Integer dimension, Integer minimo, Integer maximo, String ambito, int tamanio) {
        this.id = id;
        this.nombre = nombre;
        this.tipoBaseId = tipoBaseId;
        this.padreId = padreId;
        this.dimension = dimension;
        this.minimo = minimo;
        this.maximo = maximo;
        this.ambito = ambito;
        this.tamanio = tamanio;
    }

    public String textoO(Integer valor) {
        return valor != null ? String.valueOf(valor) : "—";
    }
}
