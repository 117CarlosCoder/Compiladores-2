package com.compiladores.servicio.modelo;

import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.graphviz.DatosGrafoAst;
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
        String trazaSemantica,
        List<Cuarteta> cuartetas,
        String codigoC3D,
        String codigoRiscV,
        DatosGrafoAst datosAst
) {
}
