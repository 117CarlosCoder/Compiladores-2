package com.compiladores.semantico.analizador;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.NodoAST;
import com.compiladores.ast.expresiones.ExpresionLectura;
import com.compiladores.ast.expresiones.ListaValores;
import com.compiladores.ast.expresiones.Literal;
import com.compiladores.ast.expresiones.NuevoObjeto;
import com.compiladores.ast.expresiones.OperacionBinaria;
import com.compiladores.ast.expresiones.OperacionUnaria;
import com.compiladores.ast.instrucciones.Asignacion;
import com.compiladores.ast.instrucciones.DeclaracionArreglo;
import com.compiladores.ast.instrucciones.DeclaracionEstructura;
import com.compiladores.ast.instrucciones.DeclaracionVariable;
import com.compiladores.ast.instrucciones.IncrementoDecremento;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

import java.util.ArrayList;
import java.util.List;

import static com.compiladores.semantico.analizador.VerificadorTipos.*;

public final class ValidadorDeclaraciones {

    private ValidadorDeclaraciones() {
    }

    public static boolean validarTipoDeclarado(Tipo tipo, NodoAST nodo, ContextoSemantico ctx) {
        if (tipo != null && (tipo.getBase() == TipoBase.CLASE || tipo.getBase() == TipoBase.ESTRUCTURA) && ctx.getJerarquia().obtenerAmbito(tipo.getNombreTipo()) == null) {
            ctx.error(nodo, "Tipo no declarado: '" + tipo.getNombreTipo() + "'");
            return false;
        }
        return true;
    }

    public static void validarEstructura(DeclaracionEstructura de, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        ctx.enAmbito(de, () -> {
            for (Instruccion campo : de.getCampos()) {
                if (campo instanceof DeclaracionVariable dv) {
                    validarTipoDeclarado(Tipo.desdeTexto(dv.getTipo()), dv, ctx);
                } else if (campo instanceof DeclaracionArreglo da) {
                    validarTipoDeclarado(Tipo.desdeTexto(da.getTipo(), da.getDimensiones().size()), da, ctx);
                    for (Expresion dim : da.getDimensiones()) {
                        Integer valorConst = evaluarConstanteEntera(dim);
                        if (valorConst == null || valorConst <= 0) {
                            ctx.error(dim, "La dimensión del arreglo '" + da.getNombre()
                                    + "' dentro de la estructura '" + de.getNombre()
                                    + "' debe ser una constante entera positiva");
                        }
                    }
                }
            }
        });
    }

    public static void validarVariable(DeclaracionVariable dv, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        Tipo tipoDeclarado = Tipo.desdeTexto(dv.getTipo());
        boolean mismoNuevoObjeto = dv.getValorInicial() instanceof NuevoObjeto nuevo && tipoDeclarado != null && nuevo.getNombreClase().equals(tipoDeclarado.getNombreTipo());
        if (!mismoNuevoObjeto && !validarTipoDeclarado(tipoDeclarado, dv, ctx)) {
            if (dv.getValorInicial() != null) eval.evaluar(dv.getValorInicial());
            return;
        }
        if (dv.getValorInicial() == null) return;

        if (dv.getValorInicial() instanceof ExpresionLectura) {
            if (tipoDeclarado != null && !esTipoLegible(tipoDeclarado)) {
                ctx.error(dv, "No se puede leer un valor de consola en una variable de tipo " + tipoDeclarado);
            }
            return;
        }

        if (dv.getValorInicial() instanceof ListaValores lista && esCompuesto(tipoDeclarado)) {
            validarInicializacionEstructura(dv, tipoDeclarado.getNombreTipo(), lista, eval, ctx);
            return;
        }

        Tipo tipoValor = eval.evaluar(dv.getValorInicial());
        if (tipoDeclarado != null && tipoValor != null && !sonAsignables(tipoDeclarado, tipoValor, ctx.getJerarquia())) {
            ctx.error(dv, "Tipo incompatible en declaración de '" + dv.getNombre() + "': se esperaba " + tipoDeclarado + " y se obtuvo " + tipoValor);
        }
    }

    public static void validarArreglo(DeclaracionArreglo da, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        Tipo tipoDeclarado = Tipo.desdeTexto(da.getTipo(), da.getDimensiones().size());
        boolean tipoValido = validarTipoDeclarado(tipoDeclarado, da, ctx);

        for (Expresion dim : da.getDimensiones()) {
            Tipo tipoDim = eval.evaluar(dim);
            if (tipoDim != null && !esEntero(tipoDim)) {
                ctx.error(dim, "La dimensión del arreglo '" + da.getNombre() + "' debe ser ENTERO, se obtuvo " + tipoDim);
            }
        }
        if (da.getValorInicial() == null) return;

        Tipo tipoValor = eval.evaluar(da.getValorInicial());
        if (tipoValido && tipoDeclarado != null && tipoValor != null && !sonAsignables(tipoDeclarado, tipoValor, ctx.getJerarquia())) {
            ctx.error(da, "Inicialización incompatible para arreglo '" + da.getNombre() + "': se esperaba " + tipoDeclarado + " y se obtuvo " + tipoValor);
        }
    }

    public static void validarAsignacion(Asignacion asig, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        Tipo tipoDestino = eval.evaluar(asig.getDestino());
        String op = asig.getOperador();

        if ("=".equals(op) && asig.getValor() instanceof ListaValores lista && esCompuesto(tipoDestino)) {
            validarInicializacionEstructura(asig, tipoDestino.getNombreTipo(), lista, eval, ctx);
            return;
        }

        if ("=".equals(op) && asig.getValor() instanceof ExpresionLectura) {
            if (tipoDestino != null && !esTipoLegible(tipoDestino)) {
                ctx.error(asig, "No se puede leer un valor de consola en un destino de tipo " + tipoDestino);
            }
            return;
        }

        Tipo tipoValor = eval.evaluar(asig.getValor());
        if (tipoDestino == null || tipoValor == null) return;

        if ("=".equals(op)) {
            if (!sonAsignables(tipoDestino, tipoValor, ctx.getJerarquia())) {
                ctx.error(asig, "Asignación incompatible: no se puede asignar " + tipoValor + " a " + tipoDestino);
            }
            return;
        }

        // Operadores compuestos: +=, -=, *=, /=, %=
        String opBase = op.substring(0, op.length() - 1);
        Tipo resultado = ReglasOperadores.tipoOperacionBinaria(opBase, tipoDestino, tipoValor, ctx.getJerarquia());
        if (resultado == null || !sonAsignables(tipoDestino, resultado, ctx.getJerarquia())) {
            ctx.error(asig, "Asignación compuesta '" + op + "' inválida entre " + tipoDestino + " y " + tipoValor);
        }
    }

    public static void validarIncremento(IncrementoDecremento inc, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        Tipo tipo = eval.evaluar(inc.getDestino());
        if (tipo != null && !esNumerico(tipo)) {
            ctx.error(inc, "El operador '" + inc.getOperador() + "' requiere un tipo numérico, se obtuvo " + tipo);
        }
    }

    private static void validarInicializacionEstructura(NodoAST nodoOrigen, String nombreStruct, ListaValores lista, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        Ambito ambStruct = ctx.getJerarquia().obtenerAmbito(nombreStruct);
        if (ambStruct == null) {
            ctx.error(nodoOrigen, "Estructura no declarada: '" + nombreStruct + "'");
            return;
        }
        List<Simbolo> campos = new ArrayList<>(ambStruct.getSimbolos().values());
        List<Expresion> valores = lista.getElementos();
        if (valores.size() != campos.size()) {
            ctx.error(nodoOrigen, "La estructura '" + nombreStruct + "' espera " + campos.size() + " campo(s) y se recibieron " + valores.size());
            return;
        }
        for (int i = 0; i < campos.size(); i++) {
            Expresion valExpr = valores.get(i);
            Tipo tipoCampo = campos.get(i).getTipo();
            if (valExpr instanceof ListaValores subLista && esCompuesto(tipoCampo)) {
                validarInicializacionEstructura(valExpr, tipoCampo.getNombreTipo(), subLista, eval, ctx);
                continue;
            }
            Tipo tipoVal = eval.evaluar(valExpr);
            if (tipoVal != null && tipoCampo != null && !sonAsignables(tipoCampo, tipoVal, ctx.getJerarquia())) {
                ctx.error(valExpr, "Campo '" + campos.get(i).getNombre() + "' de '" + nombreStruct + "' esperaba " + tipoCampo + " y se obtuvo " + tipoVal);
            }
        }
    }

    private static boolean esTipoLegible(Tipo tipo) {
        return esEntero(tipo) || esDecimal(tipo) || esCaracter(tipo) || esCadena(tipo) || esBooleano(tipo);
    }

    public static Integer evaluarConstanteEntera(Expresion expr) {
        if (expr instanceof Literal lit && lit.getValor() instanceof Integer n) {
            return n;
        }
        if (expr instanceof OperacionUnaria un) {
            Integer sub = evaluarConstanteEntera(un.getOperando());
            if (sub == null) return null;
            return switch (un.getOperador()) {
                case "+" -> sub;
                case "-" -> -sub;
                default -> null;
            };
        }
        if (expr instanceof OperacionBinaria bin) {
            Integer izq = evaluarConstanteEntera(bin.getIzquierda());
            Integer der = evaluarConstanteEntera(bin.getDerecha());
            if (izq == null || der == null) return null;
            return switch (bin.getOperador()) {
                case "+" -> izq + der;
                case "-" -> izq - der;
                case "*" -> izq * der;
                case "/" -> der != 0 ? izq / der : null;
                case "%" -> der != 0 ? izq % der : null;
                default -> null;
            };
        }
        return null;
    }
}
