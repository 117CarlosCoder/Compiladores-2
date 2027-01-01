package com.compiladores.riscv.emisores;

import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.riscv.base.ContextoRiscV;
import com.compiladores.riscv.base.MarcoRiscV;
import com.compiladores.riscv.base.MemoriaRiscV;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.Tipo;

import java.util.List;
import java.util.Map;

public final class EmisorLlamadasRiscV {

    private final ContextoRiscV ctx;
    private final MemoriaRiscV mem;

    public EmisorLlamadasRiscV(ContextoRiscV ctx) {
        this.ctx = ctx;
        this.mem = ctx.getMemoria();
    }

    public void emitirPrologo(MarcoRiscV marco) {
        int tam = marco.getTamanoMarco();
        mem.ajustarSp(-tam);
        mem.acceso("sw", "s0", "sp", tam - 4);
        mem.acceso("sw", "ra", "sp", tam - 8);
        mem.fijarFramePointer(tam - 4);

        List<Integer> offsetsParams = marco.getOffsetsParametros();
        for (int i = 0; i < offsetsParams.size(); i++) {
            int destino = offsetsParams.get(i);
            if (i < 8) {
                mem.acceso("sw", "a" + i, "s0", destino);
            } else {
                mem.acceso("lw", "t0", "s0", 4 + (i - 8) * 4);
                mem.acceso("sw", "t0", "s0", destino);
            }
        }
    }

    public void emitirEpilogo(MarcoRiscV marco) {
        ctx.emitirEtiqueta(marco.getEtiquetaSalida());
        if (marco.isEsMain()) {
            ctx.emitir("li a7, 10");
            ctx.emitir("ecall");
            return;
        }
        mem.acceso("lw", "ra", "s0", -4);
        mem.acceso("lw", "s0", "s0", 0);
        mem.ajustarSp(marco.getTamanoMarco());
        ctx.emitir("ret");
    }

    public void emitirCall(Cuarteta c, List<Operando> parametros, MarcoRiscV marcoActual) {
        String destino = c.arg1Texto();
        boolean esSuper = c.arg1() != null && c.arg1().isLlamadaSuper();
        Simbolo symFunc = (c.arg1() != null) ? c.arg1().getSimbolo() : null;
        List<Tipo> tiposEsperados = (symFunc != null) ? symFunc.getTiposParametros() : List.of();
        int desfaseThis = (parametros.size() == tiposEsperados.size() + 1) ? 1 : 0;

        int extras = Math.max(0, parametros.size() - 8);
        int bytesExtras = (extras > 0) ? (((extras * 4) + 15) / 16) * 16 : 0;
        if (bytesExtras > 0) {
            mem.ajustarSp(-bytesExtras);
            for (int i = 8; i < parametros.size(); i++) {
                cargarArgumentoEnRegistro(parametros.get(i), tipoEsperado(tiposEsperados, i - desfaseThis), marcoActual, "t0");
                mem.acceso("sw", "t0", "sp", (i - 8) * 4);
            }
        }

        int enRegistros = Math.min(8, parametros.size());
        for (int i = 0; i < enRegistros; i++) {
            cargarArgumentoEnRegistro(parametros.get(i), tipoEsperado(tiposEsperados, i - desfaseThis), marcoActual, "a" + i);
        }

        Map<Integer, String> overrides = esSuper ? null : ctx.getOverridesPorMetodo().get(destino);
        if (overrides != null && !overrides.isEmpty() && !parametros.isEmpty()) {
            emitirLlamadaPolimorfica(destino, overrides);
        } else {
            ctx.emitir("jal ra, " + destino);
        }

        if (bytesExtras > 0) mem.ajustarSp(bytesExtras);
        if (c.resultado() != null) mem.guardarCrudo(c.resultado(), "a0", marcoActual);
    }

    public void emitirReturn(Cuarteta c, MarcoRiscV marco, boolean esUltimaInstruccion) {
        if (c.arg1() != null) {
            Tipo tipoRetorno = (marco.getSimboloFuncion() != null) ? marco.getSimboloFuncion().getTipo() : null;
            if (ContextoRiscV.esTipoDecimal(tipoRetorno)) {
                mem.cargarFlotante(c.arg1(), marco, "ft0");
                ctx.emitir("fmv.x.w a0, ft0");
            } else {
                mem.cargarEntero(c.arg1(), marco, "a0");
            }
        }
        if (!esUltimaInstruccion) ctx.emitir("j " + marco.getEtiquetaSalida());
    }

    private void emitirLlamadaPolimorfica(String destinoBase, Map<Integer, String> overrides) {
        String lFin = ctx.nuevaEtiqueta();
        ctx.emitir("lw t0, 0(a0)");
        for (Map.Entry<Integer, String> entry : overrides.entrySet()) {
            String lSig = ctx.nuevaEtiqueta();
            ctx.emitir("li t1, " + entry.getKey());
            ctx.emitir("bne t0, t1, " + lSig);
            ctx.emitir("jal ra, " + entry.getValue());
            ctx.emitir("j " + lFin);
            ctx.emitirEtiqueta(lSig);
        }
        ctx.emitir("jal ra, " + destinoBase);
        ctx.emitirEtiqueta(lFin);
    }

    private void cargarArgumentoEnRegistro(Operando arg, Tipo tipoEsperado, MarcoRiscV marco, String regDest) {
        if (ContextoRiscV.esTipoDecimal(tipoEsperado)) {
            mem.cargarFlotante(arg, marco, "ft0");
            ctx.emitir("fmv.x.w " + regDest + ", ft0");
        } else {
            mem.cargarEntero(arg, marco, regDest);
        }
    }

    private Tipo tipoEsperado(List<Tipo> tipos, int indice) {
        return (indice >= 0 && indice < tipos.size()) ? tipos.get(indice) : null;
    }
}
