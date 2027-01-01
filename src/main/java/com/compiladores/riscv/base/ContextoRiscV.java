package com.compiladores.riscv.base;

import com.compiladores.c3d.base.AnalizadorPilaC3D;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.Tipo;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Getter
public class ContextoRiscV {

    private final TablaSimbolos tabla;
    private final Map<String, MarcoRiscV> marcos;
    private final List<String> clasesConHerencia;
    private final Map<String, Map<Integer, String>> overridesPorMetodo;

    private final StringBuilder codigoText = new StringBuilder();
    private final List<String> funcionesUsadas = new ArrayList<>();
    private final DatosRiscV datos = new DatosRiscV();
    private final MemoriaRiscV memoria;

    private int siguienteEtiqueta;

    public ContextoRiscV(TablaSimbolos tabla, AnalizadorPilaC3D.AnalisisPrograma analisis, Map<String, MarcoRiscV> marcos) {
        this.tabla = tabla;
        this.marcos = marcos;
        this.clasesConHerencia = analisis.clasesConHerencia();
        this.overridesPorMetodo = analisis.overridesPorMetodo();
        this.siguienteEtiqueta = analisis.maxEtiquetaExistente() + 1;
        this.memoria = new MemoriaRiscV(this, datos);
    }

    public boolean esClaseConHerencia(String nombreClase) {
        return nombreClase != null && clasesConHerencia.contains(nombreClase);
    }

    public String nuevaEtiqueta() {
        return "L" + (siguienteEtiqueta++);
    }

    public void llamarFuncionInterna(String nombreFuncion) {
        if (!funcionesUsadas.contains(nombreFuncion)) {
            funcionesUsadas.add(nombreFuncion);
        }
        emitir("jal ra, " + nombreFuncion);
    }

    public void emitir(String instruccion) {
        codigoText.append("    ").append(instruccion).append("\n");
    }

    public void emitirEtiqueta(String etiqueta) {
        codigoText.append(etiqueta).append(":\n");
    }

    public void emitirComentario(String comentario) {
        codigoText.append("    # ").append(comentario).append("\n");
    }

    public void emitirLineaVacia() {
        codigoText.append("\n");
    }

    public static boolean esTipoDecimal(Operando op) {
        return op != null && esTipoDecimal(op.getTipo());
    }

    public static boolean esTipoDecimal(Tipo tipo) {
        return tipo != null && tipo.esDecimal();
    }

    public static boolean esTipoEntero(Operando op) {
        return op != null && op.getTipo() != null && op.getTipo().esEntero();
    }

    public static boolean esTipoCadena(Operando op) {
        return op != null && op.getTipo() != null && op.getTipo().esCadena();
    }
}
