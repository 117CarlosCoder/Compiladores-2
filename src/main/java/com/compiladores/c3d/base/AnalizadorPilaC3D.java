package com.compiladores.c3d.base;

import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AnalizadorPilaC3D {

    public record BloqueFuncion(String nombre, Simbolo simbolo, List<Cuarteta> cuartetas) {
    }

    public record AnalisisPrograma(
            List<BloqueFuncion> bloques,
            Map<String, PilaFuncion> pilas,
            List<String> clasesConHerencia,
            Map<String, Map<Integer, String>> overridesPorMetodo,
            int maxEtiquetaExistente
    ) {
    }

    private AnalizadorPilaC3D() {
    }

    public static AnalisisPrograma analizar(List<Cuarteta> cuartetas, TablaSimbolos tabla) {
        List<BloqueFuncion> bloques = dividirEnFunciones(cuartetas);
        Map<String, PilaFuncion> pilas = new LinkedHashMap<>();

        for (BloqueFuncion bloque : bloques) {
            pilas.put(bloque.nombre(), construirPila(bloque, tabla));
        }

        List<String> clasesConHerencia = AnalizadorPolimorfismoC3D.detectarClasesConHerencia(tabla);
        Map<String, Map<Integer, String>> overridesPorMetodo =
                AnalizadorPolimorfismoC3D.construirOverridesPorMetodo(bloques, clasesConHerencia, tabla);

        return new AnalisisPrograma(bloques, pilas, clasesConHerencia, overridesPorMetodo, calcularMaxEtiqueta(cuartetas));
    }

    private static List<BloqueFuncion> dividirEnFunciones(List<Cuarteta> cuartetas) {
        List<BloqueFuncion> resultado = new ArrayList<>();
        String funcionActual = null;
        Simbolo simboloActual = null;
        List<Cuarteta> instrucciones = null;

        for (Cuarteta c : cuartetas) {
            if (c.op() == OpCuarteta.PROC) {
                funcionActual = c.arg1Texto();
                simboloActual = (c.arg1() != null) ? c.arg1().getSimbolo() : null;
                instrucciones = new ArrayList<>();
            } else if (c.op() == OpCuarteta.ENDPROC) {
                if (funcionActual != null && instrucciones != null) {
                    resultado.add(new BloqueFuncion(funcionActual, simboloActual, instrucciones));
                }
                funcionActual = null;
                simboloActual = null;
                instrucciones = null;
            } else if (instrucciones != null) {
                instrucciones.add(c);
            }
        }
        return resultado;
    }

    private static PilaFuncion construirPila(BloqueFuncion bloque, TablaSimbolos tabla) {
        boolean esMain = "main".equals(bloque.nombre());
        Simbolo symFunc = bloque.simbolo();
        boolean esMetodoOCons = !esMain && (
                (symFunc != null && (symFunc.getCategoria() == CategoriaSimbolo.METODO
                        || symFunc.getCategoria() == CategoriaSimbolo.CONSTRUCTOR))
                || usaThis(bloque.cuartetas()));

        PilaFuncion pila = new PilaFuncion(bloque.nombre(), esMain, esMetodoOCons);

        // 1. Parámetros
        if (!esMain && symFunc != null && tabla != null) {
            Ambito ambFunc = buscarAmbitoFuncion(symFunc, tabla);
            if (ambFunc != null) {
                for (Simbolo s : ambFunc.getSimbolos().values()) {
                    if (s.getCategoria() == CategoriaSimbolo.PARAMETRO) {
                        pila.asignarVariable(s);
                    }
                }
            }
        }

        // 2. Variables locales/globales
        for (Cuarteta c : bloque.cuartetas()) {
            registrarSiVariable(c.arg1(), pila);
            registrarSiVariable(c.arg2(), pila);
            registrarSiVariable(c.resultado(), pila);
        }

        // 3. Respaldo en stack para temporales
        detectarTemporalesVivos(bloque.cuartetas(), pila);
        return pila;
    }

    private static boolean usaThis(List<Cuarteta> cuartetas) {
        for (Cuarteta c : cuartetas) {
            if (esOpThis(c.arg1()) || esOpThis(c.arg2()) || esOpThis(c.resultado())) return true;
        }
        return false;
    }

    private static boolean esOpThis(Operando op) {
        return op != null && op.getCategoria() == Operando.Categoria.REFERENCIA && "this".equals(op.getTexto());
    }

    private static void registrarSiVariable(Operando op, PilaFuncion pila) {
        if (op != null && op.getCategoria() == Operando.Categoria.VARIABLE) {
            pila.asignarVariable(op.getSimbolo());
        }
    }

    private static void detectarTemporalesVivos(List<Cuarteta> cuartetas, PilaFuncion pila) {
        List<Integer> indicesLlamadas = new ArrayList<>();
        for (int i = 0; i < cuartetas.size(); i++) {
            if (puedeInvocarFuncion(cuartetas.get(i))) {
                indicesLlamadas.add(i);
            }
        }
        if (indicesLlamadas.isEmpty()) return;

        Map<Integer, Integer> primeraDef = new HashMap<>();
        Map<Integer, Integer> ultimoUso = new HashMap<>();
        Map<Integer, Integer> conteoDef = new HashMap<>();

        for (int i = 0; i < cuartetas.size(); i++) {
            Cuarteta c = cuartetas.get(i);
            registrarUsoTemp(c.arg1(), i, ultimoUso);
            registrarUsoTemp(c.arg2(), i, ultimoUso);
            if (c.op() == OpCuarteta.ARR_SET || c.op() == OpCuarteta.SET_FIELD) {
                registrarUsoTemp(c.resultado(), i, ultimoUso);
            } else {
                registrarDefTemp(c.resultado(), i, primeraDef, conteoDef);
            }
        }

        for (Map.Entry<Integer, Integer> entry : primeraDef.entrySet()) {
            int numT = entry.getKey();
            int def = entry.getValue();
            int uso = ultimoUso.getOrDefault(numT, -1);
            boolean multidef = conteoDef.getOrDefault(numT, 0) > 1;
            for (int idxCall : indicesLlamadas) {
                if ((def < idxCall && uso > idxCall) || (multidef && idxCall >= def && idxCall <= uso)) {
                    pila.asignarTemporalVivo(numT);
                    break;
                }
            }
        }
    }

    private static boolean puedeInvocarFuncion(Cuarteta c) {
        return switch (c.op()) {
            case CALL, PRINT, PRINTLN, READ -> true;
            case SUMA -> ContextoC3D.esTipoCadena(c.arg1()) || ContextoC3D.esTipoCadena(c.arg2()) || ContextoC3D.esTipoCadena(c.resultado());
            case IF_IGUAL, IF_DIFERENTE -> ContextoC3D.esTipoCadena(c.arg1()) || ContextoC3D.esTipoCadena(c.arg2());
            default -> false;
        };
    }

    private static void registrarDefTemp(Operando op, int idx, Map<Integer, Integer> primeraDef, Map<Integer, Integer> conteoDef) {
        if (op != null && op.getCategoria() == Operando.Categoria.TEMPORAL) {
            int n = op.getNumeroTemporal();
            primeraDef.putIfAbsent(n, idx);
            conteoDef.merge(n, 1, Integer::sum);
        }
    }

    private static void registrarUsoTemp(Operando op, int idx, Map<Integer, Integer> ultimoUso) {
        if (op != null && op.getCategoria() == Operando.Categoria.TEMPORAL) {
            ultimoUso.merge(op.getNumeroTemporal(), idx, Math::max);
        }
    }

    public static Ambito buscarAmbitoFuncion(Simbolo symFunc, TablaSimbolos tabla) {
        String prefijo = switch (symFunc.getCategoria()) {
            case CONSTRUCTOR -> "constructor:";
            case METODO -> "method:";
            default -> "function:";
        };
        String clave = prefijo + symFunc.getIdentificador();
        Ambito raiz = tabla.getAmbitoGlobal();
        if (symFunc.getAmbito() != null && symFunc.getAmbito().startsWith("class:")) {
            String clase = symFunc.getAmbito().substring("class:".length());
            Ambito ambClase = tabla.getJerarquiaTipos().obtenerAmbito(clase);
            if (ambClase != null) raiz = ambClase;
        }
        for (Ambito hijo : raiz.getHijos()) {
            if (clave.equals(hijo.getNombre())) return hijo;
        }
        return null;
    }

    private static int calcularMaxEtiqueta(List<Cuarteta> cuartetas) {
        int max = 0;
        for (Cuarteta c : cuartetas) {
            max = Math.max(max, numeroEtiqueta(c.arg1()));
            max = Math.max(max, numeroEtiqueta(c.arg2()));
            max = Math.max(max, numeroEtiqueta(c.resultado()));
        }
        return max;
    }

    private static int numeroEtiqueta(Operando op) {
        if (op == null || op.getCategoria() != Operando.Categoria.ETIQUETA) return 0;
        String txt = op.getTexto();
        if (txt != null && txt.startsWith("L")) {
            try {
                return Integer.parseInt(txt.substring(1));
            } catch (NumberFormatException ignored) {
            }
        }
        return 0;
    }
}
