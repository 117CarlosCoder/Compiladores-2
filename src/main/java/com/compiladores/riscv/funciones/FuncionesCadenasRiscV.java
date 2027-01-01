package com.compiladores.riscv.funciones;

import com.compiladores.riscv.base.ContextoRiscV;

import java.util.List;

public final class FuncionesCadenasRiscV {

    public static final String PRINT_STR  = "fn_imprimir_cadena";
    public static final String PRINT_BOOL = "fn_imprimir_bool";
    public static final String CONCAT_STR = "fn_concatenar";
    public static final String CMP_STR    = "fn_comparar_cadenas";
    public static final String READ_STR   = "fn_leer_cadena";
    public static final String READ_CHAR  = "fn_leer_caracter";

    private FuncionesCadenasRiscV() {
    }

    public static void emitirUsadas(ContextoRiscV ctx) {
        List<String> usadas = ctx.getFuncionesUsadas();
        if (usadas.isEmpty()) return;

        ctx.emitirLineaVacia();
        ctx.emitirComentario("=== FUNCIONES INTERNAS RISC-V (CADENAS, E/S Y CONVERSIONES) ===");

        if (usadas.contains(PRINT_STR))  emitirPrintStr(ctx);
        if (usadas.contains(PRINT_BOOL)) emitirPrintBool(ctx);
        if (usadas.contains(CONCAT_STR)) emitirConcatStr(ctx);
        if (usadas.contains(CMP_STR))    emitirCmpStr(ctx);
        if (usadas.contains(READ_STR))   emitirReadStr(ctx);
        if (usadas.contains(READ_CHAR))  emitirReadChar(ctx);

        if (usadas.contains(FuncionesConversionRiscV.INT_TO_STR))  FuncionesConversionRiscV.emitirIntToStr(ctx);
        if (usadas.contains(FuncionesConversionRiscV.DEC_TO_STR))  FuncionesConversionRiscV.emitirDecToStr(ctx);
        if (usadas.contains(FuncionesConversionRiscV.BOOL_TO_STR)) FuncionesConversionRiscV.emitirBoolToStr(ctx);
        if (usadas.contains(FuncionesConversionRiscV.CHAR_TO_STR)) FuncionesConversionRiscV.emitirCharToStr(ctx);
    }

    private static void emitirPrintStr(ContextoRiscV ctx) {
        String etqNull = ctx.getDatos().registrarCadena("null");
        ctx.emitirEtiqueta(PRINT_STR);
        ctx.emitir("bne a0, zero, fn_imp_cad_ok");
        ctx.emitir("la a0, " + etqNull);
        ctx.emitirEtiqueta("fn_imp_cad_ok");
        ctx.emitir("li a7, 4");
        ctx.emitir("ecall");
        ctx.emitir("ret");
    }

    private static void emitirPrintBool(ContextoRiscV ctx) {
        String etqTrue = ctx.getDatos().registrarCadena("true");
        String etqFalse = ctx.getDatos().registrarCadena("false");
        ctx.emitirEtiqueta(PRINT_BOOL);
        ctx.emitir("beq a0, zero, fn_imp_bool_f");
        ctx.emitir("la a0, " + etqTrue);
        ctx.emitir("j fn_imp_bool_out");
        ctx.emitirEtiqueta("fn_imp_bool_f");
        ctx.emitir("la a0, " + etqFalse);
        ctx.emitirEtiqueta("fn_imp_bool_out");
        ctx.emitir("li a7, 4");
        ctx.emitir("ecall");
        ctx.emitir("ret");
    }

    private static void emitirConcatStr(ContextoRiscV ctx) {
        ctx.emitirEtiqueta(CONCAT_STR);
        ctx.emitir("mv t0, a0");
        ctx.emitir("mv t1, a1");
        ctx.emitir("li t2, 1"); // incluye terminador \0

        medirLongitud(ctx, "t0", "fn_cat_m1");
        medirLongitud(ctx, "t1", "fn_cat_m2");

        ctx.getMemoria().reservarHeapDesdeRegistro("t2");
        ctx.emitir("mv t3, a0");

        copiarBytes(ctx, "t0", "fn_cat_c1");
        copiarBytes(ctx, "t1", "fn_cat_c2");

        ctx.emitir("sb zero, 0(t3)");
        ctx.emitir("ret");
    }

    private static void medirLongitud(ContextoRiscV ctx, String regPtr, String prefijo) {
        ctx.emitir("beq " + regPtr + ", zero, " + prefijo + "_fin");
        ctx.emitir("mv t3, " + regPtr);
        ctx.emitirEtiqueta(prefijo + "_loop");
        ctx.emitir("lbu t4, 0(t3)");
        ctx.emitir("beq t4, zero, " + prefijo + "_fin");
        ctx.emitir("addi t2, t2, 1");
        ctx.emitir("addi t3, t3, 1");
        ctx.emitir("j " + prefijo + "_loop");
        ctx.emitirEtiqueta(prefijo + "_fin");
    }

    private static void copiarBytes(ContextoRiscV ctx, String regPtr, String prefijo) {
        ctx.emitir("beq " + regPtr + ", zero, " + prefijo + "_fin");
        ctx.emitir("mv t4, " + regPtr);
        ctx.emitirEtiqueta(prefijo + "_loop");
        ctx.emitir("lbu t5, 0(t4)");
        ctx.emitir("beq t5, zero, " + prefijo + "_fin");
        ctx.emitir("sb t5, 0(t3)");
        ctx.emitir("addi t3, t3, 1");
        ctx.emitir("addi t4, t4, 1");
        ctx.emitir("j " + prefijo + "_loop");
        ctx.emitirEtiqueta(prefijo + "_fin");
    }

    private static void emitirCmpStr(ContextoRiscV ctx) {
        ctx.emitirEtiqueta(CMP_STR);
        ctx.emitir("beq a0, a1, fn_cmp_eq");
        ctx.emitir("beq a0, zero, fn_cmp_neq");
        ctx.emitir("beq a1, zero, fn_cmp_neq");
        ctx.emitirEtiqueta("fn_cmp_loop");
        ctx.emitir("lbu t0, 0(a0)");
        ctx.emitir("lbu t1, 0(a1)");
        ctx.emitir("bne t0, t1, fn_cmp_neq");
        ctx.emitir("beq t0, zero, fn_cmp_eq");
        ctx.emitir("addi a0, a0, 1");
        ctx.emitir("addi a1, a1, 1");
        ctx.emitir("j fn_cmp_loop");
        ctx.emitirEtiqueta("fn_cmp_eq");
        ctx.emitir("li a0, 1");
        ctx.emitir("ret");
        ctx.emitirEtiqueta("fn_cmp_neq");
        ctx.emitir("li a0, 0");
        ctx.emitir("ret");
    }

    private static void emitirReadStr(ContextoRiscV ctx) {
        ctx.emitirEtiqueta(READ_STR);
        ctx.getMemoria().reservarHeapBytes(256);
        ctx.emitir("mv t0, a0");
        ctx.emitirEtiqueta("fn_rstr_leer");
        ctx.emitir("sb zero, 0(t0)");
        ctx.emitir("mv a0, t0");
        ctx.emitir("li a1, 256");
        ctx.emitir("li a7, 8");
        ctx.emitir("ecall");
        // Quitar \n (10) o \r (13); si la línea llegó vacía, volver a leer
        ctx.emitir("mv t1, t0");
        ctx.emitirEtiqueta("fn_rstr_loop");
        ctx.emitir("lbu t2, 0(t1)");
        ctx.emitir("beq t2, zero, fn_rstr_fin");
        ctx.emitir("li t3, 10");
        ctx.emitir("beq t2, t3, fn_rstr_cortar");
        ctx.emitir("li t3, 13");
        ctx.emitir("beq t2, t3, fn_rstr_cortar");
        ctx.emitir("addi t1, t1, 1");
        ctx.emitir("j fn_rstr_loop");
        ctx.emitirEtiqueta("fn_rstr_cortar");
        ctx.emitir("sb zero, 0(t1)");
        ctx.emitir("beq t1, t0, fn_rstr_leer");
        ctx.emitirEtiqueta("fn_rstr_fin");
        ctx.emitir("mv a0, t0");
        ctx.emitir("ret");
    }

    private static void emitirReadChar(ContextoRiscV ctx) {
        ctx.emitirEtiqueta(READ_CHAR);
        ctx.emitirEtiqueta("fn_rch_loop");
        ctx.emitir("li a7, 12");
        ctx.emitir("ecall");
        ctx.emitir("li t0, 10");
        ctx.emitir("beq a0, t0, fn_rch_loop");
        ctx.emitir("li t0, 13");
        ctx.emitir("beq a0, t0, fn_rch_loop");
        ctx.emitir("ret");
    }
}
