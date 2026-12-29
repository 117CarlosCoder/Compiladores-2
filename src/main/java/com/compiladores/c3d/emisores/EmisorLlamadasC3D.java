package com.compiladores.c3d.emisores;

import com.compiladores.c3d.base.ContextoC3D;
import com.compiladores.c3d.base.PilaFuncion;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class EmisorLlamadasC3D {

    private final ContextoC3D ctx;

    public EmisorLlamadasC3D(ContextoC3D ctx) {
        this.ctx = ctx;
    }

    public void emitirCall(Cuarteta c, List<Operando> parametros, PilaFuncion pilaActual) {
        String destinoEtiqueta = c.arg1Texto();
        boolean esSuper = c.arg1() != null && c.arg1().isLlamadaSuper();

        // 1. Cargar argumentos antes de mover P
        List<String> valoresArgs = new ArrayList<>(parametros.size());
        for (Operando p : parametros) {
            valoresArgs.add(ctx.cargarOperando(p, pilaActual));
        }

        // 2. Registrar R# en la función destino y en los métodos sobrescritos
        int idRet = ctx.nuevoIdRetorno();
        PilaFuncion pilaDestino = ctx.getPilas().get(destinoEtiqueta);
        if (pilaDestino != null) pilaDestino.registrarIdRetorno(idRet);

        Map<Integer, String> overrides = esSuper ? null : ctx.getOverridesPorMetodo().get(destinoEtiqueta);
        if (overrides != null) {
            for (String etqSub : overrides.values()) {
                PilaFuncion pilaSub = ctx.getPilas().get(etqSub);
                if (pilaSub != null) pilaSub.registrarIdRetorno(idRet);
            }
        }

        // 3. Armar marco, saltar (con despacho polimórfico si aplica), regresar en R# y restaurar P
        String tRet = ctx.emitirProtocoloLlamada(
                pilaActual.getTamanioSeguro(),
                idRet,
                valoresArgs,
                () -> emitirSaltoConPolimorfismo(destinoEtiqueta, overrides, valoresArgs),
                c.resultado() != null
        );
        if (tRet != null) {
            ctx.guardarEnDestino(c.resultado(), tRet, pilaActual);
        }
    }

    private void emitirSaltoConPolimorfismo(String destinoEtiqueta, Map<Integer, String> overrides, List<String> valoresArgs) {
        if (overrides != null && !overrides.isEmpty() && !valoresArgs.isEmpty()) {
            String tThis = valoresArgs.getFirst();
            String tTipo = ctx.nuevoTemp();
            ctx.emitir(tTipo + " = heap[(int)" + tThis + "];");
            for (Map.Entry<Integer, String> entry : overrides.entrySet()) {
                ctx.emitir("if (" + tTipo + " == " + entry.getKey() + ") goto " + entry.getValue() + ";");
            }
        }
        ctx.emitir("goto " + destinoEtiqueta + ";");
    }

    public void emitirReturn(Cuarteta c, PilaFuncion pila, boolean esUltimaInstruccion) {
        if (c.arg1() != null) {
            String val = ctx.cargarOperando(c.arg1(), pila);
            ctx.emitir("stack[(int)P] = " + val + ";");
        }
        if (!esUltimaInstruccion) {
            ctx.emitir("goto " + pila.getEtiquetaSalida() + ";");
        }
    }
}
