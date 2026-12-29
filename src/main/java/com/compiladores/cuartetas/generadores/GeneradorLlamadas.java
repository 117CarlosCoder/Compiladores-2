package com.compiladores.cuartetas.generadores;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.expresiones.*;
import com.compiladores.ast.instrucciones.LlamadaSuper;
import com.compiladores.cuartetas.base.ConsultaSimbolosCuartetas;
import com.compiladores.cuartetas.base.ContextoCuartetas;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GeneradorLlamadas {

    private final ContextoCuartetas ctx;
    private final GeneradorExpresiones exprGen;
    private final ConsultaSimbolosCuartetas consulta;

    public GeneradorLlamadas(ContextoCuartetas ctx, GeneradorExpresiones exprGen, ConsultaSimbolosCuartetas consulta) {
        this.ctx = ctx;
        this.exprGen = exprGen;
        this.consulta = consulta;
    }

    public Operando generarLlamada(Llamada llamada) {
        // Evaluar todos los argumentos antes de emitir PARAM para no mezclar llamadas anidadas
        List<Operando> args = evaluarArgumentos(llamada.getArgumentos());
        Simbolo elegido = ctx.getTabla().obtenerSimboloResuelto(llamada);
        Expresion funcion = llamada.getFuncion();

        if (funcion instanceof Identificador id) {
            boolean esMetodo = elegido != null && elegido.getCategoria() == CategoriaSimbolo.METODO;
            Operando sub = (elegido != null)
                    ? consulta.subrutinaDeSimbolo(elegido)
                    : Operando.funcion(null, id.getNombre());
            if (esMetodo) {
                ctx.emitir(OpCuarteta.PARAM, consulta.operandoThis(), null, null);
                emitirParams(args);
                return emitirCall(sub, args.size() + 1, elegido);
            }
            emitirParams(args);
            return emitirCall(sub, args.size(), elegido);
        }

        if (funcion instanceof AccesoAtributo acc) {
            boolean esSuper = acc.getObjeto() instanceof Identificador id && "super".equals(id.getNombre());
            Operando receptor = esSuper ? consulta.operandoThis() : exprGen.generar(acc.getObjeto());
            Operando subBase = (elegido != null)
                    ? consulta.subrutinaDeSimbolo(elegido)
                    : Operando.funcion(null, acc.getAtributo());
            Operando sub = esSuper
                    ? Operando.metodoSuper(subBase.getSimbolo(), subBase.getTexto())
                    : subBase;
            ctx.emitir(OpCuarteta.PARAM, receptor, null, null);
            emitirParams(args);
            return emitirCall(sub, args.size() + 1, elegido);
        }
        return null;
    }

    public Operando generarNuevoObjeto(NuevoObjeto nuevo) {
        return generarNuevoObjetoEnDestino(nuevo, ctx.nuevoTemporal(Tipo.clase(nuevo.getNombreClase())));
    }

    public Operando generarNuevoObjetoEnDestino(NuevoObjeto nuevo, Operando destino) {
        List<Operando> args = evaluarArgumentos(nuevo.getArgumentos());
        String clase = nuevo.getNombreClase();
        ctx.emitir(OpCuarteta.NEW, Operando.referencia(clase, Tipo.clase(clase)), null, destino);

        Simbolo consElegido = ctx.getTabla().obtenerSimboloResuelto(nuevo);
        if (consElegido != null) {
            ctx.emitir(OpCuarteta.PARAM, destino, null, null);
            emitirParams(args);
            ctx.emitir(OpCuarteta.CALL, consulta.subrutinaDeSimbolo(consElegido), Operando.entero(args.size() + 1), null);
        } else if (args.isEmpty() && ctx.tieneConstructorAutomatico(clase)) {
            ctx.emitir(OpCuarteta.PARAM, destino, null, null);
            ctx.emitir(OpCuarteta.CALL, Operando.funcion(null, clase + "_" + clase), Operando.entero(1), null);
        }
        return destino;
    }

    public Operando generarNuevoArreglo(NuevoArreglo nuevo) {
        List<Operando> dims = evaluarArgumentos(nuevo.getDimensiones());
        Tipo tipoBase = Tipo.desdeTexto(nuevo.getTipoBase());
        Tipo tipoArr = Tipo.desdeTexto(nuevo.getTipoBase(), nuevo.getDimensiones().size());
        Operando temp = ctx.nuevoTemporal(tipoArr);
        asignarArregloMultidimensional(Operando.referencia(nuevo.getTipoBase(), tipoBase), dims, 0, temp);
        return temp;
    }

    public void asignarArregloMultidimensional(Operando refTipoBase, List<Operando> dims, int nivel, Operando destino) {
        if (dims == null || dims.isEmpty()) {
            ctx.emitir(OpCuarteta.ARR_NEW, refTipoBase, Operando.entero(0), destino);
            return;
        }
        Operando tamNivel = dims.get(nivel);
        ctx.emitir(OpCuarteta.ARR_NEW, refTipoBase, tamNivel, destino);
        if (nivel + 1 >= dims.size()) return;

        // Asignar subarreglos para dimensiones anidadas
        Operando idx = ctx.nuevoTemporal(com.compiladores.semantico.analizador.VerificadorTipos.ENTERO);
        Operando lCond = ctx.nuevaEtiqueta();
        Operando lCuerpo = ctx.nuevaEtiqueta();
        Operando lFin = ctx.nuevaEtiqueta();
        ctx.emitir(OpCuarteta.ASIG, Operando.entero(0), null, idx);
        ctx.emitirEtiqueta(lCond);
        ctx.emitir(OpCuarteta.IF_MENOR, idx, tamNivel, lCuerpo);
        ctx.emitirSalto(lFin);
        ctx.emitirEtiqueta(lCuerpo);

        Tipo subTipo = (refTipoBase.getTipo() != null)
                ? new Tipo(refTipoBase.getTipo().getBase(), refTipoBase.getTipo().getNombreTipo(), dims.size() - nivel - 1)
                : null;
        Operando subArr = ctx.nuevoTemporal(subTipo);
        asignarArregloMultidimensional(refTipoBase, dims, nivel + 1, subArr);
        ctx.emitir(OpCuarteta.ARR_SET, subArr, idx, destino);

        Operando sig = ctx.nuevoTemporal(com.compiladores.semantico.analizador.VerificadorTipos.ENTERO);
        ctx.emitir(OpCuarteta.SUMA, idx, Operando.entero(1), sig);
        ctx.emitir(OpCuarteta.ASIG, sig, null, idx);
        ctx.emitirSalto(lCond);
        ctx.emitirEtiqueta(lFin);
    }

    public void generarLlamadaSuper(LlamadaSuper sup) {
        List<Operando> args = evaluarArgumentos(sup.getArgumentos());
        Simbolo consElegido = ctx.getTabla().obtenerSimboloResuelto(sup);
        String padre = ctx.getJerarquia().obtenerPadre(ctx.getClaseActual());
        Operando sub = (consElegido != null)
                ? consulta.subrutinaDeSimbolo(consElegido)
                : consulta.subrutinaConstructor(padre != null ? padre : "super", Collections.emptyList());

        ctx.emitir(OpCuarteta.PARAM, consulta.operandoThis(), null, null);
        emitirParams(args);
        ctx.emitir(OpCuarteta.CALL, sub, Operando.entero(args.size() + 1), null);
    }

    private Operando emitirCall(Operando sub, int totalParams, Simbolo simbolo) {
        boolean esVacio = simbolo != null && simbolo.getTipo() != null && simbolo.getTipo().getBase() == TipoBase.VACIO;
        Operando destino = esVacio ? null : ctx.nuevoTemporal(simbolo != null ? simbolo.getTipo() : null);
        ctx.emitir(OpCuarteta.CALL, sub, Operando.entero(totalParams), destino);
        return destino;
    }

    private List<Operando> evaluarArgumentos(List<Expresion> argumentos) {
        List<Operando> valores = new ArrayList<>();
        if (argumentos == null) return valores;
        for (Expresion arg : argumentos) {
            valores.add(exprGen.generar(arg));
        }
        return valores;
    }

    private void emitirParams(List<Operando> args) {
        for (Operando arg : args) {
            ctx.emitir(OpCuarteta.PARAM, arg, null, null);
        }
    }
}
