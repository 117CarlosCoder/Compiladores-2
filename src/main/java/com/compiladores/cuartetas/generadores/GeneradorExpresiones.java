package com.compiladores.cuartetas.generadores;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.expresiones.*;
import com.compiladores.cuartetas.base.ConsultaSimbolosCuartetas;
import com.compiladores.cuartetas.base.ContextoCuartetas;
import com.compiladores.cuartetas.modelo.OpCuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.analizador.ReglasOperadores;
import com.compiladores.semantico.analizador.VerificadorTipos;
import com.compiladores.semantico.tipos.Tipo;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

public class GeneradorExpresiones {

    private final ContextoCuartetas ctx;
    private final ConsultaSimbolosCuartetas consulta;

    @Getter
    private final GeneradorLlamadas llamadasGen;

    public GeneradorExpresiones(ContextoCuartetas ctx, ConsultaSimbolosCuartetas consulta) {
        this.ctx = ctx;
        this.consulta = consulta;
        this.llamadasGen = new GeneradorLlamadas(ctx, this, consulta);
    }

    public Operando generar(Expresion expr) {
        if (expr == null) return null;
        return switch (expr) {
            case Literal lit              -> crearLiteral(lit);
            case Identificador id         -> generarIdentificador(id);
            case OperacionBinaria bin     -> generarBinaria(bin);
            case OperacionUnaria un       -> generarUnaria(un);
            case ExpresionTernaria ter    -> generarTernaria(ter);
            case AccesoIndice acc         -> generarAccesoIndice(acc);
            case AccesoAtributo acc       -> generarAccesoAtributo(acc);
            case Llamada llamada          -> llamadasGen.generarLlamada(llamada);
            case NuevoObjeto nuevo        -> llamadasGen.generarNuevoObjeto(nuevo);
            case NuevoArreglo nuevo       -> llamadasGen.generarNuevoArreglo(nuevo);
            case ExpresionLectura ignored -> generarLectura();
            case ListaValores lista       -> generarListaComoArreglo(lista);
            default -> null;
        };
    }


    public void generarSalto(Expresion cond, Operando lVerdadero, Operando lFalso) {
        if (cond == null) {
            ctx.emitirSalto(lVerdadero);
            return;
        }

        if (cond instanceof OperacionUnaria un && "!".equals(un.getOperador())) {
            generarSalto(un.getOperando(), lFalso, lVerdadero);
            return;
        }

        if (cond instanceof OperacionBinaria bin) {
            String op = bin.getOperador();
            if ("&&".equals(op)) {
                Operando lDerecha = ctx.nuevaEtiqueta();
                generarSalto(bin.getIzquierda(), lDerecha, lFalso);
                ctx.emitirEtiqueta(lDerecha);
                generarSalto(bin.getDerecha(), lVerdadero, lFalso);
                return;
            }
            if ("||".equals(op)) {
                Operando lDerecha = ctx.nuevaEtiqueta();
                generarSalto(bin.getIzquierda(), lVerdadero, lDerecha);
                ctx.emitirEtiqueta(lDerecha);
                generarSalto(bin.getDerecha(), lVerdadero, lFalso);
                return;
            }
            if (OpCuarteta.esRelacional(op)) {
                Operando izq = generar(bin.getIzquierda());
                Operando der = generar(bin.getDerecha());
                ctx.emitir(OpCuarteta.desdeSaltoRelacional(op), izq, der, lVerdadero);
                ctx.emitirSalto(lFalso);
                return;
            }
        }

        if (cond instanceof Literal lit && lit.getValor() instanceof Boolean b) {
            ctx.emitirSalto(b ? lVerdadero : lFalso);
            return;
        }

        Operando val = generar(cond);
        ctx.emitir(OpCuarteta.IF_IGUAL, val, Operando.booleano(true), lVerdadero);
        ctx.emitirSalto(lFalso);
    }

    private Operando crearLiteral(Literal lit) {
        Tipo tipo = switch (lit.getTipoLiteral()) {
            case "ENTERO" -> VerificadorTipos.ENTERO;
            case "DECIMAL" -> VerificadorTipos.DECIMAL;
            case "CARACTER" -> VerificadorTipos.CARACTER;
            case "CADENA" -> VerificadorTipos.CADENA;
            case "BOOLEANO" -> VerificadorTipos.BOOLEANO;
            case "NULO" -> VerificadorTipos.NULO;
            default -> null;
        };
        return Operando.literal(lit.getValor(), tipo);
    }

    private Operando generarIdentificador(Identificador id) {
        if (consulta.esAtributoImplicito(id.getNombre())) {
            Operando campo = consulta.operandoAtributoClaseActual(id.getNombre());
            Operando temp = ctx.nuevoTemporal(campo.getTipo());
            ctx.emitir(OpCuarteta.GET_FIELD, consulta.operandoThis(), campo, temp);
            return temp;
        }
        return consulta.operandoVariable(id.getNombre());
    }

    private Operando generarBinaria(OperacionBinaria bin) {
        String op = bin.getOperador();
        if (OpCuarteta.esRelacional(op) || OpCuarteta.esLogico(op)) {
            return generarBooleanaComoValor(bin);
        }
        Operando izq = generar(bin.getIzquierda());
        Operando der = generar(bin.getDerecha());
        Tipo tipoRes = ReglasOperadores.tipoOperacionBinaria(op, izq.getTipo(), der.getTipo(), ctx.getJerarquia());
        Operando temp = ctx.nuevoTemporal(tipoRes);
        ctx.emitir(OpCuarteta.desdeAritmetico(op), izq, der, temp);
        return temp;
    }

    private Operando generarUnaria(OperacionUnaria un) {
        if ("!".equals(un.getOperador())) {
            return generarBooleanaComoValor(un);
        }
        Operando operando = generar(un.getOperando());
        if ("+".equals(un.getOperador())) return operando;
        Operando temp = ctx.nuevoTemporal(operando.getTipo());
        ctx.emitir(OpCuarteta.MENOS, operando, null, temp);
        return temp;
    }

    private Operando generarBooleanaComoValor(Expresion expr) {
        Operando temp = ctx.nuevoTemporal(VerificadorTipos.BOOLEANO);
        Operando lVerdadero = ctx.nuevaEtiqueta();
        Operando lFalso = ctx.nuevaEtiqueta();
        Operando lFin = ctx.nuevaEtiqueta();

        generarSalto(expr, lVerdadero, lFalso);

        ctx.emitirEtiqueta(lVerdadero);
        ctx.emitir(OpCuarteta.ASIG, Operando.booleano(true), null, temp);
        ctx.emitirSalto(lFin);

        ctx.emitirEtiqueta(lFalso);
        ctx.emitir(OpCuarteta.ASIG, Operando.booleano(false), null, temp);
        ctx.emitirEtiqueta(lFin);
        return temp;
    }

    private Operando generarTernaria(ExpresionTernaria ter) {
        Operando lVerdadero = ctx.nuevaEtiqueta();
        Operando lFalso = ctx.nuevaEtiqueta();
        Operando lFin = ctx.nuevaEtiqueta();

        Operando temp = ctx.nuevoTemporal(null);
        generarSalto(ter.getCondicion(), lVerdadero, lFalso);

        ctx.emitirEtiqueta(lVerdadero);
        Operando valV = generar(ter.getSiVerdadero());
        Tipo tipoFinal = valV != null ? valV.getTipo() : null;
        Operando tempTipado = (tipoFinal != null) ? Operando.temporal(temp.getNumeroTemporal(), tipoFinal) : temp;
        ctx.emitir(OpCuarteta.ASIG, valV, null, tempTipado);
        ctx.emitirSalto(lFin);

        ctx.emitirEtiqueta(lFalso);
        Operando valF = generar(ter.getSiFalso());
        ctx.emitir(OpCuarteta.ASIG, valF, null, tempTipado);
        ctx.emitirEtiqueta(lFin);
        return tempTipado;
    }

    private Operando generarAccesoIndice(AccesoIndice acc) {
        Operando arr = generar(acc.getArreglo());
        Operando idx = generar(acc.getIndice());
        Tipo tipoElem = null;
        if (arr != null && arr.getTipo() != null && arr.getTipo().getDimensiones() > 0) {
            Tipo t = arr.getTipo();
            tipoElem = new Tipo(t.getBase(), t.getNombreTipo(), t.getDimensiones() - 1);
        }
        Operando temp = ctx.nuevoTemporal(tipoElem);
        ctx.emitir(OpCuarteta.ARR_GET, arr, idx, temp);
        return temp;
    }

    private Operando generarAccesoAtributo(AccesoAtributo acc) {
        Operando obj = generar(acc.getObjeto());
        boolean esLongitudArreglo = obj != null && obj.getTipo() != null && obj.getTipo().getDimensiones() > 0
                && ("length".equals(acc.getAtributo()) || "longitud".equals(acc.getAtributo()));

        if (esLongitudArreglo) {
            Operando temp = ctx.nuevoTemporal(VerificadorTipos.ENTERO);
            ctx.emitir(OpCuarteta.ARR_LEN, obj, null, temp);
            return temp;
        }

        Operando campo = consulta.operandoCampo(obj != null ? obj.getTipo() : null, acc.getAtributo());
        Operando temp = ctx.nuevoTemporal(campo.getTipo());
        ctx.emitir(OpCuarteta.GET_FIELD, obj, campo, temp);
        return temp;
    }

    private Operando generarLectura() {
        Operando temp = ctx.nuevoTemporal(VerificadorTipos.CADENA);
        ctx.emitir(OpCuarteta.READ, null, null, temp);
        return temp;
    }

    private Operando generarListaComoArreglo(ListaValores lista) {
        List<Expresion> elementos = lista.getElementos();
        List<Operando> valores = new ArrayList<>(elementos.size());
        Tipo tipoElem = null;
        for (Expresion el : elementos) {
            Operando val = generar(el);
            valores.add(val);
            Tipo t = (val != null) ? val.getTipo() : null;
            if (t == null) continue;
            if (tipoElem == null) {
                tipoElem = t;
            } else if (tipoElem.getDimensiones() == 0 && t.getDimensiones() == 0
                    && ((VerificadorTipos.esEntero(tipoElem) && VerificadorTipos.esDecimal(t))
                    || (VerificadorTipos.esDecimal(tipoElem) && VerificadorTipos.esEntero(t)))) {
                tipoElem = VerificadorTipos.DECIMAL;
            }
        }
        Tipo tipoArr = (tipoElem != null)
                ? new Tipo(tipoElem.getBase(), tipoElem.getNombreTipo(), tipoElem.getDimensiones() + 1)
                : null;
        Operando temp = ctx.nuevoTemporal(tipoArr);
        ctx.emitir(OpCuarteta.ARR_NEW, Operando.referencia("LISTA", tipoElem), Operando.entero(valores.size()), temp);
        for (int i = 0; i < valores.size(); i++) {
            ctx.emitir(OpCuarteta.ARR_SET, valores.get(i), Operando.entero(i), temp);
        }
        return temp;
    }
}
