package com.compiladores.riscv.emisores;

import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.riscv.base.ContextoRiscV;
import com.compiladores.riscv.base.MarcoRiscV;
import com.compiladores.riscv.base.MemoriaRiscV;
import com.compiladores.riscv.funciones.FuncionesCadenasRiscV;
import com.compiladores.riscv.funciones.FuncionesConversionRiscV;
import com.compiladores.semantico.tipos.TipoBase;

public final class EmisorAritmeticaRiscV {

    private final ContextoRiscV ctx;
    private final MemoriaRiscV mem;

    public EmisorAritmeticaRiscV(ContextoRiscV ctx) {
        this.ctx = ctx;
        this.mem = ctx.getMemoria();
    }

    public void emitirAsignacion(Cuarteta c, MarcoRiscV marco) {
        if (ContextoRiscV.esTipoDecimal(c.arg1()) || ContextoRiscV.esTipoDecimal(c.resultado())) {
            mem.cargarFlotante(c.arg1(), marco, "ft0");
            mem.guardarOperandoFlotante(c.resultado(), "ft0", marco);
        } else {
            mem.cargarEntero(c.arg1(), marco, "t0");
            mem.guardarOperandoEntero(c.resultado(), "t0", marco);
        }
    }

    public void emitirSumaOConcatenacion(Cuarteta c, MarcoRiscV marco) {
        boolean esConcat = ContextoRiscV.esTipoCadena(c.arg1())
                || ContextoRiscV.esTipoCadena(c.arg2())
                || ContextoRiscV.esTipoCadena(c.resultado());
        if (!esConcat) {
            emitirAritmetica(c, marco);
            return;
        }
        asegurarComoCadenaEnA0(c.arg1(), marco);
        ctx.emitir("addi sp, sp, -16");
        ctx.emitir("sw a0, 0(sp)");

        asegurarComoCadenaEnA0(c.arg2(), marco);
        ctx.emitir("mv a1, a0");
        ctx.emitir("lw a0, 0(sp)");
        ctx.emitir("addi sp, sp, 16");

        ctx.llamarFuncionInterna(FuncionesCadenasRiscV.CONCAT_STR);
        mem.guardarCrudo(c.resultado(), "a0", marco);
    }

    public void emitirAritmetica(Cuarteta c, MarcoRiscV marco) {
        boolean decimal = c.op() != OpCuarteta.MOD && (
                ContextoRiscV.esTipoDecimal(c.arg1())
                || ContextoRiscV.esTipoDecimal(c.arg2())
                || ContextoRiscV.esTipoDecimal(c.resultado()));

        if (decimal) {
            mem.cargarFlotante(c.arg1(), marco, "ft0");
            mem.cargarFlotante(c.arg2(), marco, "ft1");
            String inst = switch (c.op()) {
                case SUMA -> "fadd.s";
                case RESTA -> "fsub.s";
                case MULT -> "fmul.s";
                case DIV -> "fdiv.s";
                default -> "fadd.s";
            };
            ctx.emitir(inst + " ft2, ft0, ft1");
            mem.guardarOperandoFlotante(c.resultado(), "ft2", marco);
            return;
        }

        mem.cargarEntero(c.arg1(), marco, "t0");
        mem.cargarEntero(c.arg2(), marco, "t1");
        String inst = switch (c.op()) {
            case SUMA -> "add";
            case RESTA -> "sub";
            case MULT -> "mul";
            case DIV -> "div";
            case MOD -> "rem";
            default -> "add";
        };
        ctx.emitir(inst + " t2, t0, t1");
        mem.guardarOperandoEntero(c.resultado(), "t2", marco);
    }

    public void emitirMenosUnario(Cuarteta c, MarcoRiscV marco) {
        if (ContextoRiscV.esTipoDecimal(c.arg1()) || ContextoRiscV.esTipoDecimal(c.resultado())) {
            mem.cargarFlotante(c.arg1(), marco, "ft0");
            ctx.emitir("fneg.s ft1, ft0");
            mem.guardarOperandoFlotante(c.resultado(), "ft1", marco);
        } else {
            mem.cargarEntero(c.arg1(), marco, "t0");
            ctx.emitir("neg t1, t0");
            mem.guardarOperandoEntero(c.resultado(), "t1", marco);
        }
    }

    public void emitirSaltoCondicional(Cuarteta c, MarcoRiscV marco) {
        String etq = c.resultadoTexto();

        boolean ambosCadenas = ContextoRiscV.esTipoCadena(c.arg1()) && ContextoRiscV.esTipoCadena(c.arg2());
        if (ambosCadenas && (c.op() == OpCuarteta.IF_IGUAL || c.op() == OpCuarteta.IF_DIFERENTE)) {
            mem.cargarEntero(c.arg1(), marco, "a0");
            mem.cargarEntero(c.arg2(), marco, "a1");
            ctx.llamarFuncionInterna(FuncionesCadenasRiscV.CMP_STR);
            ctx.emitir((c.op() == OpCuarteta.IF_IGUAL ? "bne" : "beq") + " a0, zero, " + etq);
            return;
        }

        if (ContextoRiscV.esTipoDecimal(c.arg1()) || ContextoRiscV.esTipoDecimal(c.arg2())) {
            mem.cargarFlotante(c.arg1(), marco, "ft0");
            mem.cargarFlotante(c.arg2(), marco, "ft1");
            switch (c.op()) {
                case IF_IGUAL -> { ctx.emitir("feq.s t2, ft0, ft1"); ctx.emitir("bne t2, zero, " + etq); }
                case IF_DIFERENTE -> { ctx.emitir("feq.s t2, ft0, ft1"); ctx.emitir("beq t2, zero, " + etq); }
                case IF_MENOR -> { ctx.emitir("flt.s t2, ft0, ft1"); ctx.emitir("bne t2, zero, " + etq); }
                case IF_MENOR_IGUAL -> { ctx.emitir("fle.s t2, ft0, ft1"); ctx.emitir("bne t2, zero, " + etq); }
                case IF_MAYOR -> { ctx.emitir("flt.s t2, ft1, ft0"); ctx.emitir("bne t2, zero, " + etq); }
                case IF_MAYOR_IGUAL -> { ctx.emitir("fle.s t2, ft1, ft0"); ctx.emitir("bne t2, zero, " + etq); }
                default -> { }
            }
            return;
        }

        mem.cargarEntero(c.arg1(), marco, "t0");
        mem.cargarEntero(c.arg2(), marco, "t1");
        String branch = switch (c.op()) {
            case IF_IGUAL -> "beq";
            case IF_DIFERENTE -> "bne";
            case IF_MENOR -> "blt";
            case IF_MENOR_IGUAL -> "ble";
            case IF_MAYOR -> "bgt";
            case IF_MAYOR_IGUAL -> "bge";
            default -> "beq";
        };
        ctx.emitir(branch + " t0, t1, " + etq);
    }

    private void asegurarComoCadenaEnA0(Operando op, MarcoRiscV marco) {
        if (op == null || op.getTipo() == null
                || (op.getTipo().getDimensiones() == 0 && op.getTipo().getBase() == TipoBase.CADENA)) {
            mem.cargarEntero(op, marco, "a0");
            return;
        }
        switch (op.getTipo().getBase()) {
            case ENTERO -> {
                mem.cargarEntero(op, marco, "a0");
                ctx.llamarFuncionInterna(FuncionesConversionRiscV.INT_TO_STR);
            }
            case DECIMAL -> {
                mem.cargarFlotante(op, marco, "ft0");
                ctx.emitir("fmv.x.w a0, ft0");
                ctx.llamarFuncionInterna(FuncionesConversionRiscV.DEC_TO_STR);
            }
            case BOOLEANO -> {
                mem.cargarEntero(op, marco, "a0");
                ctx.llamarFuncionInterna(FuncionesConversionRiscV.BOOL_TO_STR);
            }
            case CARACTER -> {
                mem.cargarEntero(op, marco, "a0");
                ctx.llamarFuncionInterna(FuncionesConversionRiscV.CHAR_TO_STR);
            }
            default -> mem.cargarEntero(op, marco, "a0");
        }
    }
}
