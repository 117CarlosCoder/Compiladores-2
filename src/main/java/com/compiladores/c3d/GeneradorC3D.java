package com.compiladores.c3d;

import com.compiladores.c3d.base.AnalizadorPilaC3D;
import com.compiladores.c3d.base.ContextoC3D;
import com.compiladores.c3d.base.PilaFuncion;
import com.compiladores.c3d.emisores.EmisorEntradaSalidaC3D;
import com.compiladores.c3d.emisores.EmisorExpresionesC3D;
import com.compiladores.c3d.emisores.EmisorHeapC3D;
import com.compiladores.c3d.emisores.EmisorLlamadasC3D;
import com.compiladores.c3d.etiquetas.EtiquetasCadenasC3D;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.TablaSimbolos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GeneradorC3D {

    private static final int TAM_MEMORIA = 300000;

    public String generar(List<Cuarteta> cuartetas, TablaSimbolos tabla) {
        if (cuartetas == null || cuartetas.isEmpty()) {
            return generarProgramaVacio();
        }

        AnalizadorPilaC3D.AnalisisPrograma analisis = AnalizadorPilaC3D.analizar(cuartetas, tabla);
        ContextoC3D ctx = new ContextoC3D(tabla, analisis);

        EmisorExpresionesC3D exprEmisor = new EmisorExpresionesC3D(ctx);
        EmisorHeapC3D heapEmisor = new EmisorHeapC3D(ctx);
        EmisorLlamadasC3D llamadasEmisor = new EmisorLlamadasC3D(ctx);
        EmisorEntradaSalidaC3D ioEmisor = new EmisorEntradaSalidaC3D(ctx);

        List<AnalizadorPilaC3D.BloqueFuncion> funciones = new ArrayList<>();
        AnalizadorPilaC3D.BloqueFuncion bloqueMain = null;
        for (AnalizadorPilaC3D.BloqueFuncion b : analisis.bloques()) {
            if ("main".equals(b.nombre())) bloqueMain = b;
            else funciones.add(b);
        }

        // emitir el código C3D
        Map<String, String> codigoPorFuncion = new LinkedHashMap<>();
        if (bloqueMain != null) {
            codigoPorFuncion.put("main", emitirCodigoFuncion(bloqueMain, ctx, exprEmisor, heapEmisor, llamadasEmisor, ioEmisor));
        }
        for (AnalizadorPilaC3D.BloqueFuncion b : funciones) {
            codigoPorFuncion.put(b.nombre(), emitirCodigoFuncion(b, ctx, exprEmisor, heapEmisor, llamadasEmisor, ioEmisor));
        }

        // main -> goto FIN -> funciones + tablas de retorno -> etiquetas internas usadas -> FIN
        StringBuilder codigoFinal = new StringBuilder();
        if (bloqueMain != null) {
            PilaFuncion pMain = ctx.getPilas().get("main");
            codigoFinal.append("    // ===== MAIN (P = 0, stack = ").append(pMain.getTamanioSeguro()).append(") =====\n");
            codigoFinal.append(codigoPorFuncion.get("main"));
        }
        codigoFinal.append("    goto FIN;\n");

        for (AnalizadorPilaC3D.BloqueFuncion b : funciones) {
            PilaFuncion pila = ctx.getPilas().get(b.nombre());
            codigoFinal.append("\n    // ===== ").append(b.nombre())
                    .append(" (stack = ").append(pila.getTamanioSeguro()).append(") =====\n");
            codigoFinal.append(b.nombre()).append(":\n");
            codigoFinal.append(codigoPorFuncion.get(b.nombre()));
            codigoFinal.append(pila.getEtiquetaSalida()).append(":\n");
            ctx.emitirTablaRetornoEn(codigoFinal, pila.getIdsRetorno());
        }

        ctx.getCodigoC3D().setLength(0);
        EtiquetasCadenasC3D.emitirUsadas(ctx);
        codigoFinal.append(ctx.getCodigoC3D());

        return envolverEnProgramaC(codigoFinal.toString(), ctx.getTotalTemporales());
    }

    private String emitirCodigoFuncion(AnalizadorPilaC3D.BloqueFuncion bloque, ContextoC3D ctx,
                                       EmisorExpresionesC3D expr, EmisorHeapC3D heap,
                                       EmisorLlamadasC3D llamadas, EmisorEntradaSalidaC3D io) {
        ctx.getCodigoC3D().setLength(0);
        ctx.reiniciarTemporalesFuncion();
        PilaFuncion pila = ctx.getPilas().get(bloque.nombre());

        List<Operando> parametrosPendientes = new ArrayList<>();
        List<Cuarteta> lista = bloque.cuartetas();

        for (int i = 0; i < lista.size(); i++) {
            Cuarteta c = lista.get(i);
            switch (c.op()) {
                case PARAM -> parametrosPendientes.add(c.arg1());
                case CALL -> {
                    llamadas.emitirCall(c, parametrosPendientes, pila);
                    parametrosPendientes.clear();
                }
                case ASIG -> expr.emitirAsignacion(c, pila);
                case SUMA -> expr.emitirSumaOConcatenacion(c, pila);
                case RESTA, MULT, DIV, MOD -> expr.emitirAritmetica(c, pila);
                case MENOS -> expr.emitirMenosUnario(c, pila);
                case LABEL -> ctx.emitirEtiqueta(c.resultadoTexto());
                case GOTO -> ctx.emitir("goto " + c.resultadoTexto() + ";");
                case IF_IGUAL, IF_DIFERENTE, IF_MENOR, IF_MENOR_IGUAL, IF_MAYOR, IF_MAYOR_IGUAL ->
                        expr.emitirSaltoCondicional(c, pila);
                case NEW -> heap.emitirNew(c, pila);
                case GET_FIELD -> heap.emitirGetField(c, pila);
                case SET_FIELD -> heap.emitirSetField(c, pila);
                case ARR_NEW -> heap.emitirArrNew(c, pila);
                case ARR_GET -> heap.emitirArrGet(c, pila);
                case ARR_SET -> heap.emitirArrSet(c, pila);
                case ARR_LEN -> heap.emitirArrLen(c, pila);
                case RETURN -> llamadas.emitirReturn(c, pila, i == lista.size() - 1);
                case PRINT -> io.emitirPrint(c, false, pila);
                case PRINTLN -> io.emitirPrint(c, true, pila);
                case READ -> io.emitirRead(c, pila);
                default -> {
                }
            }
        }
        return ctx.getCodigoC3D().toString();
    }

    private String envolverEnProgramaC(String codigoC3D, int totalTemporales) {
        StringBuilder sb = new StringBuilder(codigoC3D.length() + 512);
        sb.append("#include <stdio.h>\n\n");
        sb.append("float stack[").append(TAM_MEMORIA).append("];\n");
        sb.append("float heap[").append(TAM_MEMORIA).append("];\n");
        sb.append("float P;\n");
        sb.append("float H;\n");

        if (totalTemporales > 0) {
            sb.append("float ");
            for (int i = 1; i <= totalTemporales; i++) {
                if (i > 1) sb.append(i % 12 == 1 ? ",\n      " : ", ");
                sb.append("t").append(i);
            }
            sb.append(";\n");
        }

        sb.append("\nint main() {\n");
        sb.append("    P = 0;\n");
        sb.append("    H = 0;\n\n");
        sb.append(codigoC3D);
        sb.append("\nFIN:\n");
        sb.append("    return 0;\n");
        sb.append("}\n");
        return sb.toString();
    }

    private String generarProgramaVacio() {
        return """
                #include <stdio.h>

                float stack[1000];
                float heap[1000];
                float P;
                float H;

                int main() {
                    P = 0;
                    H = 0;
                FIN:
                    return 0;
                }
                """;
    }
}
