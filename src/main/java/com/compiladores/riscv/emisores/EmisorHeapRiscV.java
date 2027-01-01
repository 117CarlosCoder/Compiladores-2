package com.compiladores.riscv.emisores;

import com.compiladores.c3d.base.AnalizadorPolimorfismoC3D;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.riscv.base.ContextoRiscV;
import com.compiladores.riscv.base.MarcoRiscV;
import com.compiladores.riscv.base.MemoriaRiscV;
import com.compiladores.semantico.tipos.EntradaTipo;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

public final class EmisorHeapRiscV {

    private final ContextoRiscV ctx;
    private final MemoriaRiscV mem;

    public EmisorHeapRiscV(ContextoRiscV ctx) {
        this.ctx = ctx;
        this.mem = ctx.getMemoria();
    }

    public void emitirNew(Cuarteta c, MarcoRiscV marco) {
        String nombreTipo = c.arg1Texto();
        boolean tieneHerencia = ctx.esClaseConHerencia(nombreTipo);
        int tamCeldas = AnalizadorPolimorfismoC3D.obtenerTamanioTipoCompuesto(nombreTipo, ctx.getTabla()) + (tieneHerencia ? 1 : 0);

        mem.reservarHeapBytes(tamCeldas * 4);
        if (tieneHerencia) {
            EntradaTipo et = ctx.getTabla().getTablaTipos().buscarPorNombre(nombreTipo);
            int idTipo = (et != null) ? et.getId() : 0;
            ctx.emitir("li t0, " + idTipo);
            ctx.emitir("sw t0, 0(a0)");
        }
        mem.guardarCrudo(c.resultado(), "a0", marco);
    }

    public void emitirGetField(Cuarteta c, MarcoRiscV marco) {
        mem.cargarEntero(c.arg1(), marco, "t0");
        mem.acceso("lw", "t1", "t0", AnalizadorPolimorfismoC3D.calcularOffsetCampo(c.arg2(), ctx.getClasesConHerencia()) * 4);
        mem.guardarCrudo(c.resultado(), "t1", marco);
    }

    public void emitirSetField(Cuarteta c, MarcoRiscV marco) {
        mem.cargarEntero(c.resultado(), marco, "t0");
        int offsetBytes = AnalizadorPolimorfismoC3D.calcularOffsetCampo(c.arg1(), ctx.getClasesConHerencia()) * 4;
        if (ContextoRiscV.esTipoDecimal(c.arg1())) {
            mem.cargarFlotante(c.arg2(), marco, "ft0");
            ctx.emitir("fmv.x.w t1, ft0");
        } else {
            mem.cargarEntero(c.arg2(), marco, "t1");
        }
        mem.acceso("sw", "t1", "t0", offsetBytes);
    }

    public void emitirArrNew(Cuarteta c, MarcoRiscV marco) {
        mem.cargarEntero(c.arg2(), marco, "t1");
        ctx.emitir("addi t2, t1, 1");
        ctx.emitir("slli t2, t2, 2");
        mem.reservarHeapDesdeRegistro("t2");
        ctx.emitir("sw t1, 0(a0)");
        mem.guardarCrudo(c.resultado(), "a0", marco);
    }

    public void emitirArrGet(Cuarteta c, MarcoRiscV marco) {
        mem.cargarEntero(c.arg1(), marco, "t0");
        mem.cargarEntero(c.arg2(), marco, "t1");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("slli t1, t1, 2");
        ctx.emitir("add t0, t0, t1");
        ctx.emitir("lw t2, 0(t0)");
        mem.guardarCrudo(c.resultado(), "t2", marco);
    }

    public void emitirArrSet(Cuarteta c, MarcoRiscV marco) {
        mem.cargarEntero(c.resultado(), marco, "t0");
        mem.cargarEntero(c.arg2(), marco, "t1");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("slli t1, t1, 2");
        ctx.emitir("add t0, t0, t1");

        if (esArregloDeDecimales(c.resultado())) {
            mem.cargarFlotante(c.arg1(), marco, "ft0");
            ctx.emitir("fsw ft0, 0(t0)");
        } else {
            mem.cargarEntero(c.arg1(), marco, "t2");
            ctx.emitir("sw t2, 0(t0)");
        }
    }

    public void emitirArrLen(Cuarteta c, MarcoRiscV marco) {
        mem.cargarEntero(c.arg1(), marco, "t0");
        ctx.emitir("lw t1, 0(t0)");
        mem.guardarOperandoEntero(c.resultado(), "t1", marco);
    }

    private boolean esArregloDeDecimales(Operando opArr) {
        if (opArr == null || opArr.getTipo() == null) return false;
        Tipo t = opArr.getTipo();
        return t.getDimensiones() == 1 && t.getBase() == TipoBase.DECIMAL;
    }
}
