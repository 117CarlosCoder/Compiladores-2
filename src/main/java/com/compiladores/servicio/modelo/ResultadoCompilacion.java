package com.compiladores.servicio.modelo;

import com.compiladores.semantico.tabla.Simbolo;

import java.util.List;

public record ResultadoCompilacion(
        boolean exito,
        String salidaConsola,
        List<ErrorCompilacion> errores,
        List<Simbolo> simbolos,
        String resumenEstado,
        String trazaSemantica
) {
}
