package com.compiladores.servicio.modelo;

import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.EntradaTipo;

import java.util.List;

public record ResultadoCompilacion(
        boolean exito,
        String salidaConsola,
        List<ErrorCompilacion> errores,
        List<Simbolo> simbolos,
        List<EntradaTipo> tipos,
        String resumenEstado,
        String trazaSemantica
) {
}
