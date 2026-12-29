package com.compiladores.c3d.emisores;

import com.compiladores.c3d.base.ContextoC3D;
import com.compiladores.c3d.base.PilaFuncion;
import com.compiladores.c3d.etiquetas.EtiquetasCadenasC3D;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

import java.util.Collections;
import java.util.List;

public final class EmisorEntradaSalidaC3D {

    private final ContextoC3D ctx;

    public EmisorEntradaSalidaC3D(ContextoC3D ctx) {
        this.ctx = ctx;
    }

    public void emitirPrint(Cuarteta c, boolean conSalto, PilaFuncion pila) {
        Operando op = c.arg1();
        if (op != null && !esCadenaVaciaLiteral(op)) {
            String val = ctx.cargarOperando(op, pila);
            Tipo tipo = op.getTipo();
            if (tipo != null && tipo.getDimensiones() == 0) {
                switch (tipo.getBase()) {
                    case ENTERO -> ctx.emitir("printf(\"%d\", (int)" + val + ");");
                    case DECIMAL -> ctx.emitir("printf(\"%g\", " + val + ");");
                    case CARACTER -> ctx.emitir("printf(\"%c\", (char)" + val + ");");
                    case BOOLEANO -> ctx.llamarEtiquetaInterna(EtiquetasCadenasC3D.PRINT_BOOL, List.of(val), false, pila);
                    case CADENA -> ctx.llamarEtiquetaInterna(EtiquetasCadenasC3D.PRINT_STR, List.of(val), false, pila);
                    case NULO -> ctx.llamarEtiquetaInterna(EtiquetasCadenasC3D.PRINT_STR, List.of("-1"), false, pila);
                    default -> ctx.emitir("printf(\"%g\", " + val + ");");
                }
            } else {
                ctx.emitir("printf(\"%g\", " + val + ");");
            }
        }
        if (conSalto) {
            ctx.emitir("printf(\"%c\", 10);");
        }
    }

    public void emitirRead(Cuarteta c, PilaFuncion pila) {
        Operando dest = c.resultado();
        if (dest == null) {
            String tIgn = ctx.nuevoTemp();
            ctx.emitir("scanf(\"%f\", &" + tIgn + ");");
            return;
        }
        Tipo tipo = dest.getTipo();
        if (tipo != null && tipo.getDimensiones() == 0 && tipo.getBase() == TipoBase.CADENA) {
            String tStr = ctx.llamarEtiquetaInterna(EtiquetasCadenasC3D.READ_STR, Collections.emptyList(), true, pila);
            ctx.guardarEnDestino(dest, tStr, pila);
            return;
        }
        if (tipo != null && tipo.getDimensiones() == 0 && tipo.getBase() == TipoBase.CARACTER) {
            String tCh = ctx.llamarEtiquetaInterna(EtiquetasCadenasC3D.READ_CHAR, Collections.emptyList(), true, pila);
            ctx.guardarEnDestino(dest, tCh, pila);
            return;
        }
        String tVal = ctx.nuevoTemp();
        ctx.emitir("scanf(\"%f\", &" + tVal + ");");
        ctx.guardarEnDestino(dest, tVal, pila);
    }

    private static boolean esCadenaVaciaLiteral(Operando op) {
        return op.getCategoria() == Operando.Categoria.LITERAL
                && op.getTipo() != null
                && op.getTipo().getBase() == TipoBase.CADENA
                && "".equals(String.valueOf(op.getValor()));
    }
}
