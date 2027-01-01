package com.compiladores.cuartetas.generadores;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.expresiones.AccesoAtributo;
import com.compiladores.ast.expresiones.AccesoIndice;
import com.compiladores.ast.expresiones.Identificador;
import com.compiladores.ast.expresiones.ListaValores;
import com.compiladores.ast.expresiones.NuevoObjeto;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.cuartetas.base.ConsultaSimbolosCuartetas;
import com.compiladores.cuartetas.base.ContextoCuartetas;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.analizador.ReglasOperadores;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

import java.util.ArrayList;
import java.util.List;

public class GeneradorDeclaraciones {

    private final ContextoCuartetas ctx;
    private final GeneradorExpresiones exprGen;
    private final ConsultaSimbolosCuartetas consulta;

    public GeneradorDeclaraciones(ContextoCuartetas ctx, GeneradorExpresiones exprGen, ConsultaSimbolosCuartetas consulta) {
        this.ctx = ctx;
        this.exprGen = exprGen;
        this.consulta = consulta;
    }

    public void generarVariable(DeclaracionVariable dv) {
        Operando dest = consulta.operandoVariable(dv.getNombre());

        if (dv.getValorInicial() == null) {
            Ambito ambStruct = ctx.getJerarquia().obtenerAmbito(dv.getTipo());
            if (ambStruct != null && ambStruct.getNombre().startsWith("struct:")) {
                inicializarEstructuraPorDefecto(dest, dv.getTipo(), ambStruct);
            } else if (esTipoReferenciaNoEstructura(dest.getTipo())) {
                ctx.emitir(OpCuarteta.ASIG, Operando.nulo(), null, dest);
            }
            return;
        }

        if (dv.getValorInicial() instanceof NuevoObjeto nuevo) {
            exprGen.getLlamadasGen().generarNuevoObjetoEnDestino(nuevo, dest);
            return;
        }

        if (dv.getValorInicial() instanceof ListaValores lista) {
            Ambito ambStruct = ctx.getJerarquia().obtenerAmbito(dv.getTipo());
            if (ambStruct != null) {
                generarInicializacionEstructura(dest, dv.getTipo(), ambStruct, lista);
                return;
            }
        }
        if (dv.getValorInicial() instanceof com.compiladores.ast.expresiones.ExpresionLectura) {
            ctx.emitir(OpCuarteta.READ, null, null, dest);
            return;
        }
        Operando valor = exprGen.generar(dv.getValorInicial());
        ctx.emitir(OpCuarteta.ASIG, valor, null, dest);
    }

    public void generarArreglo(DeclaracionArreglo da) {
        String tipoBaseTexto = da.getTipo().replace("[]", "").trim();
        Tipo tipoElem = Tipo.desdeTexto(tipoBaseTexto);
        Operando refTipoBase = Operando.referencia(tipoBaseTexto, tipoElem);
        Operando destArreglo = consulta.operandoVariable(da.getNombre());

        if (!da.getDimensiones().isEmpty()) {
            List<Operando> dims = new ArrayList<>();
            for (Expresion dim : da.getDimensiones()) {
                dims.add(exprGen.generar(dim));
            }
            if (da.getValorInicial() instanceof ListaValores) {
                // Con lista inicializadora, poblarArregloConLista creará los subarreglos internos
                ctx.emitir(OpCuarteta.ARR_NEW, refTipoBase, dims.getFirst(), destArreglo);
            } else {
                exprGen.getLlamadasGen().asignarArregloMultidimensional(refTipoBase, dims, 0, destArreglo);
            }
        }

        if (da.getValorInicial() == null) {
            if (da.getDimensiones().isEmpty()) {
                ctx.emitir(OpCuarteta.ASIG, Operando.nulo(), null, destArreglo);
            }
            return;
        }

        if (da.getValorInicial() instanceof ListaValores lista) {
            if (da.getDimensiones().isEmpty()) {
                ctx.emitir(OpCuarteta.ARR_NEW, refTipoBase, Operando.entero(lista.getElementos().size()), destArreglo);
            }
            poblarArregloConLista(destArreglo, refTipoBase, lista);
        } else {
            Operando valor = exprGen.generar(da.getValorInicial());
            ctx.emitir(OpCuarteta.ASIG, valor, null, destArreglo);
        }
    }

    public void generarAsignacion(Asignacion asig) {
        String op = asig.getOperador();
        if ("=".equals(op)) {
            if (asig.getDestino() instanceof Identificador id
                    && !consulta.esAtributoImplicito(id.getNombre())
                    && asig.getValor() instanceof NuevoObjeto nuevo) {
                exprGen.getLlamadasGen().generarNuevoObjetoEnDestino(nuevo, consulta.operandoVariable(id.getNombre()));
                return;
            }
            if (asig.getValor() instanceof ListaValores lista) {
                Operando dest = exprGen.generar(asig.getDestino());
                if (dest != null && dest.getTipo() != null && dest.getTipo().getDimensiones() == 0 && dest.getTipo().getNombreTipo() != null) {
                    Ambito ambStruct = ctx.getJerarquia().obtenerAmbito(dest.getTipo().getNombreTipo());
                    if (ambStruct != null && ambStruct.getNombre().startsWith("struct:")) {
                        Operando tempStruct = generarEstructuraTemporal(dest.getTipo().getNombreTipo(), ambStruct, lista);
                        escribirEnDestino(asig.getDestino(), tempStruct);
                        return;
                    }
                }
            }
            if (asig.getValor() instanceof com.compiladores.ast.expresiones.ExpresionLectura) {
                if (asig.getDestino() instanceof Identificador id && !consulta.esAtributoImplicito(id.getNombre())) {
                    ctx.emitir(OpCuarteta.READ, null, null, consulta.operandoVariable(id.getNombre()));
                    return;
                }
                Operando destPrev = exprGen.generar(asig.getDestino());
                Operando tempRead = ctx.nuevoTemporal(destPrev != null ? destPrev.getTipo() : null);
                ctx.emitir(OpCuarteta.READ, null, null, tempRead);
                escribirEnDestino(asig.getDestino(), tempRead);
                return;
            }
            Operando valor = exprGen.generar(asig.getValor());
            escribirEnDestino(asig.getDestino(), valor);
            return;
        }

        // Asignación compuesta: +=, -=, *=, /=, %=
        OpCuarteta opBase = OpCuarteta.desdeAritmetico(op.substring(0, op.length() - 1));
        Operando der = exprGen.generar(asig.getValor());
        aplicarOperacionEnDestino(asig.getDestino(), opBase, der);
    }

    public void generarIncremento(IncrementoDecremento inc) {
        OpCuarteta op = "++".equals(inc.getOperador()) ? OpCuarteta.SUMA : OpCuarteta.RESTA;
        aplicarOperacionEnDestino(inc.getDestino(), op, Operando.entero(1));
    }

    public void inicializarAtributosClase(DeclaracionClase dc) {
        Operando opThis = consulta.operandoThis();
        for (Instruccion attr : dc.getAtributos()) {
            if (attr instanceof DeclaracionVariable dv && dv.getValorInicial() != null) {
                Operando val = exprGen.generar(dv.getValorInicial());
                ctx.emitir(OpCuarteta.SET_FIELD, consulta.operandoAtributoClaseActual(dv.getNombre()), val, opThis);
            } else if (attr instanceof DeclaracionArreglo da && da.getValorInicial() != null) {
                Operando val = exprGen.generar(da.getValorInicial());
                ctx.emitir(OpCuarteta.SET_FIELD, consulta.operandoAtributoClaseActual(da.getNombre()), val, opThis);
            }
        }
    }

    public void escribirEnDestino(Expresion destino, Operando valor) {
        switch (destino) {
            case Identificador id -> {
                if (consulta.esAtributoImplicito(id.getNombre())) {
                    ctx.emitir(OpCuarteta.SET_FIELD, consulta.operandoAtributoClaseActual(id.getNombre()), valor, consulta.operandoThis());
                } else {
                    ctx.emitir(OpCuarteta.ASIG, valor, null, consulta.operandoVariable(id.getNombre()));
                }
            }
            case AccesoAtributo acc -> {
                Operando obj = exprGen.generar(acc.getObjeto());
                Operando campo = consulta.operandoCampo(obj != null ? obj.getTipo() : null, acc.getAtributo());
                ctx.emitir(OpCuarteta.SET_FIELD, campo, valor, obj);
            }
            case AccesoIndice acc -> {
                Operando arr = exprGen.generar(acc.getArreglo());
                Operando idx = exprGen.generar(acc.getIndice());
                ctx.emitir(OpCuarteta.ARR_SET, valor, idx, arr);
            }
            default -> { }
        }
    }

    private static boolean esTipoReferenciaNoEstructura(Tipo tipo) {
        if (tipo == null) return false;
        return tipo.getDimensiones() > 0
                || tipo.getBase() == TipoBase.CLASE
                || tipo.getBase() == TipoBase.CADENA;
    }

    private void inicializarEstructuraPorDefecto(Operando destino, String nombreStruct, Ambito ambStruct) {
        Tipo tipoStruct = Tipo.estructura(nombreStruct);
        ctx.emitir(OpCuarteta.NEW, Operando.referencia(nombreStruct, tipoStruct), null, destino);

        for (Simbolo campo : ambStruct.getSimbolos().values()) {
            Tipo t = campo.getTipo();
            if (t == null) continue;
            if (t.getDimensiones() > 0) {
                var et = ctx.getTabla().getTablaTipos().buscarPorId(campo.getTipoId());
                int tam = (et != null && et.getTamanio() > 0) ? et.getTamanio() : 1;
                Tipo elem = new Tipo(t.getBase(), t.getNombreTipo(), 0);
                Operando tempArr = ctx.nuevoTemporal(t);
                ctx.emitir(OpCuarteta.ARR_NEW, Operando.referencia(elem.toString(), elem), Operando.entero(tam), tempArr);
                ctx.emitir(OpCuarteta.SET_FIELD, Operando.atributo(campo), tempArr, destino);
            } else if (t.getNombreTipo() != null) {
                Ambito subAmb = ctx.getJerarquia().obtenerAmbito(t.getNombreTipo());
                if (subAmb != null && subAmb.getNombre().startsWith("struct:")) {
                    Operando subTemp = ctx.nuevoTemporal(t);
                    inicializarEstructuraPorDefecto(subTemp, t.getNombreTipo(), subAmb);
                    ctx.emitir(OpCuarteta.SET_FIELD, Operando.atributo(campo), subTemp, destino);
                }
            }
        }
    }

    private void generarInicializacionEstructura(Operando destino, String nombreStruct, Ambito ambStruct, ListaValores lista) {
        Operando temp = generarEstructuraTemporal(nombreStruct, ambStruct, lista);
        ctx.emitir(OpCuarteta.ASIG, temp, null, destino);
    }

    private Operando generarEstructuraTemporal(String nombreStruct, Ambito ambStruct, ListaValores lista) {
        Tipo tipoStruct = Tipo.estructura(nombreStruct);
        Operando temp = ctx.nuevoTemporal(tipoStruct);
        ctx.emitir(OpCuarteta.NEW, Operando.referencia(nombreStruct, tipoStruct), null, temp);

        List<Simbolo> campos = new ArrayList<>(ambStruct.getSimbolos().values());
        List<Expresion> valores = lista.getElementos();
        int limite = Math.min(campos.size(), valores.size());
        for (int i = 0; i < limite; i++) {
            Simbolo campo = campos.get(i);
            Expresion valExpr = valores.get(i);
            Operando val = null;
            if (valExpr instanceof ListaValores subLista && campo.getTipo() != null
                    && campo.getTipo().getDimensiones() == 0 && campo.getTipo().getNombreTipo() != null) {
                Ambito subAmb = ctx.getJerarquia().obtenerAmbito(campo.getTipo().getNombreTipo());
                if (subAmb != null && subAmb.getNombre().startsWith("struct:")) {
                    val = generarEstructuraTemporal(campo.getTipo().getNombreTipo(), subAmb, subLista);
                }
            }
            if (val == null) {
                val = exprGen.generar(valExpr);
            }
            ctx.emitir(OpCuarteta.SET_FIELD, Operando.atributo(campo), val, temp);
        }
        return temp;
    }

    private void poblarArregloConLista(Operando arreglo, Operando refTipoBase, ListaValores lista) {
        List<Expresion> elementos = lista.getElementos();
        Tipo tipoSub = (refTipoBase.getTipo() != null)
                ? new Tipo(refTipoBase.getTipo().getBase(), refTipoBase.getTipo().getNombreTipo(), 1)
                : null;
        for (int i = 0; i < elementos.size(); i++) {
            Expresion el = elementos.get(i);
            Operando val;
            if (el instanceof ListaValores subLista) {
                Operando subArr = ctx.nuevoTemporal(tipoSub);
                ctx.emitir(OpCuarteta.ARR_NEW, refTipoBase, Operando.entero(subLista.getElementos().size()), subArr);
                poblarArregloConLista(subArr, refTipoBase, subLista);
                val = subArr;
            } else {
                val = exprGen.generar(el);
            }
            ctx.emitir(OpCuarteta.ARR_SET, val, Operando.entero(i), arreglo);
        }
    }

    private void aplicarOperacionEnDestino(Expresion destino, OpCuarteta op, Operando operandoDer) {
        switch (destino) {
            case Identificador id -> {
                if (consulta.esAtributoImplicito(id.getNombre())) {
                    Operando opThis = consulta.operandoThis();
                    Operando campo = consulta.operandoAtributoClaseActual(id.getNombre());
                    Operando actual = ctx.nuevoTemporal(campo.getTipo());
                    ctx.emitir(OpCuarteta.GET_FIELD, opThis, campo, actual);
                    Tipo tipoRes = ReglasOperadores.tipoOperacionBinaria(op.getSimbolo(), actual.getTipo(), operandoDer.getTipo(), ctx.getJerarquia());
                    Operando nuevo = ctx.nuevoTemporal(tipoRes != null ? tipoRes : actual.getTipo());
                    ctx.emitir(op, actual, operandoDer, nuevo);
                    ctx.emitir(OpCuarteta.SET_FIELD, campo, nuevo, opThis);
                } else {
                    Operando var = consulta.operandoVariable(id.getNombre());
                    Tipo tipoRes = ReglasOperadores.tipoOperacionBinaria(op.getSimbolo(), var.getTipo(), operandoDer.getTipo(), ctx.getJerarquia());
                    Operando temp = ctx.nuevoTemporal(tipoRes != null ? tipoRes : var.getTipo());
                    ctx.emitir(op, var, operandoDer, temp);
                    ctx.emitir(OpCuarteta.ASIG, temp, null, var);
                }
            }
            case AccesoAtributo acc -> {
                Operando obj = exprGen.generar(acc.getObjeto());
                Operando campo = consulta.operandoCampo(obj != null ? obj.getTipo() : null, acc.getAtributo());
                Operando actual = ctx.nuevoTemporal(campo.getTipo());
                ctx.emitir(OpCuarteta.GET_FIELD, obj, campo, actual);
                Tipo tipoRes = ReglasOperadores.tipoOperacionBinaria(op.getSimbolo(), actual.getTipo(), operandoDer.getTipo(), ctx.getJerarquia());
                Operando nuevo = ctx.nuevoTemporal(tipoRes != null ? tipoRes : actual.getTipo());
                ctx.emitir(op, actual, operandoDer, nuevo);
                ctx.emitir(OpCuarteta.SET_FIELD, campo, nuevo, obj);
            }
            case AccesoIndice acc -> {
                Operando arr = exprGen.generar(acc.getArreglo());
                Operando idx = exprGen.generar(acc.getIndice());
                Tipo tipoElem = (arr != null && arr.getTipo() != null && arr.getTipo().getDimensiones() > 0)
                        ? new Tipo(arr.getTipo().getBase(), arr.getTipo().getNombreTipo(), arr.getTipo().getDimensiones() - 1)
                        : null;
                Operando actual = ctx.nuevoTemporal(tipoElem);
                ctx.emitir(OpCuarteta.ARR_GET, arr, idx, actual);
                Tipo tipoRes = ReglasOperadores.tipoOperacionBinaria(op.getSimbolo(), actual.getTipo(), operandoDer.getTipo(), ctx.getJerarquia());
                Operando nuevo = ctx.nuevoTemporal(tipoRes != null ? tipoRes : tipoElem);
                ctx.emitir(op, actual, operandoDer, nuevo);
                ctx.emitir(OpCuarteta.ARR_SET, nuevo, idx, arr);
            }
            default -> { }
        }
    }
}
