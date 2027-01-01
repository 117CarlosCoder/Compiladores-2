package com.compiladores.riscv;

import com.compiladores.c3d.base.AnalizadorPilaC3D;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.riscv.base.ContextoRiscV;
import com.compiladores.riscv.base.MarcoRiscV;
import com.compiladores.riscv.emisores.EmisorAritmeticaRiscV;
import com.compiladores.riscv.emisores.EmisorEntradaSalidaRiscV;
import com.compiladores.riscv.emisores.EmisorHeapRiscV;
import com.compiladores.riscv.emisores.EmisorLlamadasRiscV;
import com.compiladores.riscv.funciones.FuncionesCadenasRiscV;
import com.compiladores.semantico.tabla.TablaSimbolos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GeneradorRiscV {

    public String generar(List<Cuarteta> cuartetas, TablaSimbolos tabla) {
        if (cuartetas == null || cuartetas.isEmpty()) {
            return generarProgramaVacio();
        }

        // Reutiliza el análisis de bloques, herencia y @Override ya existente
        AnalizadorPilaC3D.AnalisisPrograma analisis = AnalizadorPilaC3D.analizar(cuartetas, tabla);
        Map<String, MarcoRiscV> marcos = new LinkedHashMap<>();
        List<AnalizadorPilaC3D.BloqueFuncion> funciones = new ArrayList<>();
        AnalizadorPilaC3D.BloqueFuncion bloqueMain = null;

        for (AnalizadorPilaC3D.BloqueFuncion b : analisis.bloques()) {
            marcos.put(b.nombre(), new MarcoRiscV(b, tabla));
            if ("main".equals(b.nombre())) bloqueMain = b;
            else funciones.add(b);
        }

        ContextoRiscV ctx = new ContextoRiscV(tabla, analisis, marcos);
        EmisorAritmeticaRiscV arit = new EmisorAritmeticaRiscV(ctx);
        EmisorHeapRiscV heap = new EmisorHeapRiscV(ctx);
        EmisorLlamadasRiscV llamadas = new EmisorLlamadasRiscV(ctx);
        EmisorEntradaSalidaRiscV io = new EmisorEntradaSalidaRiscV(ctx);

        // 1. Emitir .text (main primero, luego funciones/métodos y al final funciones internas usadas)
        if (bloqueMain != null) {
            emitirFuncion(bloqueMain, ctx, arit, heap, llamadas, io);
        } else {
            ctx.emitirEtiqueta("main");
            ctx.emitir("li a7, 10");
            ctx.emitir("ecall");
        }

        for (AnalizadorPilaC3D.BloqueFuncion b : funciones) {
            emitirFuncion(b, ctx, arit, heap, llamadas, io);
        }

        FuncionesCadenasRiscV.emitirUsadas(ctx);

        return ctx.getDatos().construirSeccionData()
                + "\n.text\n.globl main\n\n"
                + ctx.getCodigoText();
    }

    private void emitirFuncion(AnalizadorPilaC3D.BloqueFuncion bloque, ContextoRiscV ctx,
                               EmisorAritmeticaRiscV arit, EmisorHeapRiscV heap,
                               EmisorLlamadasRiscV llamadas, EmisorEntradaSalidaRiscV io) {
        MarcoRiscV marco = ctx.getMarcos().get(bloque.nombre());
        ctx.emitirLineaVacia();
        ctx.emitirComentario("===== " + bloque.nombre() + " (marco = " + marco.getTamanoMarco() + " bytes) =====");
        ctx.emitirEtiqueta(bloque.nombre());
        llamadas.emitirPrologo(marco);

        List<Operando> parametrosPendientes = new ArrayList<>();
        List<Cuarteta> lista = bloque.cuartetas();

        for (int i = 0; i < lista.size(); i++) {
            Cuarteta c = lista.get(i);
            switch (c.op()) {
                case PARAM -> parametrosPendientes.add(c.arg1());
                case CALL -> {
                    llamadas.emitirCall(c, parametrosPendientes, marco);
                    parametrosPendientes.clear();
                }
                case ASIG -> arit.emitirAsignacion(c, marco);
                case SUMA -> arit.emitirSumaOConcatenacion(c, marco);
                case RESTA, MULT, DIV, MOD -> arit.emitirAritmetica(c, marco);
                case MENOS -> arit.emitirMenosUnario(c, marco);
                case LABEL -> ctx.emitirEtiqueta(c.resultadoTexto());
                case GOTO -> ctx.emitir("j " + c.resultadoTexto());
                case IF_IGUAL, IF_DIFERENTE, IF_MENOR, IF_MENOR_IGUAL, IF_MAYOR, IF_MAYOR_IGUAL ->
                        arit.emitirSaltoCondicional(c, marco);
                case NEW -> heap.emitirNew(c, marco);
                case GET_FIELD -> heap.emitirGetField(c, marco);
                case SET_FIELD -> heap.emitirSetField(c, marco);
                case ARR_NEW -> heap.emitirArrNew(c, marco);
                case ARR_GET -> heap.emitirArrGet(c, marco);
                case ARR_SET -> heap.emitirArrSet(c, marco);
                case ARR_LEN -> heap.emitirArrLen(c, marco);
                case RETURN -> llamadas.emitirReturn(c, marco, i == lista.size() - 1);
                case PRINT -> io.emitirPrint(c, false, marco);
                case PRINTLN -> io.emitirPrint(c, true, marco);
                case READ -> io.emitirRead(c, marco);
                default -> {
                }
            }
        }
        llamadas.emitirEpilogo(marco);
    }

    private String generarProgramaVacio() {
        return """
                .data

                .text
                .globl main

                main:
                    li a7, 10
                    ecall
                """;
    }
}
