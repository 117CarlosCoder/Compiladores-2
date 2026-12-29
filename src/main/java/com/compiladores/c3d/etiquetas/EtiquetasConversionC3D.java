package com.compiladores.c3d.etiquetas;

import com.compiladores.c3d.base.ContextoC3D;

import java.util.List;

public final class EtiquetasConversionC3D {

    public static final String INT_TO_STR  = "c3d_entero_a_cadena";
    public static final String DEC_TO_STR  = "c3d_decimal_a_cadena";
    public static final String BOOL_TO_STR = "c3d_bool_a_cadena";
    public static final String CHAR_TO_STR = "c3d_caracter_a_cadena";

    private EtiquetasConversionC3D() {
    }

    public static void emitirIntToStr(ContextoC3D ctx, List<Integer> rets) {
        String tBase = ctx.nuevoTemp();
        String lPos = ctx.nuevaEtiqueta();
        String lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(INT_TO_STR);
        ctx.emitir(tBase + " = H;");
        String tVal = ctx.leerStack(2);
        ctx.emitir(tVal + " = (int)" + tVal + ";");
        ctx.emitir("if (" + tVal + " >= 0) goto " + lPos + ";");
        ctx.agregarAlHeap(45);
        ctx.emitir(tVal + " = 0 - " + tVal + ";");

        ctx.emitirEtiqueta(lPos);
        emitirDigitosPositivosEnHeap(ctx, tVal, lFin);

        ctx.emitirEtiqueta(lFin);
        ctx.agregarAlHeap(-1);
        ctx.emitir("stack[(int)P] = " + tBase + ";");
        ctx.emitirTablaRetorno(rets);
    }

    public static void emitirDecToStr(ContextoC3D ctx, List<Integer> rets) {
        String tBase = ctx.nuevoTemp();
        String tEnt = ctx.nuevoTemp();
        String tFrac = ctx.nuevoTemp();
        String tDig = ctx.nuevoTemp();
        String tAsc = ctx.nuevoTemp();
        String lPos = ctx.nuevaEtiqueta();
        String lFrac = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(DEC_TO_STR);
        ctx.emitir(tBase + " = H;");
        String tVal = ctx.leerStack(2);
        ctx.emitir("if (" + tVal + " >= 0) goto " + lPos + ";");
        ctx.agregarAlHeap(45);
        ctx.emitir(tVal + " = 0 - " + tVal + ";");

        ctx.emitirEtiqueta(lPos);
        ctx.emitir(tEnt + " = (int)" + tVal + ";");
        ctx.emitir(tFrac + " = " + tVal + " - " + tEnt + ";");
        ctx.emitir(tFrac + " = " + tFrac + " * 100;");
        ctx.emitir(tFrac + " = " + tFrac + " + 0.5;");
        ctx.emitir(tFrac + " = (int)" + tFrac + ";");

        emitirDigitosPositivosEnHeap(ctx, tEnt, lFrac);

        ctx.emitirEtiqueta(lFrac);
        ctx.agregarAlHeap(46);
        ctx.emitir(tDig + " = (int)" + tFrac + " / 10;");
        ctx.emitir(tDig + " = (int)" + tDig + " % 10;");
        ctx.emitir(tAsc + " = " + tDig + " + 48;");
        ctx.agregarAlHeap(tAsc);
        ctx.emitir(tDig + " = (int)" + tFrac + " % 10;");
        ctx.emitir(tAsc + " = " + tDig + " + 48;");
        ctx.agregarAlHeap(tAsc);
        ctx.agregarAlHeap(-1);
        ctx.emitir("stack[(int)P] = " + tBase + ";");
        ctx.emitirTablaRetorno(rets);
    }

    public static void emitirBoolToStr(ContextoC3D ctx, List<Integer> rets) {
        String tBase = ctx.nuevoTemp();
        String lFalso = ctx.nuevaEtiqueta();
        String lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(BOOL_TO_STR);
        ctx.emitir(tBase + " = H;");
        String tVal = ctx.leerStack(2);
        ctx.emitir("if (" + tVal + " == 0) goto " + lFalso + ";");
        guardarTextoLiteralEnHeap(ctx, "true");
        ctx.emitir("goto " + lFin + ";");
        ctx.emitirEtiqueta(lFalso);
        guardarTextoLiteralEnHeap(ctx, "false");
        ctx.emitirEtiqueta(lFin);
        ctx.agregarAlHeap(-1);
        ctx.emitir("stack[(int)P] = " + tBase + ";");
        ctx.emitirTablaRetorno(rets);
    }

    public static void emitirCharToStr(ContextoC3D ctx, List<Integer> rets) {
        String tBase = ctx.nuevoTemp();

        ctx.emitirEtiqueta(CHAR_TO_STR);
        ctx.emitir(tBase + " = H;");
        String tCh = ctx.leerStack(2);
        ctx.agregarAlHeap(tCh);
        ctx.agregarAlHeap(-1);
        ctx.emitir("stack[(int)P] = " + tBase + ";");
        ctx.emitirTablaRetorno(rets);
    }

    private static void emitirDigitosPositivosEnHeap(ContextoC3D ctx, String tNumero, String lContinuar) {
        String tCnt = ctx.nuevoTemp();
        String tDig = ctx.nuevoTemp();
        String tPos = ctx.nuevoTemp();
        String tAsc = ctx.nuevoTemp();
        String lNoCero = ctx.nuevaEtiqueta();
        String lExtraer = ctx.nuevaEtiqueta();
        String lVolcar = ctx.nuevaEtiqueta();

        ctx.emitir("if (" + tNumero + " != 0) goto " + lNoCero + ";");
        ctx.agregarAlHeap(48);
        ctx.emitir("goto " + lContinuar + ";");

        ctx.emitirEtiqueta(lNoCero);
        ctx.emitir(tCnt + " = 0;");
        ctx.emitirEtiqueta(lExtraer);
        ctx.emitir("if (" + tNumero + " <= 0) goto " + lVolcar + ";");
        ctx.emitir(tDig + " = (int)" + tNumero + " % 10;");
        ctx.emitir(tNumero + " = (int)" + tNumero + " / 10;");
        ctx.emitir(tPos + " = P + 3;");
        ctx.emitir(tPos + " = " + tPos + " + " + tCnt + ";");
        ctx.emitir("stack[(int)" + tPos + "] = " + tDig + ";");
        ctx.emitir(tCnt + " = " + tCnt + " + 1;");
        ctx.emitir("goto " + lExtraer + ";");

        ctx.emitirEtiqueta(lVolcar);
        ctx.emitir("if (" + tCnt + " <= 0) goto " + lContinuar + ";");
        ctx.emitir(tCnt + " = " + tCnt + " - 1;");
        ctx.emitir(tPos + " = P + 3;");
        ctx.emitir(tPos + " = " + tPos + " + " + tCnt + ";");
        ctx.emitir(tDig + " = stack[(int)" + tPos + "];");
        ctx.emitir(tAsc + " = " + tDig + " + 48;");
        ctx.agregarAlHeap(tAsc);
        ctx.emitir("goto " + lVolcar + ";");
    }

    private static void guardarTextoLiteralEnHeap(ContextoC3D ctx, String texto) {
        for (int i = 0; i < texto.length(); i++) {
            ctx.agregarAlHeap(texto.charAt(i));
        }
    }
}
