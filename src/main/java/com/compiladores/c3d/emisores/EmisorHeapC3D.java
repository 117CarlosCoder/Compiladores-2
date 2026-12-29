package com.compiladores.c3d.emisores;

import com.compiladores.c3d.base.ContextoC3D;
import com.compiladores.c3d.base.PilaFuncion;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.EntradaTipo;

import java.util.ArrayList;
import java.util.List;

public final class EmisorHeapC3D {

    private final ContextoC3D ctx;

    public EmisorHeapC3D(ContextoC3D ctx) {
        this.ctx = ctx;
    }

    public void emitirNew(Cuarteta c, PilaFuncion pila) {
        String nombreTipo = c.arg1Texto();
        boolean tieneHerencia = ctx.esClaseConHerencia(nombreTipo);
        int tamBase = obtenerTamanioTipoCompuesto(nombreTipo);
        int tamTotal = tieneHerencia ? (tamBase + 1) : tamBase;

        String tBase = ctx.nuevoTemp();
        ctx.emitir(tBase + " = H;");

        if (tieneHerencia) {
            EntradaTipo et = ctx.getTabla().getTablaTipos().buscarPorNombre(nombreTipo);
            int idTipo = (et != null) ? et.getId() : 0;
            ctx.emitir("heap[(int)H] = " + idTipo + ";");
        }
        ctx.emitir("H = H + " + tamTotal + ";");

        inicializarCamposReferenciaANull(nombreTipo, tBase, tieneHerencia);
        ctx.guardarEnDestino(c.resultado(), tBase, pila);
    }

    public void emitirGetField(Cuarteta c, PilaFuncion pila) {
        String obj = ctx.cargarOperando(c.arg1(), pila);
        int offset = calcularOffsetCampo(c.arg2());

        String tDir = ctx.nuevoTemp();
        String tRes = ctx.obtenerTempDestinoDirecto(c.resultado(), pila);
        ctx.emitir(tDir + " = " + obj + " + " + offset + ";");
        ctx.emitir(tRes + " = heap[(int)" + tDir + "];");
        ctx.guardarSiNoFueDirecto(c.resultado(), tRes, pila);
    }

    public void emitirSetField(Cuarteta c, PilaFuncion pila) {
        String obj = ctx.cargarOperando(c.resultado(), pila);
        String val = ctx.cargarOperando(c.arg2(), pila);
        int offset = calcularOffsetCampo(c.arg1());

        String tDir = ctx.nuevoTemp();
        ctx.emitir(tDir + " = " + obj + " + " + offset + ";");
        ctx.emitir("heap[(int)" + tDir + "] = " + val + ";");
    }

    public void emitirArrNew(Cuarteta c, PilaFuncion pila) {
        String tam = ctx.cargarOperando(c.arg2(), pila);
        String tBase = ctx.nuevoTemp();
        ctx.emitir(tBase + " = H;");
        ctx.emitir("heap[(int)H] = " + tam + ";");
        ctx.emitir("H = H + 1;");

        boolean elemEsReferencia = c.arg1() != null && ctx.esTipoReferencia(c.arg1().getTipo());
        if (elemEsReferencia) {
            String tIdx = ctx.nuevoTemp();
            String lCond = ctx.nuevaEtiqueta();
            String lFin = ctx.nuevaEtiqueta();
            ctx.emitir(tIdx + " = 0;");
            ctx.emitirEtiqueta(lCond);
            ctx.emitir("if (" + tIdx + " >= " + tam + ") goto " + lFin + ";");
            ctx.emitir("heap[(int)H] = -1;");
            ctx.emitir("H = H + 1;");
            ctx.emitir(tIdx + " = " + tIdx + " + 1;");
            ctx.emitir("goto " + lCond + ";");
            ctx.emitirEtiqueta(lFin);
        } else {
            ctx.emitir("H = H + " + tam + ";");
        }
        ctx.guardarEnDestino(c.resultado(), tBase, pila);
    }

    public void emitirArrGet(Cuarteta c, PilaFuncion pila) {
        String arr = ctx.cargarOperando(c.arg1(), pila);
        String idx = ctx.cargarOperando(c.arg2(), pila);
        String t1 = ctx.nuevoTemp();
        String t2 = ctx.nuevoTemp();
        String tRes = ctx.obtenerTempDestinoDirecto(c.resultado(), pila);
        ctx.emitir(t1 + " = " + arr + " + 1;");
        ctx.emitir(t2 + " = " + t1 + " + " + idx + ";");
        ctx.emitir(tRes + " = heap[(int)" + t2 + "];");
        ctx.guardarSiNoFueDirecto(c.resultado(), tRes, pila);
    }

    public void emitirArrSet(Cuarteta c, PilaFuncion pila) {
        String val = ctx.cargarOperando(c.arg1(), pila);
        String idx = ctx.cargarOperando(c.arg2(), pila);
        String arr = ctx.cargarOperando(c.resultado(), pila);
        String t1 = ctx.nuevoTemp();
        String t2 = ctx.nuevoTemp();
        ctx.emitir(t1 + " = " + arr + " + 1;");
        ctx.emitir(t2 + " = " + t1 + " + " + idx + ";");
        ctx.emitir("heap[(int)" + t2 + "] = " + val + ";");
    }

    public void emitirArrLen(Cuarteta c, PilaFuncion pila) {
        String arr = ctx.cargarOperando(c.arg1(), pila);
        String tRes = ctx.obtenerTempDestinoDirecto(c.resultado(), pila);
        ctx.emitir(tRes + " = heap[(int)" + arr + "];");
        ctx.guardarSiNoFueDirecto(c.resultado(), tRes, pila);
    }

    private void inicializarCamposReferenciaANull(String nombreTipo, String tBase, boolean tieneHerencia) {
        TablaSimbolos tabla = ctx.getTabla();
        if (tabla == null) return;
        int extra = tieneHerencia ? 1 : 0;

        String actual = nombreTipo;
        List<String> visitados = new ArrayList<>();
        while (actual != null && !visitados.contains(actual)) {
            visitados.add(actual);
            Ambito amb = tabla.getJerarquiaTipos().obtenerAmbito(actual);
            if (amb != null) {
                for (Simbolo s : amb.getSimbolos().values()) {
                    boolean esCampo = s.getCategoria() == CategoriaSimbolo.ATRIBUTO
                            || s.getCategoria() == CategoriaSimbolo.CAMPO;
                    if (esCampo && ctx.esTipoReferencia(s.getTipo())) {
                        int offset = Math.max(0, s.getPosicion()) + extra;
                        String tDir = ctx.nuevoTemp();
                        ctx.emitir(tDir + " = " + tBase + " + " + offset + ";");
                        ctx.emitir("heap[(int)" + tDir + "] = -1;");
                    }
                }
            }
            actual = tabla.getJerarquiaTipos().obtenerPadre(actual);
        }
    }

    private int calcularOffsetCampo(Operando opCampo) {
        if (opCampo == null || opCampo.getSimbolo() == null) return 0;
        Simbolo s = opCampo.getSimbolo();
        int pos = Math.max(0, s.getPosicion());
        String amb = s.getAmbito();
        if (amb != null && amb.startsWith("class:")) {
            String clase = amb.substring("class:".length());
            if (ctx.esClaseConHerencia(clase)) {
                return pos + 1;
            }
        }
        return pos;
    }

    private int obtenerTamanioTipoCompuesto(String nombreTipo) {
        if (ctx.getTabla() == null || nombreTipo == null) return 1;
        EntradaTipo et = ctx.getTabla().getTablaTipos().buscarPorNombre(nombreTipo);
        return (et != null && et.getTamanio() > 0) ? et.getTamanio() : 1;
    }
}
