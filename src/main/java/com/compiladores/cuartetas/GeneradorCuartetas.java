package com.compiladores.cuartetas;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.ProyectoAST;
import com.compiladores.ast.expresiones.Identificador;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.cuartetas.base.ConsultaSimbolosCuartetas;
import com.compiladores.cuartetas.base.ContextoCuartetas;
import com.compiladores.cuartetas.generadores.GeneradorControlFlujo;
import com.compiladores.cuartetas.generadores.GeneradorDeclaraciones;
import com.compiladores.cuartetas.generadores.GeneradorExpresiones;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.constructor.FabricaSimbolos;
import com.compiladores.semantico.tabla.TablaSimbolos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GeneradorCuartetas {

    private ContextoCuartetas ctx;
    private ConsultaSimbolosCuartetas consulta;
    private GeneradorExpresiones exprGen;
    private GeneradorDeclaraciones declGen;
    private GeneradorControlFlujo flujoGen;

    public List<Cuarteta> generar(ProyectoAST proyecto, TablaSimbolos tabla) {
        if (proyecto == null || tabla == null) return Collections.emptyList();

        this.ctx = new ContextoCuartetas(tabla);
        this.consulta = new ConsultaSimbolosCuartetas(ctx);
        this.exprGen = new GeneradorExpresiones(ctx, consulta);
        this.declGen = new GeneradorDeclaraciones(ctx, exprGen, consulta);
        this.flujoGen = new GeneradorControlFlujo(ctx, exprGen, this);

        // detectar clases sin constructor
        registrarConstructoresAutomaticos(proyecto);

        for (Programa importado : proyecto.getProgramasImportados().values()) {
            generarProgramaModulo(importado);
        }

        if (proyecto.getPrincipal() != null) {
            Programa principal = proyecto.getPrincipal();
            if ("PigLatin".equals(principal.getLenguaje())) {
                generarProgramaPrincipalPig(principal);
            } else {
                generarProgramaModulo(principal);
            }
        }
        return ctx.obtenerCuartetas();
    }

    private void generarProgramaModulo(Programa programa) {
        ctx.setAmbitoActual(ctx.getTabla().getAmbitoGlobal());
        generarLista(programa.getGlobales());
    }

    private void generarProgramaPrincipalPig(Programa programa) {
        ctx.setAmbitoActual(ctx.getTabla().getAmbitoGlobal());
        Operando mainProc = Operando.funcion(null, "main");
        ctx.emitir(OpCuarteta.PROC, mainProc, null, null);
        generarLista(programa.getGlobales());
        if (!programa.getAmbito().isEmpty()) {
            ctx.enAmbito(programa, () -> generarLista(programa.getAmbito()));
        }
        ctx.emitir(OpCuarteta.ENDPROC, mainProc, null, null);
    }

    public void generarInstruccion(Instruccion inst) {
        if (inst == null) return;
        switch (inst) {
            case DeclaracionVariable dv   -> declGen.generarVariable(dv);
            case DeclaracionArreglo da    -> declGen.generarArreglo(da);
            case Asignacion asig          -> declGen.generarAsignacion(asig);
            case IncrementoDecremento inc -> declGen.generarIncremento(inc);
            case CondicionalSi si         -> flujoGen.generarSi(si);
            case CondicionalSwitch sw     -> flujoGen.generarSwitch(sw);
            case CicloMientras cm         -> flujoGen.generarMientras(cm);
            case CicloHacer ch            -> flujoGen.generarHacer(ch);
            case CicloPara cp             -> flujoGen.generarPara(cp);
            case ControlCiclo cc          -> flujoGen.generarControlCiclo(cc);
            case LlamadaSuper sup         -> exprGen.getLlamadasGen().generarLlamadaSuper(sup);
            case Retorno ret              -> generarRetorno(ret);
            case Impresion imp            -> generarImpresion(imp);
            case Lectura lec              -> generarLectura(lec);
            case InstruccionExpresion ie  -> exprGen.generar(ie.getExpresion());
            case DeclaracionClase dc      -> generarClase(dc);
            case Funcion fn               -> generarFuncion(fn);
            case Bloque b                 -> ctx.enAmbito(b, () -> generarLista(b.getInstrucciones()));
            default -> { }
        }
    }

    private void generarRetorno(Retorno ret) {
        Operando valor = (ret.getValor() != null) ? exprGen.generar(ret.getValor()) : null;
        ctx.emitir(OpCuarteta.RETURN, valor, null, null);
    }

    private void generarImpresion(Impresion imp) {
        List<Expresion> exprs = imp.getExpresiones();
        if (exprs.isEmpty()) {
            if (imp.isSaltoLinea()) ctx.emitir(OpCuarteta.PRINTLN, Operando.cadena(""), null, null);
            return;
        }
        for (int i = 0; i < exprs.size(); i++) {
            Operando val = exprGen.generar(exprs.get(i));
            boolean esUltima = (i == exprs.size() - 1);
            OpCuarteta op = (esUltima && imp.isSaltoLinea()) ? OpCuarteta.PRINTLN : OpCuarteta.PRINT;
            ctx.emitir(op, val, null, null);
        }
    }

    private void generarLectura(Lectura lec) {
        if (lec.getDestino() == null) {
            ctx.emitir(OpCuarteta.READ, null, null, null);
            return;
        }
        if (lec.getDestino() instanceof Identificador id && !consulta.esAtributoImplicito(id.getNombre())) {
            ctx.emitir(OpCuarteta.READ, null, null, consulta.operandoVariable(id.getNombre()));
            return;
        }
        Operando temp = ctx.nuevoTemporal(null);
        ctx.emitir(OpCuarteta.READ, null, null, temp);
        declGen.escribirEnDestino(lec.getDestino(), temp);
    }

    private void generarClase(DeclaracionClase dc) {
        ctx.enClase(dc.getNombre(), () -> ctx.enAmbito(dc, () -> {
            if (dc.getConstructores().isEmpty() && ctx.tieneConstructorAutomatico(dc.getNombre())) {
                Operando proc = Operando.funcion(null, dc.getNombre() + "_" + dc.getNombre());
                ctx.emitir(OpCuarteta.PROC, proc, null, null);
                emitirSuperVacioSiAplica(dc);
                declGen.inicializarAtributosClase(dc);
                ctx.emitir(OpCuarteta.ENDPROC, proc, null, null);
            }
            for (Constructor cons : dc.getConstructores()) {
                Operando proc = consulta.subrutinaConstructor(
                        dc.getNombre(), FabricaSimbolos.extraerTipos(cons.getParametros()));
                ctx.emitir(OpCuarteta.PROC, proc, null, null);
                ctx.enAmbito(cons, () -> generarCuerpoConstructor(dc, cons));
                ctx.emitir(OpCuarteta.ENDPROC, proc, null, null);
            }
            for (Funcion metodo : dc.getMetodos()) {
                Operando proc = consulta.subrutinaMetodo(
                        dc.getNombre(), metodo.getNombre(), FabricaSimbolos.extraerTipos(metodo.getParametros()));
                ctx.emitir(OpCuarteta.PROC, proc, null, null);
                ctx.enAmbito(metodo, () -> generarBloqueSinAmbito(metodo.getAmbito()));
                ctx.emitir(OpCuarteta.ENDPROC, proc, null, null);
            }
        }));
    }

    private void generarCuerpoConstructor(DeclaracionClase dc, Constructor cons) {
        List<Instruccion> insts = (cons.getAmbito() != null) ? cons.getAmbito().getInstrucciones() : List.of();
        int indiceInicio = 0;
        if (!insts.isEmpty() && insts.getFirst() instanceof LlamadaSuper sup) {
            exprGen.getLlamadasGen().generarLlamadaSuper(sup);
            indiceInicio = 1;
        } else {
            emitirSuperVacioSiAplica(dc);
        }
        declGen.inicializarAtributosClase(dc);
        for (int i = indiceInicio; i < insts.size(); i++) {
            generarInstruccion(insts.get(i));
        }
    }

    private void emitirSuperVacioSiAplica(DeclaracionClase dc) {
        String padre = dc.getNombrePadre();
        if (padre == null || padre.isBlank()) return;
        if (!tieneConstructorVacioCallable(padre)) return;
        Operando subPadre = consulta.subrutinaConstructor(padre, Collections.emptyList());
        ctx.emitir(OpCuarteta.PARAM, consulta.operandoThis(), null, null);
        ctx.emitir(OpCuarteta.CALL, subPadre, Operando.entero(1), null);
    }

    private void registrarConstructoresAutomaticos(ProyectoAST proyecto) {
        List<DeclaracionClase> todas = new ArrayList<>();
        for (Programa p : proyecto.getProgramasImportados().values()) recolectarClases(p, todas);
        if (proyecto.getPrincipal() != null) recolectarClases(proyecto.getPrincipal(), todas);

        // una clase hija sin constructor hereda  si su padre requiere constructor vacío
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (DeclaracionClase dc : todas) {
                if (!dc.getConstructores().isEmpty() || ctx.tieneConstructorAutomatico(dc.getNombre())) continue;
                boolean necesita = tieneAtributosConValorInicial(dc)
                        || (dc.getNombrePadre() != null && tieneConstructorVacioCallable(dc.getNombrePadre()));
                if (necesita) {
                    ctx.registrarConstructorAutomatico(dc.getNombre());
                    cambio = true;
                }
            }
        }
    }

    private void recolectarClases(Programa prog, List<DeclaracionClase> destino) {
        for (Instruccion inst : prog.getGlobales()) {
            if (inst instanceof DeclaracionClase dc) destino.add(dc);
        }
    }

    private boolean tieneAtributosConValorInicial(DeclaracionClase dc) {
        for (Instruccion attr : dc.getAtributos()) {
            if (attr instanceof DeclaracionVariable dv && dv.getValorInicial() != null) return true;
            if (attr instanceof DeclaracionArreglo da && da.getValorInicial() != null) return true;
        }
        return false;
    }

    private boolean tieneConstructorVacioCallable(String nombreClase) {
        if (ctx.tieneConstructorAutomatico(nombreClase)) return true;
        var amb = ctx.getJerarquia().obtenerAmbito(nombreClase);
        if (amb == null) return false;
        return amb.buscarPorNombreEnActual(nombreClase).stream()
                .anyMatch(s -> s.getCategoria() == com.compiladores.semantico.tabla.CategoriaSimbolo.CONSTRUCTOR
                        && s.getTiposParametros().isEmpty());
    }

    private void generarFuncion(Funcion fn) {
        Operando proc = consulta.subrutinaFuncion(
                fn.getNombre(), FabricaSimbolos.extraerTipos(fn.getParametros()));
        ctx.emitir(OpCuarteta.PROC, proc, null, null);
        ctx.enAmbito(fn, () -> generarBloqueSinAmbito(fn.getAmbito()));
        ctx.emitir(OpCuarteta.ENDPROC, proc, null, null);
    }

    private void generarBloqueSinAmbito(Bloque bloque) {
        if (bloque != null) generarLista(bloque.getInstrucciones());
    }

    private void generarLista(List<Instruccion> instrucciones) {
        if (instrucciones == null) return;
        for (Instruccion inst : instrucciones) generarInstruccion(inst);
    }
}
