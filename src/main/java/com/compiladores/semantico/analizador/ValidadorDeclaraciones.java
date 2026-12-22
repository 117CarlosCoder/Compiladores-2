package com.compiladores.semantico.analizador;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.NodoAST;
import com.compiladores.ast.expresiones.ListaValores;
import com.compiladores.ast.expresiones.NuevoObjeto;
import com.compiladores.ast.instrucciones.Asignacion;
import com.compiladores.ast.instrucciones.DeclaracionArreglo;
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

    public static void validarVariable(DeclaracionVariable dv, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        Tipo tipoDeclarado = Tipo.desdeTexto(dv.getTipo());
        boolean mismoNuevoObjeto = dv.getValorInicial() instanceof NuevoObjeto nuevo && tipoDeclarado != null && nuevo.getNombreClase().equals(tipoDeclarado.getNombreTipo());
        if (!mismoNuevoObjeto && !validarTipoDeclarado(tipoDeclarado, dv, ctx)) {
            if (dv.getValorInicial() != null) eval.evaluar(dv.getValorInicial());
            return;
        }
        if (dv.getValorInicial() == null) return;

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
        Tipo tipoValor = eval.evaluar(asig.getValor());
        if (tipoDestino == null || tipoValor == null) return;

        String op = asig.getOperador();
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

    private static void validarInicializacionEstructura(DeclaracionVariable dv, String nombreStruct, ListaValores lista, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        Ambito ambStruct = ctx.getJerarquia().obtenerAmbito(nombreStruct);
        if (ambStruct == null) {
            ctx.error(dv, "Estructura no declarada: '" + nombreStruct + "'");
            return;
        }
        List<Simbolo> campos = new ArrayList<>(ambStruct.getSimbolos().values());
        List<Expresion> valores = lista.getElementos();
        if (valores.size() != campos.size()) {
            ctx.error(dv, "La estructura '" + nombreStruct + "' espera " + campos.size() + " campo(s) y se recibieron " + valores.size());
            return;
        }
        for (int i = 0; i < campos.size(); i++) {
            Tipo tipoVal = eval.evaluar(valores.get(i));
            Tipo tipoCampo = campos.get(i).getTipo();
            if (tipoVal != null && tipoCampo != null && !sonAsignables(tipoCampo, tipoVal, ctx.getJerarquia())) {
                ctx.error(valores.get(i), "Campo '" + campos.get(i).getNombre() + "' de '" + nombreStruct + "' esperaba " + tipoCampo + " y se obtuvo " + tipoVal);
            }
        }
    }
}
