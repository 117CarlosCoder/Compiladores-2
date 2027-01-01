package com.compiladores.riscv.base;

import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

public class MemoriaRiscV {

    private final ContextoRiscV ctx;
    private final DatosRiscV datos;

    public MemoriaRiscV(ContextoRiscV ctx, DatosRiscV datos) {
        this.ctx = ctx;
        this.datos = datos;
    }

    public void acceso(String inst, String reg, String base, int offset) {
        if (esOffsetCorto(offset)) {
            ctx.emitir(inst + " " + reg + ", " + offset + "(" + base + ")");
        } else {
            ctx.emitir("li t6, " + offset);
            ctx.emitir("add t6, " + base + ", t6");
            ctx.emitir(inst + " " + reg + ", 0(t6)");
        }
    }

    public void ajustarSp(int delta) {
        if (esOffsetCorto(delta)) {
            ctx.emitir("addi sp, sp, " + delta);
        } else {
            ctx.emitir("li t6, " + delta);
            ctx.emitir("add sp, sp, t6");
        }
    }

    public void fijarFramePointer(int offset) {
        if (esOffsetCorto(offset)) {
            ctx.emitir("addi s0, sp, " + offset);
        } else {
            ctx.emitir("li t6, " + offset);
            ctx.emitir("add s0, sp, t6");
        }
    }

    public void reservarHeapBytes(int bytes) {
        int alineado = ((Math.max(4, bytes) + 3) / 4) * 4;
        ctx.emitir("li a0, " + alineado);
        ctx.emitir("li a7, 9");
        ctx.emitir("ecall");
    }

    public void reservarHeapDesdeRegistro(String regBytes) {
        ctx.emitir("addi a0, " + regBytes + ", 3");
        ctx.emitir("andi a0, a0, -4");
        ctx.emitir("li a7, 9");
        ctx.emitir("ecall");
    }

    public void cargarEntero(Operando op, MarcoRiscV marco, String reg) {
        if (op == null) {
            ctx.emitir("li " + reg + ", 0");
            return;
        }
        switch (op.getCategoria()) {
            case LITERAL -> cargarLiteralEntero(op, reg);
            case VARIABLE -> acceso("lw", reg, "s0", marco.offsetVariable(op.getSimbolo()));
            case TEMPORAL -> acceso("lw", reg, "s0", marco.offsetTemporal(op.getNumeroTemporal()));
            case REFERENCIA -> {
                if ("this".equals(op.getTexto())) acceso("lw", reg, "s0", marco.offsetThis());
                else ctx.emitir("li " + reg + ", 0");
            }
            default -> ctx.emitir("li " + reg + ", 0");
        }
    }

    public void cargarFlotante(Operando op, MarcoRiscV marco, String freg) {
        if (op == null) {
            ctx.emitir("fmv.w.x " + freg + ", zero");
            return;
        }
        if (ContextoRiscV.esTipoDecimal(op)) {
            switch (op.getCategoria()) {
                case LITERAL -> {
                    float val = (op.getValor() instanceof Number n) ? n.floatValue() : 0.0f;
                    ctx.emitir("la t6, " + datos.registrarFlotante(val));
                    ctx.emitir("flw " + freg + ", 0(t6)");
                }
                case VARIABLE -> acceso("flw", freg, "s0", marco.offsetVariable(op.getSimbolo()));
                case TEMPORAL -> acceso("flw", freg, "s0", marco.offsetTemporal(op.getNumeroTemporal()));
                default -> ctx.emitir("fmv.w.x " + freg + ", zero");
            }
            return;
        }
        cargarEntero(op, marco, "t5");
        ctx.emitir("fcvt.s.w " + freg + ", t5");
    }

    public void guardarOperandoEntero(Operando dest, String reg, MarcoRiscV marco) {
        int off = offsetDestino(dest, marco);
        if (off == 0) return;
        if (ContextoRiscV.esTipoDecimal(dest)) {
            ctx.emitir("fcvt.s.w ft5, " + reg);
            acceso("fsw", "ft5", "s0", off);
        } else {
            acceso("sw", reg, "s0", off);
        }
    }

    public void guardarOperandoFlotante(Operando dest, String freg, MarcoRiscV marco) {
        int off = offsetDestino(dest, marco);
        if (off == 0) return;
        if (ContextoRiscV.esTipoEntero(dest)) {
            ctx.emitir("fcvt.w.s t5, " + freg + ", rtz");
            acceso("sw", "t5", "s0", off);
        } else {
            acceso("fsw", freg, "s0", off);
        }
    }

    public void guardarCrudo(Operando dest, String reg, MarcoRiscV marco) {
        int off = offsetDestino(dest, marco);
        if (off != 0) acceso("sw", reg, "s0", off);
    }

    private void cargarLiteralEntero(Operando op, String reg) {
        Tipo t = op.getTipo();
        Object val = op.getValor();
        if (val == null || (t != null && t.getBase() == TipoBase.NULO)) {
            ctx.emitir("li " + reg + ", 0");
            return;
        }
        TipoBase base = (t != null) ? t.getBase() : TipoBase.ENTERO;
        switch (base) {
            case BOOLEANO -> ctx.emitir("li " + reg + ", " + (Boolean.TRUE.equals(val) ? "1" : "0"));
            case CARACTER -> {
                char ch = (val instanceof Character c) ? c : String.valueOf(val).charAt(0);
                ctx.emitir("li " + reg + ", " + (int) ch);
            }
            case CADENA -> ctx.emitir("la " + reg + ", " + datos.registrarCadena(String.valueOf(val)));
            case DECIMAL -> {
                float f = (val instanceof Number n) ? n.floatValue() : 0.0f;
                ctx.emitir("la t6, " + datos.registrarFlotante(f));
                ctx.emitir("lw " + reg + ", 0(t6)");
            }
            default -> ctx.emitir("li " + reg + ", " + (val instanceof Number n ? n.intValue() : 0));
        }
    }

    private int offsetDestino(Operando dest, MarcoRiscV marco) {
        if (dest == null) return 0;
        return switch (dest.getCategoria()) {
            case VARIABLE -> marco.offsetVariable(dest.getSimbolo());
            case TEMPORAL -> marco.offsetTemporal(dest.getNumeroTemporal());
            default -> 0;
        };
    }

    private static boolean esOffsetCorto(int offset) {
        return offset >= -2048 && offset <= 2047;
    }
}
