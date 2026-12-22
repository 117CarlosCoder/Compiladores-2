package com.compiladores.servicio;

import com.compiladores.ast.ProyectoAST;
import com.compiladores.semantico.analizador.AnalizadorSemantico;
import com.compiladores.semantico.constructor.ConstructorTablaSimbolos;
import com.compiladores.semantico.tabla.AsignadorPosiciones;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.servicio.modelo.ErrorCompilacion;
import com.compiladores.servicio.modelo.ResultadoCompilacion;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Compilador {

    private final CargadorProyecto cargador = new CargadorProyecto();

    public ResultadoCompilacion compilar(String codigo, Lenguaje lenguaje, String nombreArchivo, File carpetaArchivo, File carpetaRaiz) {
        List<ErrorCompilacion> errores = new ArrayList<>();
        StringBuilder consola = new StringBuilder();

        consola.append("Iniciando compilación: ").append(nombreArchivo).append(" (").append(lenguaje).append(")\n\n");

        CargadorProyecto.ResultadoCarga carga = cargador.cargar(codigo, lenguaje, nombreArchivo, carpetaArchivo, carpetaRaiz, errores);
        ProyectoAST proyecto = carga.proyecto();

        if (errores.isEmpty() && proyecto != null) {
            consola.append("[OK] Análisis léxico y sintáctico correcto (").append(carga.totalTokens()).append(" tokens)\n");
            for (String archivoImportado : proyecto.getProgramasImportados().keySet()) {
                consola.append("[OK] Import cargado: ").append(archivoImportado).append("\n");
            }
            consola.append("[OK] ProyectoAST construido (1 principal, ").append(proyecto.getProgramasImportados().size()).append(" importado(s))\n");

            TablaSimbolos tabla = new ConstructorTablaSimbolos().construir(proyecto, errores);
            new AsignadorPosiciones().asignar(tabla);
            String traza = new AnalizadorSemantico().analizar(proyecto, tabla, errores);
            List<Simbolo> simbolos = tabla.obtenerTodosLosSimbolos();
            consola.append("[OK] Tabla de símbolos construida (").append(simbolos.size()).append(" símbolo(s))\n");

            if (errores.isEmpty()) {
                consola.append("\n[FIN] Compilación finalizada sin errores.");
                return new ResultadoCompilacion(true, consola.toString(), errores, simbolos, "Compilación exitosa — " + simbolos.size() + " símbolo(s)", traza);
            }

            consola.append("\n[ERROR] Se detectaron ").append(errores.size()).append(" error(es) semántico(s):\n");
            for (ErrorCompilacion err : errores) consola.append("  ").append(err).append("\n");
            return new ResultadoCompilacion(false, consola.toString(), errores, simbolos, "Errores semánticos (" + errores.size() + ")", traza);
        } else {
            consola.append("[ERROR] Se detectaron ").append(errores.size()).append(" error(es):\n");
            for (ErrorCompilacion err : errores) consola.append("  ").append(err).append("\n");
            return new ResultadoCompilacion(false, consola.toString(), errores, Collections.emptyList(), "Errores detectados (" + errores.size() + ")", "");
        }
    }
}
