package com.compiladores.semantico.analizador;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.NodoAST;
import com.compiladores.ast.expresiones.*;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.Tipo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.compiladores.semantico.analizador.VerificadorTipos.*;

public class ResolvedorLlamadas {

    private final EvaluadorExpresiones evaluador;
    private final ContextoSemantico ctx;

    public ResolvedorLlamadas(EvaluadorExpresiones evaluador, ContextoSemantico ctx) {
        this.evaluador = evaluador;
        this.ctx = ctx;
    }

    public Tipo evaluarAccesoAtributo(AccesoAtributo acc) {
        Tipo tipoObj = evaluador.evaluar(acc.getObjeto());
        if (tipoObj == null) return null;

        if (esArreglo(tipoObj) && ("length".equals(acc.getAtributo()) || "longitud".equals(acc.getAtributo()))) {
            return ENTERO;
        }
        if (!esCompuesto(tipoObj)) {
            ctx.error(acc, "No se puede acceder al atributo '" + acc.getAtributo() + "' sobre tipo " + tipoObj);
            return null;
        }

        Simbolo atributo = ctx.getJerarquia().buscarAtributo(tipoObj.getNombreTipo(), acc.getAtributo());
        if (atributo == null) {
            ctx.error(acc, "El atributo '" + acc.getAtributo() + "' no existe en '" + tipoObj.getNombreTipo() + "'");
            return null;
        }
        ValidadorPOO.validarVisibilidad(atributo, acc, ctx);
        return atributo.getTipo();
    }

    public Tipo evaluarLlamada(Llamada llamada) {
        List<Tipo> tiposArgs = evaluarArgumentos(llamada.getArgumentos());
        Expresion funcion = llamada.getFuncion();

        if (funcion instanceof Identificador id) {
            return resolverLlamadaDirecta(id, tiposArgs, llamada);
        }
        if (funcion instanceof AccesoAtributo acc) {
            return resolverLlamadaMetodo(acc, tiposArgs, llamada);
        }

        ctx.error(llamada, "Expresión no invocable como función o método");
        return null;
    }

    public Tipo evaluarNuevoObjeto(NuevoObjeto nuevo) {
        List<Tipo> tiposArgs = evaluarArgumentos(nuevo.getArgumentos());
        String clase = nuevo.getNombreClase();
        Ambito ambTipo = ctx.getJerarquia().obtenerAmbito(clase);

        if (ambTipo == null) {
            ctx.error(nuevo, "Clase o estructura no declarada: '" + clase + "'");
            return null;
        }

        List<Simbolo> constructores = ambTipo.buscarPorNombreEnActual(clase).stream()
                .filter(s -> s.getCategoria() == CategoriaSimbolo.CONSTRUCTOR)
                .toList();

        if (constructores.isEmpty()) {
            if (!tiposArgs.isEmpty()) {
                ctx.error(nuevo, "La clase '" + clase + "' no tiene constructor con " + tiposArgs.size() + " argumento(s)");
            }
            return Tipo.clase(clase);
        }

        if (contieneNull(tiposArgs)) return Tipo.clase(clase);

        List<Simbolo> coincidencias = buscarCoincidencias(constructores, tiposArgs);
        if (coincidencias.isEmpty()) {
            ctx.error(nuevo, "Ningún constructor de '" + clase + "' coincide con los argumentos " + tiposArgs);
        } else if (coincidencias.size() > 1) {
            ctx.error(nuevo, "Llamada ambigua al constructor '" + clase + "' con argumentos " + tiposArgs
                    + ": coincide con " + formatearSobrecargas(coincidencias));
        } else {
            Simbolo elegido = coincidencias.getFirst();
            ValidadorPOO.validarVisibilidad(elegido, nuevo, ctx);
            ctx.getTabla().asociarSimbolo(nuevo, elegido);
        }
        return Tipo.clase(clase);
    }

    public Tipo evaluarNuevoArreglo(NuevoArreglo nuevo) {
        for (Expresion dim : nuevo.getDimensiones()) {
            Tipo tipoDim = evaluador.evaluar(dim);
            if (tipoDim != null && !esEntero(tipoDim)) {
                ctx.error(dim, "La dimensión del arreglo debe ser ENTERO, se obtuvo " + tipoDim);
            }
        }
        Tipo resultado = Tipo.desdeTexto(nuevo.getTipoBase(), nuevo.getDimensiones().size());
        return ValidadorDeclaraciones.validarTipoDeclarado(resultado, nuevo, ctx) ? resultado : null;
    }

    private Tipo resolverLlamadaDirecta(Identificador id, List<Tipo> tiposArgs, Llamada llamada) {
        List<Simbolo> candidatos = new ArrayList<>();
        if (ctx.getClaseActual() != null) {
            candidatos.addAll(ctx.getJerarquia().buscarMetodos(ctx.getClaseActual(), id.getNombre()));
        }
        Ambito ambito = ctx.getAmbitoActual();
        if (ambito != null) {
            ambito.buscarPorNombre(id.getNombre()).stream()
                    .filter(s -> s.getCategoria() == CategoriaSimbolo.FUNCION || s.getCategoria() == CategoriaSimbolo.METODO)
                    .forEach(s -> { if (!candidatos.contains(s)) candidatos.add(s); });
        }

        if (candidatos.isEmpty()) {
            ctx.error(llamada, "Función o método no declarado: '" + id.getNombre() + "'");
            return null;
        }
        return seleccionarSobrecarga(id.getNombre(), candidatos, tiposArgs, llamada);
    }

    private Tipo resolverLlamadaMetodo(AccesoAtributo acc, List<Tipo> tiposArgs, Llamada llamada) {
        Tipo tipoObj = evaluador.evaluar(acc.getObjeto());
        if (tipoObj == null) return null;

        if (!esCompuesto(tipoObj)) {
            ctx.error(llamada, "No se puede invocar el método '" + acc.getAtributo() + "' sobre tipo " + tipoObj);
            return null;
        }

        List<Simbolo> candidatos = ctx.getJerarquia().buscarMetodos(tipoObj.getNombreTipo(), acc.getAtributo());

        if (candidatos.isEmpty()) {
            ctx.error(llamada, "El método '" + acc.getAtributo() + "' no existe en '" + tipoObj.getNombreTipo() + "'");
            return null;
        }
        return seleccionarSobrecarga(tipoObj.getNombreTipo() + "." + acc.getAtributo(), candidatos, tiposArgs, llamada);
    }

    private Tipo seleccionarSobrecarga(String nombre, List<Simbolo> candidatos, List<Tipo> tiposArgs, NodoAST nodo) {
        if (contieneNull(tiposArgs)) return candidatos.getFirst().getTipo();

        List<Simbolo> coincidencias = buscarCoincidencias(candidatos, tiposArgs);
        if (coincidencias.isEmpty()) {
            ctx.error(nodo, "Argumentos inválidos al invocar '" + nombre + "': se recibieron " + tiposArgs);
            return null;
        }
        if (coincidencias.size() > 1) {
            ctx.error(nodo, "Llamada ambigua a '" + nombre + "' con argumentos " + tiposArgs
                    + ": coincide con " + formatearSobrecargas(coincidencias));
            return null;
        }
        Simbolo elegido = coincidencias.getFirst();
        if (elegido.getCategoria() == CategoriaSimbolo.METODO) {
            ValidadorPOO.validarVisibilidad(elegido, nodo, ctx);
        }
        ctx.getTabla().asociarSimbolo(nodo, elegido);
        return elegido.getTipo();
    }

    private List<Simbolo> buscarCoincidencias(List<Simbolo> candidatos, List<Tipo> tiposArgs) {
        // 1. Coincidencia exacta
        for (Simbolo cand : candidatos) {
            if (cand.getTiposParametros().equals(tiposArgs)) {
                return List.of(cand);
            }
        }
        // 2. Coincidencia compatible
        List<Simbolo> compatibles = new ArrayList<>();
        Set<String> sobrecargasAgregadas = new HashSet<>();
        for (Simbolo cand : candidatos) {
            if (!esCompatible(cand.getTiposParametros(), tiposArgs)) continue;
            if (sobrecargasAgregadas.add(cand.getIdentificador())) {
                compatibles.add(cand);
            }
        }
        return compatibles;
    }

    private boolean esCompatible(List<Tipo> params, List<Tipo> tiposArgs) {
        if (params.size() != tiposArgs.size()) return false;
        for (int i = 0; i < params.size(); i++) {
            if (!sonAsignables(params.get(i), tiposArgs.get(i), ctx.getJerarquia())) {
                return false;
            }
        }
        return true;
    }

    private String formatearSobrecargas(List<Simbolo> coincidencias) {
        return coincidencias.stream().map(Simbolo::getIdentificador).toList().toString();
    }

    private List<Tipo> evaluarArgumentos(List<Expresion> argumentos) {
        List<Tipo> tipos = new ArrayList<>();
        if (argumentos == null) return tipos;
        for (Expresion arg : argumentos) {
            tipos.add(evaluador.evaluar(arg));
        }
        return tipos;
    }

    private boolean contieneNull(List<Tipo> tipos) {
        for (Tipo t : tipos) {
            if (t == null) return true;
        }
        return false;
    }
}
