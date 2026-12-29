package com.compiladores.cuartetas.generadores;

import com.compiladores.ast.Instruccion;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.cuartetas.GeneradorCuartetas;
import com.compiladores.cuartetas.base.ContextoCuartetas;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;

import java.util.ArrayList;
import java.util.List;

public class GeneradorControlFlujo {

    private final ContextoCuartetas ctx;
    private final GeneradorExpresiones exprGen;
    private final GeneradorCuartetas generador;

    public GeneradorControlFlujo(ContextoCuartetas ctx, GeneradorExpresiones exprGen, GeneradorCuartetas generador) {
        this.ctx = ctx;
        this.exprGen = exprGen;
        this.generador = generador;
    }

    public void generarSi(CondicionalSi si) {
        boolean tieneOtrasRamas = !si.getSinoSi().isEmpty() || si.getSino() != null;

        if (!tieneOtrasRamas) {
            Operando lVerdadero = ctx.nuevaEtiqueta();
            Operando lFin = ctx.nuevaEtiqueta();
            exprGen.generarSalto(si.getCondicion(), lVerdadero, lFin);
            ctx.emitirEtiqueta(lVerdadero);
            generarBloque(si.getEntonces());
            ctx.emitirEtiqueta(lFin);
            return;
        }

        Operando lVerdadero = ctx.nuevaEtiqueta();
        Operando lSiguiente = ctx.nuevaEtiqueta();
        Operando lFin = ctx.nuevaEtiqueta();

        // Rama principal
        exprGen.generarSalto(si.getCondicion(), lVerdadero, lSiguiente);
        ctx.emitirEtiqueta(lVerdadero);
        generarBloque(si.getEntonces());
        ctx.emitirSalto(lFin);
        ctx.emitirEtiqueta(lSiguiente);

        // Ramas sino si / aliter (cond)
        for (CondicionalSi rama : si.getSinoSi()) {
            Operando lRamaV = ctx.nuevaEtiqueta();
            Operando lSigRama = ctx.nuevaEtiqueta();
            exprGen.generarSalto(rama.getCondicion(), lRamaV, lSigRama);
            ctx.emitirEtiqueta(lRamaV);
            generarBloque(rama.getEntonces());
            ctx.emitirSalto(lFin);
            ctx.emitirEtiqueta(lSigRama);
        }

        // Rama sino / aliter / contrario
        if (si.getSino() != null) {
            generarBloque(si.getSino());
        }
        ctx.emitirEtiqueta(lFin);
    }

    public void generarSwitch(CondicionalSwitch sw) {
        Operando valExpr = exprGen.generar(sw.getExpresion());
        Operando lFin = ctx.nuevaEtiqueta();
        Operando lDefecto = (sw.getDefecto() != null) ? ctx.nuevaEtiqueta() : lFin;

        List<Operando> etiquetasCasos = new ArrayList<>();
        for (int i = 0; i < sw.getCasos().size(); i++) {
            etiquetasCasos.add(ctx.nuevaEtiqueta());
        }

        ctx.enSwitch(lFin, () -> ctx.enAmbito(sw, () -> {
            for (int i = 0; i < sw.getCasos().size(); i++) {
                Operando valCaso = exprGen.generar(sw.getCasos().get(i).getValor());
                ctx.emitir(OpCuarteta.IF_IGUAL, valExpr, valCaso, etiquetasCasos.get(i));
            }
            ctx.emitirSalto(lDefecto);

            for (int i = 0; i < sw.getCasos().size(); i++) {
                CasoSwitch caso = sw.getCasos().get(i);
                ctx.emitirEtiqueta(etiquetasCasos.get(i));
                ctx.enAmbito(caso, () -> generarLista(caso.getInstrucciones()));
            }

            if (sw.getDefecto() != null) {
                ctx.emitirEtiqueta(lDefecto);
                generarBloque(sw.getDefecto());
            }
            ctx.emitirEtiqueta(lFin);
        }));
    }

    public void generarMientras(CicloMientras cm) {
        Operando lInicio = ctx.nuevaEtiqueta();
        Operando lCuerpo = ctx.nuevaEtiqueta();
        Operando lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(lInicio);
        exprGen.generarSalto(cm.getCondicion(), lCuerpo, lFin);
        ctx.emitirEtiqueta(lCuerpo);
        ctx.enCiclo(lInicio, lFin, () -> generarBloque(cm.getAmbito()));
        ctx.emitirSalto(lInicio);
        ctx.emitirEtiqueta(lFin);
    }

    public void generarHacer(CicloHacer ch) {
        Operando lInicio = ctx.nuevaEtiqueta();
        Operando lCond = ctx.nuevaEtiqueta();
        Operando lFin = ctx.nuevaEtiqueta();

        ctx.emitirEtiqueta(lInicio);
        ctx.enCiclo(lCond, lFin, () -> generarBloque(ch.getAmbito()));
        ctx.emitirEtiqueta(lCond);
        exprGen.generarSalto(ch.getCondicion(), lInicio, lFin);
        ctx.emitirEtiqueta(lFin);
    }

    public void generarPara(CicloPara cp) {
        ctx.enAmbito(cp, () -> {
            generador.generarInstruccion(cp.getInicio());
            Operando lCond = ctx.nuevaEtiqueta();
            Operando lCuerpo = (cp.getCondicion() != null) ? ctx.nuevaEtiqueta() : null;
            Operando lPaso = ctx.nuevaEtiqueta();
            Operando lFin = ctx.nuevaEtiqueta();

            ctx.emitirEtiqueta(lCond);
            if (cp.getCondicion() != null) {
                exprGen.generarSalto(cp.getCondicion(), lCuerpo, lFin);
                ctx.emitirEtiqueta(lCuerpo);
            }
            ctx.enCiclo(lPaso, lFin, () -> {
                if (cp.getAmbito() != null) generarLista(cp.getAmbito().getInstrucciones());
            });
            ctx.emitirEtiqueta(lPaso);
            generador.generarInstruccion(cp.getPaso());
            ctx.emitirSalto(lCond);
            ctx.emitirEtiqueta(lFin);
        });
    }

    public void generarControlCiclo(ControlCiclo cc) {
        if ("ROMPER".equals(cc.getTipo()) && ctx.etiquetaRomper() != null) {
            ctx.emitirSalto(ctx.etiquetaRomper());
        } else if ("CONTINUAR".equals(cc.getTipo()) && ctx.etiquetaContinuar() != null) {
            ctx.emitirSalto(ctx.etiquetaContinuar());
        }
    }

    private void generarBloque(Bloque bloque) {
        if (bloque != null) {
            ctx.enAmbito(bloque, () -> generarLista(bloque.getInstrucciones()));
        }
    }

    private void generarLista(List<Instruccion> instrucciones) {
        if (instrucciones == null) return;
        for (Instruccion inst : instrucciones) {
            generador.generarInstruccion(inst);
        }
    }
}
