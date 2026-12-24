package com.compiladores.semantico.analizador;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.expresiones.*;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.EntradaTipo;
import com.compiladores.semantico.tipos.JerarquiaTipos;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.servicio.modelo.ErrorCompilacion;

import java.util.List;

import static com.compiladores.semantico.analizador.VerificadorTipos.*;

public class EvaluadorExpresiones {

    private final ContextoSemantico ctx;
    private final ResolvedorLlamadas resolvedorLlamadas;

    public EvaluadorExpresiones(ContextoSemantico ctx) {
        this.ctx = ctx;
        this.resolvedorLlamadas = new ResolvedorLlamadas(this, ctx);
    }

    public EvaluadorExpresiones(JerarquiaTipos jerarquia, List<ErrorCompilacion> errores) {
        this(new ContextoSemantico(jerarquia, errores));
    }

    public Tipo evaluar(Expresion expr, Ambito ambito, String archivo) {
        Ambito ambitoAnterior = ctx.getAmbitoActual();
        String archivoAnterior = ctx.getArchivoActual();
        ctx.setAmbitoActual(ambito);
        ctx.setArchivoActual(archivo);
        try {
            return evaluar(expr);
        } finally {
            ctx.setAmbitoActual(ambitoAnterior);
            ctx.setArchivoActual(archivoAnterior);
        }
    }

    public Tipo evaluar(Expresion expr) {
        if (expr == null) return null;
        Tipo resultado = switch (expr) {
            case Literal lit              -> Tipo.desdeTexto(lit.getTipoLiteral());
            case Identificador id         -> evaluarIdentificador(id);
            case OperacionBinaria bin     -> evaluarBinaria(bin);
            case OperacionUnaria un       -> evaluarUnaria(un);
            case ExpresionTernaria ter    -> evaluarTernaria(ter);
            case AccesoIndice acc         -> evaluarAccesoIndice(acc);
            case ListaValores lista       -> evaluarListaValores(lista);
            case AccesoAtributo acc       -> resolvedorLlamadas.evaluarAccesoAtributo(acc);
            case Llamada llamada          -> resolvedorLlamadas.evaluarLlamada(llamada);
            case NuevoObjeto nuevo        -> resolvedorLlamadas.evaluarNuevoObjeto(nuevo);
            case NuevoArreglo nuevo       -> resolvedorLlamadas.evaluarNuevoArreglo(nuevo);
            case ExpresionLectura ignored -> CADENA;
            default -> null;
        };
        ctx.getTraza().escribirPasoEnTraza("evaluar(" + expr.getClass().getSimpleName() + ") -> " + (resultado != null ? resultado : "ERROR"));
        return resultado;
    }

    private Tipo evaluarIdentificador(Identificador id) {
        String claseActual = ctx.getClaseActual();
        if ("this".equals(id.getNombre())) {
            if (claseActual == null) {
                ctx.error(id, "Uso de 'this' fuera de una clase");
                return null;
            }
            return Tipo.clase(claseActual);
        }
        if ("super".equals(id.getNombre())) {
            String padre = (claseActual != null) ? ctx.getJerarquia().obtenerPadre(claseActual) : null;
            if (padre == null) {
                ctx.error(id, "Uso de 'super' en una clase sin superclase");
                return null;
            }
            return Tipo.clase(padre);
        }

        Simbolo sim = buscarIdentificador(id, claseActual);
        if (sim == null) {
            ctx.error(id, "Identificador no declarado: '" + id.getNombre() + "'");
            return null;
        }
        return sim.getTipo();
    }

    private Simbolo buscarIdentificador(Identificador id, String claseActual) {
        Ambito ambito = ctx.getAmbitoActual();
        if (claseActual == null) {
            return (ambito != null) ? ambito.buscar(id.getNombre()) : null;
        }

        // 1. Ámbitos locales y la propia clase (sin saltar todavía a GLOBAL)
        Ambito actual = ambito;
        while (actual != null && actual.getPadre() != null) {
            Simbolo local = actual.buscarEnActual(id.getNombre());
            if (local != null) return local;
            actual = actual.getPadre();
        }

        // 2. Atributos heredados en la jerarquía de clases (validando visibilidad)
        Simbolo heredado = ctx.getJerarquia().buscarAtributo(claseActual, id.getNombre());
        if (heredado != null) {
            ValidadorPOO.validarVisibilidad(heredado, id, ctx);
            return heredado;
        }

        // 3. Ámbito GLOBAL
        return (actual != null) ? actual.buscarEnActual(id.getNombre()) : null;
    }

    private Tipo evaluarBinaria(OperacionBinaria bin) {
        Tipo izq = evaluar(bin.getIzquierda());
        Tipo der = evaluar(bin.getDerecha());
        if (izq == null || der == null) return null;

        Tipo resultado = ReglasOperadores.tipoOperacionBinaria(bin.getOperador(), izq, der, ctx.getJerarquia());
        if (resultado == null) {
            ctx.error(bin, "Operación '" + bin.getOperador() + "' inválida entre " + izq + " y " + der);
        }
        return resultado;
    }

    private Tipo evaluarUnaria(OperacionUnaria un) {
        Tipo tipo = evaluar(un.getOperando());
        if (tipo == null) return null;

        Tipo resultado = ReglasOperadores.tipoOperacionUnaria(un.getOperador(), tipo);
        if (resultado == null) {
            ctx.error(un, "Operador unario '" + un.getOperador() + "' inválido para tipo " + tipo);
        }
        return resultado;
    }

    private Tipo evaluarTernaria(ExpresionTernaria ter) {
        Tipo cond = evaluar(ter.getCondicion());
        if (cond != null && !esBooleano(cond)) {
            ctx.error(ter.getCondicion(), "La condición del operador ternario debe ser BOOLEANO, se obtuvo " + cond);
        }

        Tipo siTrue = evaluar(ter.getSiVerdadero());
        Tipo siFalse = evaluar(ter.getSiFalso());
        if (siTrue == null || siFalse == null) return null;

        if (sonAsignables(siTrue, siFalse, ctx.getJerarquia())) return siTrue;
        if (sonAsignables(siFalse, siTrue, ctx.getJerarquia())) return siFalse;

        ctx.error(ter, "Ramas incompatibles en operador ternario: " + siTrue + " y " + siFalse);
        return null;
    }

    private Tipo evaluarAccesoIndice(AccesoIndice acc) {
        Tipo tipoArr = evaluar(acc.getArreglo());
        Tipo tipoIdx = evaluar(acc.getIndice());

        if (tipoIdx != null && !esEntero(tipoIdx)) {
            ctx.error(acc.getIndice(), "El índice del arreglo debe ser ENTERO, se obtuvo " + tipoIdx);
        }
        if (tipoArr == null) return null;

        if (!esArreglo(tipoArr)) {
            ctx.error(acc, "No se puede indexar un valor de tipo " + tipoArr + " (no es un arreglo)");
            return null;
        }
        validarRangoIndiceConstante(acc);
        return new Tipo(tipoArr.getBase(), tipoArr.getNombreTipo(), tipoArr.getDimensiones() - 1);
    }

    private void validarRangoIndiceConstante(AccesoIndice acc) {
        if (ctx.getTabla() == null) return;
        Integer indice = ValidadorDeclaraciones.evaluarConstanteEntera(acc.getIndice());
        if (indice == null) return;

        EntradaTipo et = buscarEntradaTipoArreglo(acc.getArreglo());
        if (et != null && et.getMinimo() != null && et.getMaximo() != null) {
            if (indice < et.getMinimo() || indice > et.getMaximo()) {
                ctx.error(acc.getIndice(), "Índice fuera de rango: " + indice
                        + " fuera del límite [" + et.getMinimo() + ".." + et.getMaximo() + "]");
            }
        }
    }

    private EntradaTipo buscarEntradaTipoArreglo(Expresion expr) {
        if (expr instanceof Identificador id) {
            Simbolo sim = buscarSimboloSilencioso(id.getNombre());
            return (sim != null) ? ctx.getTabla().getTablaTipos().buscarPorId(sim.getTipoId()) : null;
        }
        if (expr instanceof AccesoAtributo acc) {
            Tipo tipoObj = evaluarSilenciosoObjeto(acc.getObjeto());
            if (tipoObj == null || tipoObj.getNombreTipo() == null) return null;
            Simbolo attr = ctx.getJerarquia().buscarAtributo(tipoObj.getNombreTipo(), acc.getAtributo());
            return (attr != null) ? ctx.getTabla().getTablaTipos().buscarPorId(attr.getTipoId()) : null;
        }
        if (expr instanceof AccesoIndice acc) {
            EntradaTipo padre = buscarEntradaTipoArreglo(acc.getArreglo());
            return (padre != null && padre.getTipoBaseId() != null)
                    ? ctx.getTabla().getTablaTipos().buscarPorId(padre.getTipoBaseId()) : null;
        }
        return null;
    }

    private Tipo evaluarSilenciosoObjeto(Expresion expr) {
        if (expr instanceof Identificador id) {
            if ("this".equals(id.getNombre())) return ctx.getClaseActual() != null ? Tipo.clase(ctx.getClaseActual()) : null;
            Simbolo sim = buscarSimboloSilencioso(id.getNombre());
            return (sim != null) ? sim.getTipo() : null;
        }
        if (expr instanceof AccesoAtributo acc) {
            Tipo base = evaluarSilenciosoObjeto(acc.getObjeto());
            if (base == null || base.getNombreTipo() == null) return null;
            Simbolo attr = ctx.getJerarquia().buscarAtributo(base.getNombreTipo(), acc.getAtributo());
            return (attr != null) ? attr.getTipo() : null;
        }
        return null;
    }

    private Simbolo buscarSimboloSilencioso(String nombre) {
        Ambito actual = ctx.getAmbitoActual();
        String claseActual = ctx.getClaseActual();
        if (claseActual == null) {
            return (actual != null) ? actual.buscar(nombre) : null;
        }
        while (actual != null && actual.getPadre() != null) {
            Simbolo local = actual.buscarEnActual(nombre);
            if (local != null) return local;
            actual = actual.getPadre();
        }
        Simbolo heredado = ctx.getJerarquia().buscarAtributo(claseActual, nombre);
        if (heredado != null) return heredado;
        return (actual != null) ? actual.buscarEnActual(nombre) : null;
    }

    private Tipo evaluarListaValores(ListaValores lista) {
        if (lista.getElementos() == null || lista.getElementos().isEmpty()) return null;

        Tipo tipoComun = null;
        for (Expresion elem : lista.getElementos()) {
            Tipo t = evaluar(elem);
            if (t == null) continue;
            if (tipoComun == null) {
                tipoComun = t;
            } else if (sonAsignables(tipoComun, t, ctx.getJerarquia())) {
                // tipoComun ya acepta t
            } else if (sonAsignables(t, tipoComun, ctx.getJerarquia())) {
                tipoComun = t;
            } else {
                ctx.error(elem, "Elemento incompatible en lista de valores: esperado " + tipoComun + ", obtenido " + t);
            }
        }
        return (tipoComun != null)
                ? new Tipo(tipoComun.getBase(), tipoComun.getNombreTipo(), tipoComun.getDimensiones() + 1)
                : null;
    }
}
