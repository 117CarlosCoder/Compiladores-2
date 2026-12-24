package com.compiladores.semantico.constructor;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.NodoAST;
import com.compiladores.ast.ProyectoAST;
import com.compiladores.ast.expresiones.Literal;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.TablaTipos;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;
import com.compiladores.servicio.modelo.ErrorCompilacion;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ConstructorTablaSimbolos {

    private record ArregloPendiente(Simbolo simbolo, List<Integer> tamanios) {
    }

    private TablaSimbolos tabla;
    private String archivo;
    private String paqueteActual;
    private List<ErrorCompilacion> errores;
    private List<ArregloPendiente> arreglosPendientes;

    public TablaSimbolos construir(ProyectoAST proyecto) {
        return construir(proyecto, null);
    }

    public TablaSimbolos construir(ProyectoAST proyecto, List<ErrorCompilacion> errores) {
        this.tabla = new TablaSimbolos();
        this.errores = errores;
        this.arreglosPendientes = new ArrayList<>();
        for (Map.Entry<String, Programa> importado : proyecto.getProgramasImportados().entrySet()) {
            registrarPrograma(importado.getValue(), importado.getKey());
        }
        if (proyecto.getPrincipal() != null) {
            registrarPrograma(proyecto.getPrincipal(), proyecto.getArchivoPrincipal());
        }
        finalizarTabla();
        return tabla;
    }

    public TablaSimbolos construir(Programa programa, String archivo) {
        return construir(programa, archivo, null);
    }

    public TablaSimbolos construir(Programa programa, String archivo, List<ErrorCompilacion> errores) {
        this.tabla = new TablaSimbolos();
        this.errores = errores;
        this.arreglosPendientes = new ArrayList<>();
        registrarPrograma(programa, archivo);
        finalizarTabla();
        return tabla;
    }

    private void finalizarTabla() {
        TablaTipos tablaTipos = tabla.getTablaTipos();
        tablaTipos.resolverPadres();

        for (ArregloPendiente pendiente : arreglosPendientes) {
            Simbolo sim = pendiente.simbolo();
            int tipoId = tablaTipos.registrarArreglo(sim.getTipo(), pendiente.tamanios(), sim.getAmbito());
            sim.setTipoId(tipoId);
        }

        List<Simbolo> todos = tabla.obtenerTodosLosSimbolos();
        for (int i = 0; i < todos.size(); i++) {
            Simbolo sim = todos.get(i);
            sim.setId(i);
            if (sim.getTipoId() < 0 && sim.getTipo() != null) {
                sim.setTipoId(tablaTipos.obtenerIdDeTipo(sim.getTipo(), sim.getAmbito()));
            }
            if (esSubrutina(sim.getCategoria())) {
                List<Integer> idsParams = new ArrayList<>();
                for (Tipo tp : sim.getTiposParametros()) {
                    idsParams.add(tablaTipos.obtenerIdDeTipo(tp, sim.getAmbito()));
                }
                sim.setIdsTiposParametros(List.copyOf(idsParams));
            }
        }
    }

    private boolean esSubrutina(CategoriaSimbolo cat) {
        return cat == CategoriaSimbolo.FUNCION || cat == CategoriaSimbolo.METODO || cat == CategoriaSimbolo.CONSTRUCTOR;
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
        this.paqueteActual = resolverPaquete(programa.getPaquete(), nombreArchivo);
        registrarLista(programa.getGlobales(), CategoriaSimbolo.VARIABLE);

        if (!programa.getAmbito().isEmpty()) {
            tabla.entrarAmbito("MAIOR");
            tabla.asociarAmbito(programa, tabla.getAmbitoActual());
            registrarLista(programa.getAmbito(), CategoriaSimbolo.VARIABLE);
            tabla.salirAmbito();
        }
    }

    private String resolverPaquete(String paqueteExplicito, String nombreArchivo) {
        if (paqueteExplicito != null && !paqueteExplicito.isBlank()) {
            return paqueteExplicito.trim();
        }
        if (nombreArchivo == null) return "";
        String normalizado = nombreArchivo.replace('\\', '/');
        int ultimaBarra = normalizado.lastIndexOf('/');
        if (ultimaBarra <= 0) return "";
        return normalizado.substring(0, ultimaBarra).replace('/', '.');
    }

    private void registrar(Instruccion inst, CategoriaSimbolo categoriaVar) {
        if (inst == null) return;

        switch (inst) {
            case DeclaracionVariable dv   -> guardar(FabricaSimbolos.variable(dv, categoriaVar, tabla.nombreAmbitoActual(), archivo));
            case DeclaracionArreglo da    -> registrarArreglo(da, categoriaVar);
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

    private void registrarArreglo(DeclaracionArreglo da, CategoriaSimbolo categoriaVar) {
        Simbolo sim = FabricaSimbolos.arreglo(da, categoriaVar, tabla.nombreAmbitoActual(), archivo);
        if (guardar(sim)) {
            List<Integer> tamanios = new ArrayList<>();
            for (Expresion dim : da.getDimensiones()) {
                if (dim instanceof Literal lit && lit.getValor() instanceof Integer n && n > 0) {
                    tamanios.add(n);
                } else {
                    tamanios.add(null);
                }
            }
            arreglosPendientes.add(new ArregloPendiente(sim, tamanios));
        }
    }

    private void registrarEstructura(DeclaracionEstructura de) {
        String ambitoPadre = tabla.nombreAmbitoActual();
        Simbolo sim = FabricaSimbolos.estructura(de, ambitoPadre, archivo);
        if (!guardar(sim)) return;

        sim.setTipoId(tabla.getTablaTipos().registrarEstructura(de.getNombre(), ambitoPadre));

        tabla.entrarAmbito("struct:" + de.getNombre());
        tabla.asociarAmbito(de, tabla.getAmbitoActual());
        tabla.getJerarquiaTipos().registrarTipo(de.getNombre(), tabla.getAmbitoActual());
        registrarLista(de.getCampos(), CategoriaSimbolo.CAMPO);
        tabla.salirAmbito();
    }

    private void registrarClase(DeclaracionClase dc) {
        Simbolo sim = FabricaSimbolos.clase(dc, archivo);
        if (!guardar(sim)) return;

        sim.setTipoId(tabla.getTablaTipos().registrarClase(dc.getNombre(), dc.getNombrePadre(), "GLOBAL"));

        tabla.entrarAmbito("class:" + dc.getNombre());
        tabla.asociarAmbito(dc, tabla.getAmbitoActual());
        tabla.getJerarquiaTipos().registrarTipo(dc.getNombre(), tabla.getAmbitoActual());
        tabla.getJerarquiaTipos().registrarPaquete(dc.getNombre(), paqueteActual);
        tabla.getJerarquiaTipos().registrarHerencia(dc.getNombre(), dc.getNombrePadre());
        registrarLista(dc.getAtributos(), CategoriaSimbolo.ATRIBUTO);
        for (Constructor c : dc.getConstructores()) registrarConstructor(c);
        for (Funcion m : dc.getMetodos()) registrarFuncion(m, CategoriaSimbolo.METODO);
        tabla.salirAmbito();
    }

    private void registrarConstructor(Constructor cons) {
        Simbolo sim = FabricaSimbolos.constructor(cons, tabla.nombreAmbitoActual(), archivo);
        guardar(sim);
        registrarCuerpoSubrutina(cons, "constructor:" + sim.getIdentificador(), cons.getParametros(), cons.getAmbito(), null, null);
    }

    private void registrarFuncion(Funcion fn, CategoriaSimbolo categoria) {
        Simbolo sim = FabricaSimbolos.funcion(fn, categoria, tabla.nombreAmbitoActual(), archivo);
        guardar(sim);
        String prefijo = (categoria == CategoriaSimbolo.METODO) ? "method:" : "function:";
        Tipo tipoRet = (sim.getTipo() != null && sim.getTipo().getBase() != TipoBase.VACIO) ? sim.getTipo() : null;
        registrarCuerpoSubrutina(fn, prefijo + sim.getIdentificador(), fn.getParametros(), fn.getAmbito(), fn, tipoRet);
    }

    private void registrarCuerpoSubrutina(NodoAST nodo, String nombreAmbito, List<Parametro> parametros,
                                          Bloque bloque, Funcion fnRetorno, Tipo tipoRetorno) {
        tabla.entrarAmbito(nombreAmbito);
        tabla.asociarAmbito(nodo, tabla.getAmbitoActual());
        for (Parametro p : parametros) {
            guardar(FabricaSimbolos.parametro(p, tabla.nombreAmbitoActual(), archivo));
        }
        registrarBloque(bloque);
        if (fnRetorno != null && tipoRetorno != null) {
            tabla.guardarEnAmbitoActual(FabricaSimbolos.retorno(fnRetorno, tipoRetorno, tabla.nombreAmbitoActual(), archivo));
        }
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
