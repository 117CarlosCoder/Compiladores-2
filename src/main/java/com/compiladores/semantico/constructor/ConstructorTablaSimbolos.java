package com.compiladores.semantico.constructor;

import com.compiladores.ast.Instruccion;
import com.compiladores.ast.ProyectoAST;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.servicio.modelo.ErrorCompilacion;

import java.util.List;
import java.util.Map;

public class ConstructorTablaSimbolos {

    private TablaSimbolos tabla;
    private String archivo;
    private List<ErrorCompilacion> errores;

    public TablaSimbolos construir(ProyectoAST proyecto) {
        return construir(proyecto, null);
    }

    public TablaSimbolos construir(ProyectoAST proyecto, List<ErrorCompilacion> errores) {
        this.tabla = new TablaSimbolos();
        this.errores = errores;
        for (Map.Entry<String, Programa> importado : proyecto.getProgramasImportados().entrySet()) {
            registrarPrograma(importado.getValue(), importado.getKey());
        }
        if (proyecto.getPrincipal() != null) {
            registrarPrograma(proyecto.getPrincipal(), proyecto.getArchivoPrincipal());
        }
        return tabla;
    }

    public TablaSimbolos construir(Programa programa, String archivo) {
        return construir(programa, archivo, null);
    }

    public TablaSimbolos construir(Programa programa, String archivo, List<ErrorCompilacion> errores) {
        this.tabla = new TablaSimbolos();
        this.errores = errores;
        registrarPrograma(programa, archivo);
        return tabla;
    }

    private boolean guardar(Simbolo sim) {
        boolean agregado = tabla.guardarEnAmbitoActual(sim);
        if (!agregado && errores != null) {
            errores.add(new ErrorCompilacion(
                    ErrorCompilacion.TIPO_SEMANTICO,
                    archivo,
                    sim.getLinea(),
                    sim.getColumna(),
                    "Símbolo ya declarado en el ámbito " + sim.getAmbito() + ": '" + sim.getIdentificador() + "'"
            ));
        }
        return agregado;
    }

    private void registrarPrograma(Programa programa, String nombreArchivo) {
        this.archivo = nombreArchivo;
        registrarLista(programa.getGlobales(), CategoriaSimbolo.VARIABLE);

        if (!programa.getAmbito().isEmpty()) {
            tabla.entrarAmbito("MAIOR");
            tabla.asociarAmbito(programa, tabla.getAmbitoActual());
            registrarLista(programa.getAmbito(), CategoriaSimbolo.VARIABLE);
            tabla.salirAmbito();
        }
    }

    private void registrar(Instruccion inst, CategoriaSimbolo categoriaVar) {
        if (inst == null) return;

        switch (inst) {
            case DeclaracionVariable dv   -> guardar(FabricaSimbolos.variable(dv, categoriaVar, tabla.nombreAmbitoActual(), archivo));
            case DeclaracionArreglo da    -> guardar(FabricaSimbolos.arreglo(da, categoriaVar, tabla.nombreAmbitoActual(), archivo));
            case DeclaracionEstructura de -> registrarEstructura(de);
            case DeclaracionClase dc      -> registrarClase(dc);
            case Funcion fn               -> registrarFuncion(fn, CategoriaSimbolo.FUNCION);
            case CondicionalSi si         -> registrarSi(si);
            case CondicionalSwitch sw     -> registrarSwitch(sw);
            case CicloMientras cm         -> registrarConAmbito(cm.getEtiqueta(), cm.getAmbito());
            case CicloHacer ch            -> registrarConAmbito(ch.getEtiqueta(), ch.getAmbito());
            case CicloPara cp             -> registrarPara(cp);
            case Bloque b                 -> registrarConAmbito("block", b);
            default -> { }
        }
    }

    private void registrarEstructura(DeclaracionEstructura de) {
        if (!guardar(FabricaSimbolos.estructura(de, tabla.nombreAmbitoActual(), archivo))) return;

        tabla.entrarAmbito("struct:" + de.getNombre());
        tabla.asociarAmbito(de, tabla.getAmbitoActual());
        tabla.getJerarquiaTipos().registrarTipo(de.getNombre(), tabla.getAmbitoActual());
        registrarLista(de.getCampos(), CategoriaSimbolo.CAMPO);
        tabla.salirAmbito();
    }

    private void registrarClase(DeclaracionClase dc) {
        if (!guardar(FabricaSimbolos.clase(dc, archivo))) return;

        tabla.entrarAmbito("class:" + dc.getNombre());
        tabla.asociarAmbito(dc, tabla.getAmbitoActual());
        tabla.getJerarquiaTipos().registrarTipo(dc.getNombre(), tabla.getAmbitoActual());
        tabla.getJerarquiaTipos().registrarHerencia(dc.getNombre(), dc.getNombrePadre());
        registrarLista(dc.getAtributos(), CategoriaSimbolo.ATRIBUTO);
        for (Constructor c : dc.getConstructores()) registrarConstructor(c);
        for (Funcion m : dc.getMetodos()) registrarFuncion(m, CategoriaSimbolo.METODO);
        tabla.salirAmbito();
    }

    private void registrarConstructor(Constructor cons) {
        Simbolo sim = FabricaSimbolos.constructor(cons, tabla.nombreAmbitoActual(), archivo);
        guardar(sim);
        registrarCuerpoSubrutina(cons, "constructor:" + sim.getIdentificador(), cons.getParametros(), cons.getAmbito());
    }

    private void registrarFuncion(Funcion fn, CategoriaSimbolo categoria) {
        Simbolo sim = FabricaSimbolos.funcion(fn, categoria, tabla.nombreAmbitoActual(), archivo);
        guardar(sim);
        String prefijo = (categoria == CategoriaSimbolo.METODO) ? "method:" : "function:";
        registrarCuerpoSubrutina(fn, prefijo + sim.getIdentificador(), fn.getParametros(), fn.getAmbito());
    }

    private void registrarCuerpoSubrutina(com.compiladores.ast.NodoAST nodo, String nombreAmbito, List<Parametro> parametros, Bloque bloque) {
        tabla.entrarAmbito(nombreAmbito);
        tabla.asociarAmbito(nodo, tabla.getAmbitoActual());
        for (Parametro p : parametros) {
            guardar(FabricaSimbolos.parametro(p, tabla.nombreAmbitoActual(), archivo));
        }
        registrarBloque(bloque);
        tabla.salirAmbito();
    }

    private void registrarSi(CondicionalSi si) {
        registrarConAmbito(si.getEtiqueta(), si.getEntonces());
        for (CondicionalSi rama : si.getSinoSi()) registrarConAmbito(rama.getEtiqueta(), rama.getEntonces());
        if (si.getSino() != null) registrarConAmbito(si.getEtiquetaSino(), si.getSino());
    }

    private void registrarSwitch(CondicionalSwitch sw) {
        tabla.entrarAmbitoNumerado(sw.getEtiqueta());
        tabla.asociarAmbito(sw, tabla.getAmbitoActual());
        for (CasoSwitch caso : sw.getCasos()) {
            tabla.entrarAmbitoNumerado(caso.getEtiqueta());
            tabla.asociarAmbito(caso, tabla.getAmbitoActual());
            registrarLista(caso.getInstrucciones(), CategoriaSimbolo.VARIABLE);
            tabla.salirAmbito();
        }
        if (sw.getDefecto() != null) registrarConAmbito(sw.getEtiquetaDefecto(), sw.getDefecto());
        tabla.salirAmbito();
    }

    private void registrarPara(CicloPara cp) {
        tabla.entrarAmbitoNumerado(cp.getEtiqueta());
        tabla.asociarAmbito(cp, tabla.getAmbitoActual());
        registrar(cp.getInicio(), CategoriaSimbolo.VARIABLE);
        registrarBloque(cp.getAmbito());
        tabla.salirAmbito();
    }

    private void registrarConAmbito(String etiqueta, Bloque bloque) {
        tabla.entrarAmbitoNumerado(etiqueta);
        tabla.asociarAmbito(bloque, tabla.getAmbitoActual());
        registrarBloque(bloque);
        tabla.salirAmbito();
    }

    private void registrarBloque(Bloque bloque) {
        if (bloque != null) registrarLista(bloque.getInstrucciones(), CategoriaSimbolo.VARIABLE);
    }

    private void registrarLista(List<Instruccion> instrucciones, CategoriaSimbolo categoriaVar) {
        for (Instruccion inst : instrucciones) registrar(inst, categoriaVar);
    }
}
