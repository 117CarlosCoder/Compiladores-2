package com.compiladores.c3d.etiquetas;

import com.compiladores.c3d.base.ContextoC3D;

import java.util.List;
import java.util.Map;

public final class EtiquetasCadenasC3D {

    public static final String PRINT_STR  = "c3d_imprimir_cadena";
    public static final String PRINT_BOOL = "c3d_imprimir_bool";
    public static final String CONCAT_STR = "c3d_concatenar";
    public static final String CMP_STR    = "c3d_comparar_cadenas";
    public static final String READ_STR   = "c3d_leer_cadena";
    public static final String READ_CHAR  = "c3d_leer_caracter";

    private EtiquetasCadenasC3D() {
    }

    public static void emitirUsadas(ContextoC3D ctx) {
        Map<String, List<Integer>> mapa = ctx.getRetornosEtiquetasInternas();
        if (mapa.isEmpty()) return;

        ctx.emitirLineaVacia();
        ctx.emitirComentario("=== ETIQUETAS INTERNAS C3D DE CADENAS Y E/S ===");

        if (mapa.containsKey(PRINT_STR))  emitirPrintStr(ctx, mapa.get(PRINT_STR));
        if (mapa.containsKey(PRINT_BOOL)) emitirPrintBool(ctx, mapa.get(PRINT_BOOL));
        if (mapa.containsKey(CONCAT_STR)) emitirConcatStr(ctx, mapa.get(CONCAT_STR));
        if (mapa.containsKey(CMP_STR))    emitirCmpStr(ctx, mapa.get(CMP_STR));
        if (mapa.containsKey(READ_STR))   emitirReadStr(ctx, mapa.get(READ_STR));
        if (mapa.containsKey(READ_CHAR))  emitirReadChar(ctx, mapa.get(READ_CHAR));

        if (mapa.containsKey(EtiquetasConversionC3D.INT_TO_STR))
            EtiquetasConversionC3D.emitirIntToStr(ctx, mapa.get(EtiquetasConversionC3D.INT_TO_STR));
        if (mapa.containsKey(EtiquetasConversionC3D.DEC_TO_STR))
            EtiquetasConversionC3D.emitirDecToStr(ctx, mapa.get(EtiquetasConversionC3D.DEC_TO_STR));
        if (mapa.containsKey(EtiquetasConversionC3D.BOOL_TO_STR))
            EtiquetasConversionC3D.emitirBoolToStr(ctx, mapa.get(EtiquetasConversionC3D.BOOL_TO_STR));
        if (mapa.containsKey(EtiquetasConversionC3D.CHAR_TO_STR))
            EtiquetasConversionC3D.emitirCharToStr(ctx, mapa.get(EtiquetasConversionC3D.CHAR_TO_STR));
    }

    private static void emitirPrintStr(ContextoC3D ctx, List<Integer> rets) {
        String lNull = ctx.nuevaEtiqueta();
        String lLoop = ctx.nuevaEtiqueta();
        String lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(PRINT_STR);
        String tPtr = ctx.leerStack(2);
        String tCh = ctx.nuevoTemp();
        ctx.emitir("if (" + tPtr + " == -1) goto " + lNull + ";");
        ctx.emitirEtiqueta(lLoop);
        ctx.emitir(tCh + " = heap[(int)" + tPtr + "];");
        ctx.emitir("if (" + tCh + " == -1) goto " + lFin + ";");
        ctx.emitir("printf(\"%c\", (char)" + tCh + ");");
        ctx.emitir(tPtr + " = " + tPtr + " + 1;");
        ctx.emitir("goto " + lLoop + ";");
        ctx.emitirEtiqueta(lNull);
        emitirPrintfLiteral(ctx, "null");
        ctx.emitirEtiqueta(lFin);
        ctx.emitirTablaRetorno(rets);
    }

    private static void emitirPrintBool(ContextoC3D ctx, List<Integer> rets) {
        String lFalso = ctx.nuevaEtiqueta();
        String lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(PRINT_BOOL);
        String tVal = ctx.leerStack(2);
        ctx.emitir("if (" + tVal + " == 0) goto " + lFalso + ";");
        emitirPrintfLiteral(ctx, "true");
        ctx.emitir("goto " + lFin + ";");
        ctx.emitirEtiqueta(lFalso);
        emitirPrintfLiteral(ctx, "false");
        ctx.emitirEtiqueta(lFin);
        ctx.emitirTablaRetorno(rets);
    }

    private static void emitirConcatStr(ContextoC3D ctx, List<Integer> rets) {
        String tBase = ctx.nuevoTemp();
        String tCh = ctx.nuevoTemp();
        String l1 = ctx.nuevaEtiqueta();
        String l2Init = ctx.nuevaEtiqueta();
        String l2 = ctx.nuevaEtiqueta();
        String lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(CONCAT_STR);
        ctx.emitir(tBase + " = H;");
        copiarCadenaDeParametro(ctx, 2, tCh, l1, l2Init);
        ctx.emitirEtiqueta(l2Init);
        copiarCadenaDeParametro(ctx, 3, tCh, l2, lFin);

        ctx.emitirEtiqueta(lFin);
        ctx.agregarAlHeap(-1);
        ctx.emitir("stack[(int)P] = " + tBase + ";");
        ctx.emitirTablaRetorno(rets);
    }

    private static void copiarCadenaDeParametro(ContextoC3D ctx, int offsetParam,
                                                String tCh, String lLoop, String lSalir) {
        String tPtr = ctx.leerStack(offsetParam);
        ctx.emitir("if (" + tPtr + " == -1) goto " + lSalir + ";");
        ctx.emitirEtiqueta(lLoop);
        ctx.emitir(tCh + " = heap[(int)" + tPtr + "];");
        ctx.emitir("if (" + tCh + " == -1) goto " + lSalir + ";");
        ctx.agregarAlHeap(tCh);
        ctx.emitir(tPtr + " = " + tPtr + " + 1;");
        ctx.emitir("goto " + lLoop + ";");
    }

    private static void emitirCmpStr(ContextoC3D ctx, List<Integer> rets) {
        String lLoop = ctx.nuevaEtiqueta();
        String lIguales = ctx.nuevaEtiqueta();
        String lDistintas = ctx.nuevaEtiqueta();
        String lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(CMP_STR);
        String tP1 = ctx.leerStack(2);
        String tP2 = ctx.leerStack(3);
        String tC1 = ctx.nuevoTemp();
        String tC2 = ctx.nuevoTemp();
        ctx.emitir("if (" + tP1 + " == " + tP2 + ") goto " + lIguales + ";");
        ctx.emitir("if (" + tP1 + " == -1) goto " + lDistintas + ";");
        ctx.emitir("if (" + tP2 + " == -1) goto " + lDistintas + ";");

        ctx.emitirEtiqueta(lLoop);
        ctx.emitir(tC1 + " = heap[(int)" + tP1 + "];");
        ctx.emitir(tC2 + " = heap[(int)" + tP2 + "];");
        ctx.emitir("if (" + tC1 + " != " + tC2 + ") goto " + lDistintas + ";");
        ctx.emitir("if (" + tC1 + " == -1) goto " + lIguales + ";");
        ctx.emitir(tP1 + " = " + tP1 + " + 1;");
        ctx.emitir(tP2 + " = " + tP2 + " + 1;");
        ctx.emitir("goto " + lLoop + ";");

        ctx.emitirEtiqueta(lIguales);
        ctx.emitir("stack[(int)P] = 1;");
        ctx.emitir("goto " + lFin + ";");
        ctx.emitirEtiqueta(lDistintas);
        ctx.emitir("stack[(int)P] = 0;");
        ctx.emitirEtiqueta(lFin);
        ctx.emitirTablaRetorno(rets);
    }

    private static void emitirReadStr(ContextoC3D ctx, List<Integer> rets) {
        String tBase = ctx.nuevoTemp();
        String tCh = ctx.nuevoTemp();
        String lSaltar = ctx.nuevaEtiqueta();
        String lLoop = ctx.nuevaEtiqueta();
        String lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(READ_STR);
        ctx.emitir(tBase + " = H;");
        ctx.emitirEtiqueta(lSaltar);
        ctx.emitir(tCh + " = getchar();");
        ctx.emitir("if (" + tCh + " == 10) goto " + lSaltar + ";");
        ctx.emitir("if (" + tCh + " == 13) goto " + lSaltar + ";");
        ctx.emitir("if (" + tCh + " == -1) goto " + lFin + ";");
        ctx.emitirEtiqueta(lLoop);
        ctx.emitir("if (" + tCh + " == 10) goto " + lFin + ";");
        ctx.emitir("if (" + tCh + " == 13) goto " + lFin + ";");
        ctx.emitir("if (" + tCh + " == -1) goto " + lFin + ";");
        ctx.agregarAlHeap(tCh);
        ctx.emitir(tCh + " = getchar();");
        ctx.emitir("goto " + lLoop + ";");
        ctx.emitirEtiqueta(lFin);
        ctx.agregarAlHeap(-1);
        ctx.emitir("stack[(int)P] = " + tBase + ";");
        ctx.emitirTablaRetorno(rets);
    }

    private static void emitirReadChar(ContextoC3D ctx, List<Integer> rets) {
        String tCh = ctx.nuevoTemp();
        String lSaltar = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(READ_CHAR);
        ctx.emitirEtiqueta(lSaltar);
        ctx.emitir(tCh + " = getchar();");
        ctx.emitir("if (" + tCh + " == 10) goto " + lSaltar + ";");
        ctx.emitir("if (" + tCh + " == 13) goto " + lSaltar + ";");
        ctx.emitir("stack[(int)P] = " + tCh + ";");
        ctx.emitirTablaRetorno(rets);
    }

    private static void emitirPrintfLiteral(ContextoC3D ctx, String texto) {
        for (int i = 0; i < texto.length(); i++) {
            ctx.emitir("printf(\"%c\", " + (int) texto.charAt(i) + ");");
        }
    }
}
