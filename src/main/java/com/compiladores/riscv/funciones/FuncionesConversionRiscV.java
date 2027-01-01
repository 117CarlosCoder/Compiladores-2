package com.compiladores.riscv.funciones;

import com.compiladores.riscv.base.ContextoRiscV;

public final class FuncionesConversionRiscV {

    public static final String INT_TO_STR  = "fn_entero_a_cadena";
    public static final String DEC_TO_STR  = "fn_decimal_a_cadena";
    public static final String BOOL_TO_STR = "fn_bool_a_cadena";
    public static final String CHAR_TO_STR = "fn_caracter_a_cadena";

    private FuncionesConversionRiscV() {
    }

    public static void emitirIntToStr(ContextoRiscV ctx) {
        ctx.emitirEtiqueta(INT_TO_STR);
        ctx.emitir("mv t0, a0");
        ctx.getMemoria().reservarHeapBytes(16);
        ctx.emitir("mv t1, a0");
        ctx.emitir("bge t0, zero, fn_i2s_pos");
        ctx.emitir("li t2, 45");
        ctx.emitir("sb t2, 0(t1)");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("neg t0, t0");
        ctx.emitirEtiqueta("fn_i2s_pos");

        emitirDigitosPositivosEnBuffer(ctx, "fn_i2s");

        ctx.emitir("sb zero, 0(t1)");
        ctx.emitir("ret");
    }

    public static void emitirDecToStr(ContextoRiscV ctx) {
        String etq100 = ctx.getDatos().registrarFlotante(100.0f);
        String etq05 = ctx.getDatos().registrarFlotante(0.5f);

        ctx.emitirEtiqueta(DEC_TO_STR);
        ctx.emitir("fmv.w.x ft0, a0");
        ctx.getMemoria().reservarHeapBytes(24);
        ctx.emitir("mv t1, a0");

        // Signo negativo
        ctx.emitir("fmv.w.x ft1, zero");
        ctx.emitir("flt.s t2, ft0, ft1");
        ctx.emitir("beq t2, zero, fn_d2s_pos");
        ctx.emitir("li t2, 45");
        ctx.emitir("sb t2, 0(t1)");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("fneg.s ft0, ft0");
        ctx.emitirEtiqueta("fn_d2s_pos");

        // Separar parte entera (t0) y 2 dígitos decimales redondeados (t6)
        ctx.emitir("fcvt.w.s t0, ft0, rtz");
        ctx.emitir("fcvt.s.w ft1, t0");
        ctx.emitir("fsub.s ft2, ft0, ft1");
        ctx.emitir("la t6, " + etq100);
        ctx.emitir("flw ft3, 0(t6)");
        ctx.emitir("fmul.s ft2, ft2, ft3");
        ctx.emitir("la t6, " + etq05);
        ctx.emitir("flw ft3, 0(t6)");
        ctx.emitir("fadd.s ft2, ft2, ft3");
        ctx.emitir("fcvt.w.s t6, ft2, rtz");

        // Si redondeo dio 100 centésimas, sumar 1 a la parte entera
        ctx.emitir("li t2, 100");
        ctx.emitir("blt t6, t2, fn_d2s_ent");
        ctx.emitir("addi t0, t0, 1");
        ctx.emitir("addi t6, t6, -100");
        ctx.emitirEtiqueta("fn_d2s_ent");

        // Respaldar centésimas (t6) mientras se escriben los dígitos enteros
        ctx.emitir("addi sp, sp, -16");
        ctx.emitir("sw t6, 0(sp)");
        emitirDigitosPositivosEnBuffer(ctx, "fn_d2s");
        ctx.emitir("lw t6, 0(sp)");
        ctx.emitir("addi sp, sp, 16");

        // Escribir '.' y dos dígitos decimales
        ctx.emitir("li t2, 46");
        ctx.emitir("sb t2, 0(t1)");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("li t3, 10");
        ctx.emitir("div t2, t6, t3");
        ctx.emitir("addi t2, t2, 48");
        ctx.emitir("sb t2, 0(t1)");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("rem t2, t6, t3");
        ctx.emitir("addi t2, t2, 48");
        ctx.emitir("sb t2, 0(t1)");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("sb zero, 0(t1)");
        ctx.emitir("ret");
    }

    public static void emitirBoolToStr(ContextoRiscV ctx) {
        String etqTrue = ctx.getDatos().registrarCadena("true");
        String etqFalse = ctx.getDatos().registrarCadena("false");
        ctx.emitirEtiqueta(BOOL_TO_STR);
        ctx.emitir("beq a0, zero, fn_b2s_f");
        ctx.emitir("la a0, " + etqTrue);
        ctx.emitir("ret");
        ctx.emitirEtiqueta("fn_b2s_f");
        ctx.emitir("la a0, " + etqFalse);
        ctx.emitir("ret");
    }

    public static void emitirCharToStr(ContextoRiscV ctx) {
        ctx.emitirEtiqueta(CHAR_TO_STR);
        ctx.emitir("mv t0, a0");
        ctx.getMemoria().reservarHeapBytes(4);
        ctx.emitir("sb t0, 0(a0)");
        ctx.emitir("sb zero, 1(a0)");
        ctx.emitir("ret");
    }

    // Convierte entero >= 0 en t0
    private static void emitirDigitosPositivosEnBuffer(ContextoRiscV ctx, String prefijo) {
        ctx.emitir("bne t0, zero, " + prefijo + "_nocero");
        ctx.emitir("li t2, 48");
        ctx.emitir("sb t2, 0(t1)");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("j " + prefijo + "_dig_fin");

        ctx.emitirEtiqueta(prefijo + "_nocero");
        ctx.emitir("addi sp, sp, -16");
        ctx.emitir("li t2, 0");
        ctx.emitir("li t3, 10");
        ctx.emitirEtiqueta(prefijo + "_ext");
        ctx.emitir("ble t0, zero, " + prefijo + "_volcar");
        ctx.emitir("rem t4, t0, t3");
        ctx.emitir("div t0, t0, t3");
        ctx.emitir("add t5, sp, t2");
        ctx.emitir("sb t4, 0(t5)");
        ctx.emitir("addi t2, t2, 1");
        ctx.emitir("j " + prefijo + "_ext");

        ctx.emitirEtiqueta(prefijo + "_volcar");
        ctx.emitir("ble t2, zero, " + prefijo + "_pop");
        ctx.emitir("addi t2, t2, -1");
        ctx.emitir("add t5, sp, t2");
        ctx.emitir("lbu t4, 0(t5)");
        ctx.emitir("addi t4, t4, 48");
        ctx.emitir("sb t4, 0(t1)");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("j " + prefijo + "_volcar");

        ctx.emitirEtiqueta(prefijo + "_pop");
        ctx.emitir("addi sp, sp, 16");
        ctx.emitirEtiqueta(prefijo + "_dig_fin");
    }
}
