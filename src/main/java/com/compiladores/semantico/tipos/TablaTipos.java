package com.compiladores.semantico.tipos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TablaTipos {

    private final List<EntradaTipo> entradas = new ArrayList<>();
    private final Map<String, EntradaTipo> porClave = new LinkedHashMap<>();
    private final Map<String, EntradaTipo> porNombreGlobal = new HashMap<>();
    private final Map<String, String> padresPendientes = new HashMap<>();

    public TablaTipos() {
        for (TipoBase base : TipoBase.values()) {
            if (base.isPrimitivo()) {
                int tam = (base == TipoBase.VACIO) ? 0 : 1;
                agregarEntrada(base.name(), null, null, null, null, null, "GLOBAL", tam);
            }
        }
    }

    public int registrarClase(String nombre, String nombrePadre, String ambito) {
        EntradaTipo existente = buscarPorNombreYAmbito(nombre, ambito);
        if (existente != null) return existente.getId();

        EntradaTipo entrada = agregarEntrada(nombre, null, null, null, null, null, ambito, 1);
        if (nombrePadre != null && !nombrePadre.isBlank()) {
            padresPendientes.put(nombre, nombrePadre);
        }
        return entrada.getId();
    }

    public int registrarEstructura(String nombre, String ambito) {
        EntradaTipo existente = buscarPorNombreYAmbito(nombre, ambito);
        if (existente != null) return existente.getId();

        return agregarEntrada(nombre, null, null, null, null, null, ambito, 1).getId();
    }

    public int registrarArreglo(Tipo tipoElementoBase, List<Integer> tamaniosDimensiones, String ambito) {
        int baseId = obtenerIdDeTipo(new Tipo(tipoElementoBase.getBase(), tipoElementoBase.getNombreTipo(), 0), ambito);
        EntradaTipo baseEntrada = buscarPorId(baseId);
        String nombreRaiz = (baseEntrada != null) ? baseEntrada.getNombre() : tipoElementoBase.toString();
        int tamBase = (baseEntrada != null && baseEntrada.getTamanio() > 0) ? baseEntrada.getTamanio() : 1;

        boolean dimensionesFijas = tamaniosDimensiones != null && !tamaniosDimensiones.isEmpty()
                && tamaniosDimensiones.stream().allMatch(t -> t != null && t > 0);

        if (dimensionesFijas) {
            // Arreglos con tamaño literal fijo: anida desde la dimensión interna a la externa
            // Ej. ENTERO[3] -> dim=1, min=0, max=2, tam=3
            // Ej. ENTERO[2][2] -> primero ENTERO[2] (tam=2), luego ENTERO[2][2] (tipoBase=id(ENTERO[2]), dim=2, min=0, max=1, tam=4)
            int actualBaseId = baseId;
            int tamActual = tamBase;
            StringBuilder sufijo = new StringBuilder();
            int totalDims = tamaniosDimensiones.size();

            for (int i = totalDims - 1; i >= 0; i--) {
                int tamDim = tamaniosDimensiones.get(i);
                sufijo.insert(0, "[" + tamDim + "]");
                int dimNivel = totalDims - i;
                String nombreArr = nombreRaiz + sufijo;
                tamActual = tamDim * tamActual;

                EntradaTipo existente = buscarPorNombreYAmbito(nombreArr, ambito);
                if (existente != null) {
                    actualBaseId = existente.getId();
                } else {
                    EntradaTipo nueva = agregarEntrada(
                            nombreArr, actualBaseId, null, dimNivel, 0, tamDim - 1, ambito, tamActual);
                    actualBaseId = nueva.getId();
                }
            }
            return actualBaseId;
        }

        // Arreglo dinámico sin tamaño fijo en la declaración (ej. int[] en Zetariano o [] entero en Y?)
        int dims = Math.max(1, tipoElementoBase.getDimensiones());
        String nombreDinamico = nombreRaiz + "[]".repeat(dims);
        EntradaTipo existente = buscarPorNombreYAmbito(nombreDinamico, ambito);
        if (existente != null) return existente.getId();

        return agregarEntrada(nombreDinamico, baseId, null, dims, null, null, ambito, 1).getId();
    }

    public int obtenerIdDeTipo(Tipo tipo, String ambito) {
        if (tipo == null) return -1;

        if (tipo.getDimensiones() > 0) {
            return registrarArreglo(tipo, Collections.emptyList(), ambito);
        }

        String nombre = (tipo.getNombreTipo() != null) ? tipo.getNombreTipo() : tipo.getBase().name();
        EntradaTipo enAmbito = buscarPorNombreYAmbito(nombre, ambito);
        if (enAmbito != null) return enAmbito.getId();

        EntradaTipo global = porNombreGlobal.get(nombre);
        if (global != null) return global.getId();

        for (EntradaTipo e : entradas) {
            if (e.getNombre().equals(nombre)) return e.getId();
        }
        return -1;
    }

    public void resolverPadres() {
        for (Map.Entry<String, String> entry : padresPendientes.entrySet()) {
            EntradaTipo hija = porNombreGlobal.get(entry.getKey());
            EntradaTipo padre = porNombreGlobal.get(entry.getValue());
            if (hija != null && padre != null) {
                hija.setPadreId(padre.getId());
            }
        }
    }

    public EntradaTipo buscarPorId(int id) {
        return (id >= 0 && id < entradas.size()) ? entradas.get(id) : null;
    }

    public EntradaTipo buscarPorNombre(String nombre) {
        EntradaTipo g = porNombreGlobal.get(nombre);
        if (g != null) return g;
        for (EntradaTipo e : entradas) {
            if (e.getNombre().equals(nombre)) return e;
        }
        return null;
    }

    public List<EntradaTipo> obtenerTodas() {
        return Collections.unmodifiableList(entradas);
    }

    private EntradaTipo buscarPorNombreYAmbito(String nombre, String ambito) {
        String amb = (ambito != null) ? ambito : "GLOBAL";
        return porClave.get(amb + "::" + nombre);
    }

    private EntradaTipo agregarEntrada(String nombre, Integer tipoBaseId, Integer padreId,
                                       Integer dimension, Integer minimo, Integer maximo, String ambito, int tamanio) {
        String amb = (ambito != null) ? ambito : "GLOBAL";
        int id = entradas.size();
        EntradaTipo entrada = new EntradaTipo(id, nombre, tipoBaseId, padreId, dimension, minimo, maximo, amb, tamanio);
        entradas.add(entrada);
        porClave.put(amb + "::" + nombre, entrada);
        if ("GLOBAL".equals(amb)) {
            porNombreGlobal.putIfAbsent(nombre, entrada);
        }
        return entrada;
    }
}
