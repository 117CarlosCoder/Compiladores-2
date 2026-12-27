package com.compiladores.cuartetas;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.expresiones.*;
import com.compiladores.ast.instrucciones.LlamadaSuper;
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
                    : Operando.subrutina(null, id.getNombre());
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
            Operando sub = (elegido != null)
                    ? consulta.subrutinaDeSimbolo(elegido)
                    : Operando.subrutina(null, acc.getAtributo());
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
        }
        return destino;
    }

    public Operando generarNuevoArreglo(NuevoArreglo nuevo) {
        List<Operando> dims = evaluarArgumentos(nuevo.getDimensiones());
        Operando tamanio = exprGen.reducirDimensionesATamano(dims);
        Tipo tipoArr = Tipo.desdeTexto(nuevo.getTipoBase(), nuevo.getDimensiones().size());
        Operando temp = ctx.nuevoTemporal(tipoArr);
        ctx.emitir(OpCuarteta.ARR_NEW, Operando.referencia(nuevo.getTipoBase(), Tipo.desdeTexto(nuevo.getTipoBase())), tamanio, temp);
        return temp;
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
