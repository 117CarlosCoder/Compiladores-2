package com.compiladores.semantico.analizador;

import com.compiladores.ast.NodoAST;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.JerarquiaTipos;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.servicio.modelo.ErrorCompilacion;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
public class ContextoSemantico {

    private final TablaSimbolos tabla;
    private final JerarquiaTipos jerarquia;
    private final List<ErrorCompilacion> errores;
    private final TrazaSemantica traza = new TrazaSemantica();

    @Setter
    private String archivoActual;

    @Setter
    private Ambito ambitoActual;

    private Tipo tipoRetornoEsperado;
    private String claseActual;
    private boolean enConstructor = false;
    private int ciclosAnidados = 0;
    private int switchesAnidados = 0;

    public ContextoSemantico(TablaSimbolos tabla, List<ErrorCompilacion> errores) {
        this.tabla = tabla;
        this.jerarquia = tabla.getJerarquiaTipos();
        this.errores = errores;
        this.ambitoActual = tabla.getAmbitoGlobal();
    }

    public ContextoSemantico(JerarquiaTipos jerarquia, List<ErrorCompilacion> errores) {
        this.tabla = null;
        this.jerarquia = jerarquia;
        this.errores = errores;
    }

    public boolean enCiclo() {
        return ciclosAnidados > 0;
    }

    public boolean puedeRomper() {
        return ciclosAnidados > 0 || switchesAnidados > 0;
    }

    public void enCiclo(Runnable accion) {
        int antes = ciclosAnidados++;
        traza.escribirPasoEnTraza("[ciclosAnidados: " + antes + " -> " + ciclosAnidados + "]");
        try {
            accion.run();
        } finally {
            int saliendo = ciclosAnidados--;
            traza.escribirPasoEnTraza("[ciclosAnidados: " + saliendo + " -> " + ciclosAnidados + "]");
        }
    }

    public void enSwitch(Runnable accion) {
        int antes = switchesAnidados++;
        traza.escribirPasoEnTraza("[switchesAnidados: " + antes + " -> " + switchesAnidados + "]");
        try {
            accion.run();
        } finally {
            int saliendo = switchesAnidados--;
            traza.escribirPasoEnTraza("[switchesAnidados: " + saliendo + " -> " + switchesAnidados + "]");
        }
    }

    public void enClase(String nombreClase, Runnable accion) {
        String anterior = this.claseActual;
        this.claseActual = nombreClase;
        traza.escribirPasoEnTraza("[claseActual: " + anterior + " -> " + nombreClase + "]");
        try {
            accion.run();
        } finally {
            this.claseActual = anterior;
            traza.escribirPasoEnTraza("[claseActual: " + nombreClase + " -> " + anterior + "]");
        }
    }

    public void enSubrutina(Tipo tipoRetorno, boolean esConstructor, Runnable accion) {
        Tipo retornoAnterior = this.tipoRetornoEsperado;
        boolean constructorAnterior = this.enConstructor;
        this.tipoRetornoEsperado = tipoRetorno;
        this.enConstructor = esConstructor;
        traza.escribirPasoEnTraza("[tipoRetornoEsperado: " + retornoAnterior + " -> " + tipoRetorno + "]");
        try {
            accion.run();
        } finally {
            this.tipoRetornoEsperado = retornoAnterior;
            this.enConstructor = constructorAnterior;
            traza.escribirPasoEnTraza("[tipoRetornoEsperado: " + tipoRetorno + " -> " + retornoAnterior + "]");
        }
    }

    public void enAmbito(NodoAST nodo, Runnable accion) {
        Ambito anterior = this.ambitoActual;
        Ambito asociado = (tabla != null) ? tabla.obtenerAmbito(nodo) : null;
        String nombreAnterior = anterior != null ? anterior.getNombre() : "null";
        if (asociado != null) {
            this.ambitoActual = asociado;
            traza.abrirSeccionEnTraza("[ambitoActual: " + nombreAnterior + " -> " + asociado.getNombre() + "]");
        }
        try {
            accion.run();
        } finally {
            if (asociado != null) {
                traza.cerrarSeccionEnTraza();
                traza.escribirPasoEnTraza("[ambitoActual: " + asociado.getNombre() + " -> " + nombreAnterior + "]");
            }
            this.ambitoActual = anterior;
        }
    }

    public void error(NodoAST nodo, String mensaje) {
        if (nodo != null) {
            traza.escribirErrorEnTraza(nodo.getLinea(), mensaje);
            if (errores != null) {
                errores.add(new ErrorCompilacion(ErrorCompilacion.TIPO_SEMANTICO, archivoActual, nodo.getLinea(), nodo.getColumna(), mensaje));
            }
        }
    }
}
