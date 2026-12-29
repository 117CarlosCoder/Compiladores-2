package com.compiladores.cuartetas.base;

import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.Tipo;

import java.util.List;

public class ConsultaSimbolosCuartetas {

    private final ContextoCuartetas ctx;

    public ConsultaSimbolosCuartetas(ContextoCuartetas ctx) {
        this.ctx = ctx;
    }

    public Operando operandoThis() {
        String clase = ctx.getClaseActual();
        return Operando.referencia("this", clase != null ? Tipo.clase(clase) : null);
    }

    public Operando operandoVariable(String nombre) {
        if ("this".equals(nombre)) return operandoThis();
        if ("super".equals(nombre)) {
            String padre = ctx.getClaseActual() != null ? ctx.getJerarquia().obtenerPadre(ctx.getClaseActual()) : null;
            return Operando.referencia("super", padre != null ? Tipo.clase(padre) : null);
        }
        Simbolo sim = buscarVariableEnAmbito(nombre);
        return (sim != null) ? Operando.variable(sim) : Operando.referencia(nombre, null);
    }

    public Operando operandoCampo(Tipo tipoObjeto, String nombreCampo) {
        if (tipoObjeto != null && tipoObjeto.getNombreTipo() != null) {
            Simbolo attr = ctx.getJerarquia().buscarAtributo(tipoObjeto.getNombreTipo(), nombreCampo);
            if (attr != null) return Operando.atributo(attr);
        }
        return Operando.referencia(nombreCampo, null);
    }

    public Operando operandoAtributoClaseActual(String nombreAtributo) {
        String clase = ctx.getClaseActual();
        if (clase != null) {
            Simbolo attr = ctx.getJerarquia().buscarAtributo(clase, nombreAtributo);
            if (attr != null) return Operando.atributo(attr);
        }
        return Operando.referencia(nombreAtributo, null);
    }

    public boolean esAtributoImplicito(String nombre) {
        String claseActual = ctx.getClaseActual();
        if (claseActual == null || "this".equals(nombre) || "super".equals(nombre)) return false;

        Ambito actual = ctx.getAmbitoActual();
        while (actual != null && !actual.getNombre().startsWith("class:") && actual.getPadre() != null) {
            if (actual.buscarEnActual(nombre) != null) return false;
            actual = actual.getPadre();
        }
        return ctx.getJerarquia().buscarAtributo(claseActual, nombre) != null;
    }

    public Operando subrutinaFuncion(String nombre, List<Tipo> tiposParametros) {
        Simbolo sim = buscarSubrutina(ctx.getTabla().getAmbitoGlobal(), nombre, CategoriaSimbolo.FUNCION, tiposParametros);
        return Operando.funcion(sim, conSufijoTipos(nombre, tiposParametros));
    }

    public Operando subrutinaConstructor(String clase, List<Tipo> tiposParametros) {
        Ambito ambClase = ctx.getJerarquia().obtenerAmbito(clase);
        Simbolo sim = buscarSubrutina(ambClase, clase, CategoriaSimbolo.CONSTRUCTOR, tiposParametros);
        return Operando.funcion(sim, conSufijoTipos(clase + "_" + clase, tiposParametros));
    }

    public Operando subrutinaMetodo(String clase, String metodo, List<Tipo> tiposParametros) {
        Ambito ambClase = ctx.getJerarquia().obtenerAmbito(clase);
        Simbolo sim = buscarSubrutina(ambClase, metodo, CategoriaSimbolo.METODO, tiposParametros);
        return Operando.funcion(sim, conSufijoTipos(clase + "_" + metodo, tiposParametros));
    }

    public Operando subrutinaDeSimbolo(Simbolo simbolo) {
        return Operando.funcion(simbolo, nombreDeSimbolo(simbolo));
    }

    public String nombreDeSimbolo(Simbolo simbolo) {
        if (simbolo == null) return "";
        if (simbolo.getCategoria() == CategoriaSimbolo.CONSTRUCTOR) {
            return conSufijoTipos(extraerClase(simbolo) + "_" + extraerClase(simbolo), simbolo.getTiposParametros());
        }
        if (simbolo.getCategoria() == CategoriaSimbolo.METODO) {
            return conSufijoTipos(extraerClase(simbolo) + "_" + simbolo.getNombre(), simbolo.getTiposParametros());
        }
        return conSufijoTipos(simbolo.getNombre(), simbolo.getTiposParametros());
    }

    private Simbolo buscarVariableEnAmbito(String nombre) {
        Ambito actual = ctx.getAmbitoActual();
        return (actual != null) ? actual.buscar(nombre) : null;
    }

    private Simbolo buscarSubrutina(Ambito ambito, String nombre, CategoriaSimbolo cat, List<Tipo> tipos) {
        if (ambito == null) return null;
        for (Simbolo s : ambito.buscarPorNombreEnActual(nombre)) {
            if (s.getCategoria() == cat && s.getTiposParametros().equals(tipos)) {
                return s;
            }
        }
        return null;
    }

    private String extraerClase(Simbolo simbolo) {
        String amb = simbolo.getAmbito();
        if (amb != null && amb.startsWith("class:")) {
            return amb.substring("class:".length());
        }
        return simbolo.getNombre();
    }

    private String conSufijoTipos(String base, List<Tipo> tipos) {
        if (tipos == null || tipos.isEmpty()) return base;
        StringBuilder sb = new StringBuilder(base);
        for (Tipo t : tipos) {
            sb.append('_').append(formatearTipo(t));
        }
        return sb.toString();
    }

    private String formatearTipo(Tipo tipo) {
        if (tipo == null) return "OBJ";
        String base = (tipo.getNombreTipo() != null && !tipo.getNombreTipo().isBlank())
                ? tipo.getNombreTipo()
                : tipo.getBase().name();
        return (tipo.getDimensiones() > 0) ? base + "_ARR".repeat(tipo.getDimensiones()) : base;
    }
}
