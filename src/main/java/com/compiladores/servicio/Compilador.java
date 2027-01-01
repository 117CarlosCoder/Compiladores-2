package com.compiladores.servicio;

import com.compiladores.ast.ProyectoAST;
import com.compiladores.c3d.GeneradorC3D;
import com.compiladores.cuartetas.GeneradorCuartetas;
import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.graphviz.DatosGrafoAst;
import com.compiladores.riscv.GeneradorRiscV;
import com.compiladores.semantico.analizador.AnalizadorSemantico;
import com.compiladores.semantico.constructor.ConstructorTablaSimbolos;
import com.compiladores.semantico.tabla.AsignadorPosiciones;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.EntradaTipo;
import com.compiladores.servicio.modelo.ErrorCompilacion;
import com.compiladores.servicio.modelo.ResultadoCompilacion;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Compilador {

    private final CargadorProyecto cargador = new CargadorProyecto();

    public ResultadoCompilacion compilar(String codigo, Lenguaje lenguaje, String nombreArchivo, File carpetaArchivo, File carpetaRaiz) {
        List<ErrorCompilacion> errores = new ArrayList<>();
        StringBuilder consola = new StringBuilder();

        consola.append("Iniciando compilación: ").append(nombreArchivo).append(" (").append(lenguaje).append(")\n\n");

        CargadorProyecto.ResultadoCarga carga = cargador.cargar(codigo, lenguaje, nombreArchivo, carpetaArchivo, carpetaRaiz, errores);
        ProyectoAST proyecto = carga.proyecto();

        boolean sinErroresSintacticos = errores.stream().noneMatch(e ->
                ErrorCompilacion.TIPO_LEXICO.equals(e.tipo())
                || ErrorCompilacion.TIPO_SINTACTICO.equals(e.tipo())
                || ErrorCompilacion.TIPO_SISTEMA.equals(e.tipo()));

        if (sinErroresSintacticos && proyecto != null) {
            consola.append("[OK] Análisis léxico y sintáctico correcto (").append(carga.totalTokens()).append(" tokens)\n");
            for (String archivoImportado : proyecto.getProgramasImportados().keySet()) {
                consola.append("[OK] Import cargado: ").append(archivoImportado).append("\n");
            }
            consola.append("[OK] ProyectoAST construido (1 principal, ").append(proyecto.getProgramasImportados().size()).append(" importado(s))\n");

            TablaSimbolos tabla = new ConstructorTablaSimbolos().construir(proyecto, errores);
            new AsignadorPosiciones().asignar(tabla);
            String traza = new AnalizadorSemantico().analizar(proyecto, tabla, errores);
            List<Simbolo> simbolos = tabla.obtenerTodosLosSimbolos();
            List<EntradaTipo> tipos = tabla.getTablaTipos().obtenerTodas();
            consola.append("[OK] Tabla de tipos construida (").append(tipos.size()).append(" tipo(s))\n");
            consola.append("[OK] Tabla de símbolos construida (").append(simbolos.size()).append(" símbolo(s))\n");

            DatosGrafoAst datosAst = new DatosGrafoAst(proyecto, carga.arbolesSintacticos());

            if (errores.isEmpty()) {
                List<Cuarteta> cuartetas = new GeneradorCuartetas().generar(proyecto, tabla);
                String codigoC3D = new GeneradorC3D().generar(cuartetas, tabla);
                String codigoRiscV = new GeneradorRiscV().generar(cuartetas, tabla);
                consola.append("[OK] Cuartetas generadas (").append(cuartetas.size()).append(" cuarteta(s))\n");
                consola.append("[OK] Código C3D (C) generado (").append(codigoC3D.lines().count()).append(" líneas)\n");
                consola.append("[OK] Assembler RISC-V (.s) generado (").append(codigoRiscV.lines().count()).append(" líneas)\n");
                consola.append("\n[FIN] Compilación finalizada sin errores.");
                return new ResultadoCompilacion(true, consola.toString(), errores, simbolos, tipos,
                        "Compilación exitosa — " + simbolos.size() + " símbolo(s), " + cuartetas.size() + " cuarteta(s)",
                        traza, cuartetas, codigoC3D, codigoRiscV, datosAst);
            }

            ordenarErrores(errores, proyecto);
            consola.append("\n[ERROR] Se detectaron ").append(errores.size()).append(" error(es) semántico(s):\n");
            for (ErrorCompilacion err : errores) consola.append("  ").append(err).append("\n");
            return new ResultadoCompilacion(false, consola.toString(), errores, simbolos, tipos, "Errores semánticos (" + errores.size() + ")", traza, Collections.emptyList(), "", "", datosAst);
        } else {
            ordenarErrores(errores, proyecto);
            consola.append("[ERROR] Se detectaron ").append(errores.size()).append(" error(es):\n");
            for (ErrorCompilacion err : errores) consola.append("  ").append(err).append("\n");
            return new ResultadoCompilacion(false, consola.toString(), errores, Collections.emptyList(), Collections.emptyList(), "Errores detectados (" + errores.size() + ")", "", Collections.emptyList(), "", "", null);
        }
    }

    private void ordenarErrores(List<ErrorCompilacion> errores, ProyectoAST proyecto) {
        if (errores.size() <= 1) return;
        Map<String, Integer> ordenArchivos = new HashMap<>();
        int orden = 0;
        if (proyecto != null) {
            if (proyecto.getArchivoPrincipal() != null) {
                ordenArchivos.put(proyecto.getArchivoPrincipal(), orden++);
            }
            for (String imp : proyecto.getProgramasImportados().keySet()) {
                ordenArchivos.putIfAbsent(imp, orden++);
            }
        }
        errores.sort(Comparator
                .comparingInt((ErrorCompilacion e) -> ordenArchivos.getOrDefault(e.archivo(), Integer.MAX_VALUE))
                .thenComparing(e -> e.archivo() != null ? e.archivo() : "")
                .thenComparingInt(ErrorCompilacion::linea)
                .thenComparingInt(ErrorCompilacion::columna));
    }
}
