package com.compiladores.cuartetas.base;

import com.compiladores.ast.NodoAST;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.JerarquiaTipos;
import com.compiladores.semantico.tipos.Tipo;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

public class ContextoCuartetas {

    @Getter
    private final TablaSimbolos tabla;
    private final List<Cuarteta> cuartetas = new ArrayList<>();
    private final Deque<Operando> pilaFin = new ArrayDeque<>();
    private final Deque<Operando> pilaContinuar = new ArrayDeque<>();
    private final List<String> clasesConConstructorAutomatico = new ArrayList<>();

    @Getter
    @Setter
    private Ambito ambitoActual;

    @Getter
    private String claseActual;

    private int contadorTemporales = 1;
    private int contadorEtiquetas = 1;

    public ContextoCuartetas(TablaSimbolos tabla) {
        this.tabla = tabla;
        this.ambitoActual = tabla.getAmbitoGlobal();
    }

    public JerarquiaTipos getJerarquia() {
        return tabla.getJerarquiaTipos();
    }

    public Operando nuevoTemporal(Tipo tipo) {
        return Operando.temporal(contadorTemporales++, tipo);
    }

    public Operando nuevaEtiqueta() {
        return Operando.etiqueta("L" + (contadorEtiquetas++));
    }

    public void emitir(OpCuarteta op, Operando arg1, Operando arg2, Operando resultado) {
        cuartetas.add(new Cuarteta(op, arg1, arg2, resultado));
    }

    public void emitirEtiqueta(Operando etiqueta) {
        emitir(OpCuarteta.LABEL, null, null, etiqueta);
    }

    public void emitirSalto(Operando etiqueta) {
        emitir(OpCuarteta.GOTO, null, null, etiqueta);
    }

    public Operando etiquetaRomper() {
        return pilaFin.peek();
    }

    public Operando etiquetaContinuar() {
        return pilaContinuar.peek();
    }

    public void enAmbito(NodoAST nodo, Runnable accion) {
        Ambito anterior = this.ambitoActual;
        Ambito asociado = tabla.obtenerAmbito(nodo);
        if (asociado != null) {
            this.ambitoActual = asociado;
        }
        try {
            accion.run();
        } finally {
            this.ambitoActual = anterior;
        }
    }

    public void enClase(String nombreClase, Runnable accion) {
        String anterior = this.claseActual;
        this.claseActual = nombreClase;
        try {
            accion.run();
        } finally {
            this.claseActual = anterior;
        }
    }

    public void enCiclo(Operando etiquetaContinuar, Operando etiquetaFin, Runnable accion) {
        pilaContinuar.push(etiquetaContinuar);
        pilaFin.push(etiquetaFin);
        try {
            accion.run();
        } finally {
            pilaContinuar.pop();
            pilaFin.pop();
        }
    }

    public void enSwitch(Operando etiquetaFin, Runnable accion) {
        pilaFin.push(etiquetaFin);
        try {
            accion.run();
        } finally {
            pilaFin.pop();
        }
    }

    public void registrarConstructorAutomatico(String nombreClase) {
        if (nombreClase != null && !clasesConConstructorAutomatico.contains(nombreClase)) {
            clasesConConstructorAutomatico.add(nombreClase);
        }
    }

    public boolean tieneConstructorAutomatico(String nombreClase) {
        return nombreClase != null && clasesConConstructorAutomatico.contains(nombreClase);
    }

    public List<Cuarteta> obtenerCuartetas() {
        return Collections.unmodifiableList(cuartetas);
    }
}
