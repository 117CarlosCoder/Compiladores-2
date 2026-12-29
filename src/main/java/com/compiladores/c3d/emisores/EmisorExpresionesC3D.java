package com.compiladores.c3d.emisores;

import com.compiladores.c3d.base.ContextoC3D;
import com.compiladores.c3d.base.PilaFuncion;
import com.compiladores.c3d.etiquetas.EtiquetasCadenasC3D;
import com.compiladores.c3d.etiquetas.EtiquetasConversionC3D;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tipos.TipoBase;

import java.util.List;


public final class EmisorExpresionesC3D {

    private final ContextoC3D ctx;

    public EmisorExpresionesC3D(ContextoC3D ctx) {
        this.ctx = ctx;
    }

    public void emitirAsignacion(Cuarteta c, PilaFuncion pila) {
        String val = ctx.cargarOperando(c.arg1(), pila);
        ctx.guardarEnDestino(c.resultado(), val, pila);
    }

    public void emitirSumaOConcatenacion(Cuarteta c, PilaFuncion pila) {
        boolean esConcat = ctx.esTipoCadena(c.arg1()) || ctx.esTipoCadena(c.arg2()) || ctx.esTipoCadena(c.resultado());
        if (!esConcat) {
            emitirAritmetica(c, pila);
            return;
        }
        String s1 = asegurarComoCadena(c.arg1(), pila);
        String s2 = asegurarComoCadena(c.arg2(), pila);
        String tRes = ctx.llamarEtiquetaInterna(EtiquetasCadenasC3D.CONCAT_STR, List.of(s1, s2), true, pila);
        ctx.guardarEnDestino(c.resultado(), tRes, pila);
    }

    public void emitirAritmetica(Cuarteta c, PilaFuncion pila) {
        String izq = ctx.cargarOperando(c.arg1(), pila);
        String der = ctx.cargarOperando(c.arg2(), pila);
        String tRes = ctx.obtenerTempDestinoDirecto(c.resultado(), pila);

        String expr = switch (c.op()) {
            case SUMA -> izq + " + " + der;
            case RESTA -> izq + " - " + der;
            case MULT -> izq + " * " + der;
            case MOD -> "(int)" + izq + " % (int)" + der;
            case DIV -> (ctx.esTipoEntero(c.arg1()) && ctx.esTipoEntero(c.arg2()))
                    ? "(int)" + izq + " / (int)" + der
                    : izq + " / " + der;
            default -> izq;
        };
        ctx.emitir(tRes + " = " + expr + ";");
        ctx.guardarSiNoFueDirecto(c.resultado(), tRes, pila);
    }

    public void emitirMenosUnario(Cuarteta c, PilaFuncion pila) {
        String val = ctx.cargarOperando(c.arg1(), pila);
        String tRes = ctx.obtenerTempDestinoDirecto(c.resultado(), pila);
        ctx.emitir(tRes + " = 0 - " + val + ";");
        ctx.guardarSiNoFueDirecto(c.resultado(), tRes, pila);
    }

    public void emitirSaltoCondicional(Cuarteta c, PilaFuncion pila) {
        String izq = ctx.cargarOperando(c.arg1(), pila);
        String der = ctx.cargarOperando(c.arg2(), pila);
        String etq = c.resultadoTexto();

        boolean ambosCadenas = ctx.esTipoCadena(c.arg1()) && ctx.esTipoCadena(c.arg2());
        if (ambosCadenas && (c.op() == OpCuarteta.IF_IGUAL || c.op() == OpCuarteta.IF_DIFERENTE)) {
            String tCmp = ctx.llamarEtiquetaInterna(EtiquetasCadenasC3D.CMP_STR, List.of(izq, der), true, pila);
            String cond = (c.op() == OpCuarteta.IF_IGUAL) ? (tCmp + " == 1") : (tCmp + " == 0");
            ctx.emitir("if (" + cond + ") goto " + etq + ";");
            return;
        }

        String opRel = switch (c.op()) {
            case IF_IGUAL -> "==";
            case IF_DIFERENTE -> "!=";
            case IF_MENOR -> "<";
            case IF_MENOR_IGUAL -> "<=";
            case IF_MAYOR -> ">";
            case IF_MAYOR_IGUAL -> ">=";
            default -> "==";
        };
        ctx.emitir("if (" + izq + " " + opRel + " " + der + ") goto " + etq + ";");
    }

    private String asegurarComoCadena(Operando op, PilaFuncion pila) {
        String val = ctx.cargarOperando(op, pila);
        if (op == null || op.getTipo() == null) return val;
        if (op.getTipo().getDimensiones() == 0 && op.getTipo().getBase() == TipoBase.CADENA) {
            return val;
        }
        return switch (op.getTipo().getBase()) {
            case ENTERO -> ctx.llamarEtiquetaInterna(EtiquetasConversionC3D.INT_TO_STR, List.of(val), true, pila);
            case DECIMAL -> ctx.llamarEtiquetaInterna(EtiquetasConversionC3D.DEC_TO_STR, List.of(val), true, pila);
            case BOOLEANO -> ctx.llamarEtiquetaInterna(EtiquetasConversionC3D.BOOL_TO_STR, List.of(val), true, pila);
            case CARACTER -> ctx.llamarEtiquetaInterna(EtiquetasConversionC3D.CHAR_TO_STR, List.of(val), true, pila);
            default -> val;
        };
    }
}
