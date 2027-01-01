package com.compiladores.riscv.base;

import com.compiladores.c3d.base.AnalizadorPilaC3D;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
public class MarcoRiscV {

    private final String nombre;
    private final Simbolo simboloFuncion;
    private final boolean esMain;
    private final boolean esMetodoOConstructor;
    private final String etiquetaSalida;

    private final List<Integer> offsetsParametros = new ArrayList<>();
    private final Map<Simbolo, Integer> offsetsVariables = new HashMap<>();
    private final Map<Integer, Integer> offsetsTemporales = new HashMap<>();

    private int siguienteOffset = -8;
    private int tamanoMarco = 16;

    public MarcoRiscV(AnalizadorPilaC3D.BloqueFuncion bloque, TablaSimbolos tabla) {
        this.nombre = bloque.nombre();
        this.simboloFuncion = bloque.simbolo();
        this.esMain = "main".equals(bloque.nombre());
        this.esMetodoOConstructor = !esMain && (
                (simboloFuncion != null && (simboloFuncion.getCategoria() == CategoriaSimbolo.METODO
                        || simboloFuncion.getCategoria() == CategoriaSimbolo.CONSTRUCTOR))
                || usaThis(bloque.cuartetas()));
        this.etiquetaSalida = esMain ? "FIN_MAIN" : ("RET_" + nombre);

        // 1. Puntero this
        if (esMetodoOConstructor) {
            offsetsParametros.add(reservarSlot());
        }

        // 2. Parámetros en orden de declaración
        if (!esMain && simboloFuncion != null && tabla != null) {
            Ambito amb = AnalizadorPilaC3D.buscarAmbitoFuncion(simboloFuncion, tabla);
            if (amb != null) {
                for (Simbolo s : amb.getSimbolos().values()) {
                    if (s.getCategoria() == CategoriaSimbolo.PARAMETRO) {
                        int off = asignarVariable(s);
                        offsetsParametros.add(off);
                    }
                }
            }
        }

        // 3. Variables locales y temporales usados en el cuerpo
        for (Cuarteta c : bloque.cuartetas()) {
            registrarOperando(c.arg1());
            registrarOperando(c.arg2());
            registrarOperando(c.resultado());
        }
        int bytesUsados = -siguienteOffset;
        this.tamanoMarco = ((bytesUsados + 15) / 16) * 16;
    }

    public int offsetThis() {
        return -8;
    }

    public int offsetVariable(Simbolo simbolo) {
        if (simbolo == null) return -8;
        Integer off = offsetsVariables.get(simbolo);
        return (off != null) ? off : asignarVariable(simbolo);
    }

    public int offsetTemporal(int numeroTemporal) {
        Integer off = offsetsTemporales.get(numeroTemporal);
        return (off != null) ? off : asignarTemporal(numeroTemporal);
    }

    private void registrarOperando(Operando op) {
        if (op == null) return;
        if (op.getCategoria() == Operando.Categoria.VARIABLE) {
            asignarVariable(op.getSimbolo());
        } else if (op.getCategoria() == Operando.Categoria.TEMPORAL) {
            asignarTemporal(op.getNumeroTemporal());
        }
    }

    private int asignarVariable(Simbolo simbolo) {
        if (simbolo == null) return reservarSlot();
        Integer existente = offsetsVariables.get(simbolo);
        if (existente != null) return existente;
        int off = reservarSlot();
        offsetsVariables.put(simbolo, off);
        return off;
    }

    private int asignarTemporal(int numero) {
        Integer existente = offsetsTemporales.get(numero);
        if (existente != null) return existente;
        int off = reservarSlot();
        offsetsTemporales.put(numero, off);
        return off;
    }

    private int reservarSlot() {
        int off = siguienteOffset;
        siguienteOffset -= 4;
        return off;
    }

    private static boolean usaThis(List<Cuarteta> cuartetas) {
        for (Cuarteta c : cuartetas) {
            if (esThis(c.arg1()) || esThis(c.arg2()) || esThis(c.resultado())) return true;
        }
        return false;
    }

    private static boolean esThis(Operando op) {
        return op != null && op.getCategoria() == Operando.Categoria.REFERENCIA && "this".equals(op.getTexto());
    }
}
