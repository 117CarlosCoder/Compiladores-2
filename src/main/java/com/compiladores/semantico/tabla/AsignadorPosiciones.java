package com.compiladores.semantico.tabla;

import com.compiladores.ast.instrucciones.TipoParametro;
import com.compiladores.semantico.tipos.EntradaTipo;
import com.compiladores.semantico.tipos.JerarquiaTipos;
import com.compiladores.semantico.tipos.TablaTipos;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

import java.util.HashSet;
import java.util.Set;

public class AsignadorPosiciones {

    public void asignar(TablaSimbolos tabla) {
        if (tabla == null) return;
        calcularTamaniosEstructuras(tabla);
        asignarEnAmbito(tabla.getAmbitoGlobal(), new int[]{0}, tabla);
    }

    private void calcularTamaniosEstructuras(TablaSimbolos tabla) {
        TablaTipos tablaTipos = tabla.getTablaTipos();
        for (var entry : tabla.getJerarquiaTipos().getAmbitosTipos().entrySet()) {
            Ambito amb = entry.getValue();
            if (!amb.getNombre().startsWith("struct:")) continue;

            int total = 0;
            for (Simbolo s : amb.getSimbolos().values()) {
                if (s.getCategoria() == CategoriaSimbolo.CAMPO) {
                    total += tamanioDato(s, tabla);
                }
            }
            EntradaTipo et = tablaTipos.buscarPorNombre(entry.getKey());
            if (et != null && total > 0) {
                et.setTamanio(total);
            }
        }
    }

    private void asignarEnAmbito(Ambito amb, int[] contador, TablaSimbolos tabla) {
        String nombre = amb.getNombre();

        if (nombre.startsWith("class:")) {
            String clase = nombre.substring("class:".length());
            int posAtributo = tamanioAtributosHeredados(clase, tabla);
            for (Simbolo s : amb.getSimbolos().values()) {
                if (s.getCategoria() == CategoriaSimbolo.ATRIBUTO) {
                    int tam = tamanioDato(s, tabla);
                    s.setPosicion(posAtributo);
                    s.setTamanio(tam);
                    posAtributo += tam;
                }
            }
            EntradaTipo et = tabla.getTablaTipos().buscarPorNombre(clase);
            if (et != null && posAtributo > 0) {
                et.setTamanio(posAtributo);
            }
            for (Ambito hijo : amb.getHijos()) {
                asignarEnAmbito(hijo, new int[]{0}, tabla);
            }
            return;
        }

        if (nombre.startsWith("struct:")) {
            int posCampo = 0;
            for (Simbolo s : amb.getSimbolos().values()) {
                if (s.getCategoria() == CategoriaSimbolo.CAMPO) {
                    int tam = tamanioDato(s, tabla);
                    s.setPosicion(posCampo);
                    s.setTamanio(tam);
                    posCampo += tam;
                }
            }
            return;
        }

        int[] contadorLocal = esInicioSubrutina(amb) ? new int[]{0} : contador;
        Simbolo simboloRetorno = null;

        for (Simbolo s : amb.getSimbolos().values()) {
            if (s.getCategoria() == CategoriaSimbolo.RETORNO) {
                simboloRetorno = s;
            } else if (esDatoLocalOGlobal(s.getCategoria())) {
                int tam = tamanioDato(s, tabla);
                s.setPosicion(contadorLocal[0]);
                s.setTamanio(tam);
                contadorLocal[0] += tam;
            }
        }

        for (Ambito hijo : amb.getHijos()) {
            asignarEnAmbito(hijo, contadorLocal, tabla);
        }

        if (simboloRetorno != null) {
            int tamRet = tamanioDato(simboloRetorno, tabla);
            simboloRetorno.setPosicion(contadorLocal[0]);
            simboloRetorno.setTamanio(tamRet);
            contadorLocal[0] += tamRet;
        }
    }

    private int tamanioAtributosHeredados(String nombreClase, TablaSimbolos tabla) {
        JerarquiaTipos jerarquia = tabla.getJerarquiaTipos();
        int total = 0;
        Set<String> visitados = new HashSet<>();
        visitados.add(nombreClase);

        String actual = jerarquia.obtenerPadre(nombreClase);
        while (actual != null && visitados.add(actual)) {
            Ambito ambPadre = jerarquia.obtenerAmbito(actual);
            if (ambPadre != null) {
                for (Simbolo s : ambPadre.getSimbolos().values()) {
                    if (s.getCategoria() == CategoriaSimbolo.ATRIBUTO) {
                        total += tamanioDato(s, tabla);
                    }
                }
            }
            actual = jerarquia.obtenerPadre(actual);
        }
        return total;
    }

    private int tamanioDato(Simbolo s, TablaSimbolos tabla) {
        // Parámetro estructura por referencia ({} Struct en Y?) ocupa 1 posición (referencia)
        if (s.getCategoria() == CategoriaSimbolo.PARAMETRO && s.getTipoParametro() == TipoParametro.ESTRUCTURA) {
            return 1;
        }

        // Referencia a objeto de clase en Heap ocupa 1 posición
        Tipo tipo = s.getTipo();
        if (tipo != null && tipo.getDimensiones() == 0 && tipo.getBase() == TipoBase.CLASE && tipo.getNombreTipo() != null) {
            Ambito ambTipo = tabla.getJerarquiaTipos().obtenerAmbito(tipo.getNombreTipo());
            if (ambTipo != null && ambTipo.getNombre().startsWith("class:")) {
                return 1;
            }
        }

        EntradaTipo entrada = tabla.getTablaTipos().buscarPorId(s.getTipoId());
        return (entrada != null && entrada.getTamanio() > 0) ? entrada.getTamanio() : 1;
    }

    private boolean esInicioSubrutina(Ambito amb) {
        String nombre = amb.getNombre();
        Ambito padre = amb.getPadre();
        if (padre == null) return false;
        if (nombre.startsWith("function:") && "GLOBAL".equals(padre.getNombre())) {
            return true;
        }
        return (nombre.startsWith("method:") || nombre.startsWith("constructor:"))
                && padre.getNombre().startsWith("class:");
    }

    private boolean esDatoLocalOGlobal(CategoriaSimbolo categoria) {
        return categoria == CategoriaSimbolo.VARIABLE
                || categoria == CategoriaSimbolo.ARREGLO
                || categoria == CategoriaSimbolo.PARAMETRO;
    }
}
