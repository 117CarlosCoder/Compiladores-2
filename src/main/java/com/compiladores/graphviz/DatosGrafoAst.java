package com.compiladores.graphviz;

import com.compiladores.ast.ProyectoAST;
import com.compiladores.ast.instrucciones.Programa;
import lombok.Getter;
import org.antlr.v4.runtime.tree.ParseTree;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public class DatosGrafoAst {

    private final ProyectoAST proyecto;
    private final Map<String, ParseTree> arbolesSintacticos;

    public DatosGrafoAst(ProyectoAST proyecto, Map<String, ParseTree> arbolesSintacticos) {
        this.proyecto = proyecto;
        this.arbolesSintacticos = (arbolesSintacticos != null)
                ? Collections.unmodifiableMap(new LinkedHashMap<>(arbolesSintacticos))
                : Collections.emptyMap();
    }

    public List<String> obtenerNombresArchivos() {
        List<String> nombres = new ArrayList<>();
        if (proyecto != null && proyecto.getArchivoPrincipal() != null) {
            nombres.add(proyecto.getArchivoPrincipal());
            nombres.addAll(proyecto.getProgramasImportados().keySet());
        } else {
            nombres.addAll(arbolesSintacticos.keySet());
        }
        return nombres;
    }

    public Programa obtenerPrograma(String nombreArchivo) {
        if (proyecto == null || nombreArchivo == null) return null;
        if (nombreArchivo.equals(proyecto.getArchivoPrincipal())) {
            return proyecto.getPrincipal();
        }
        return proyecto.getProgramasImportados().get(nombreArchivo);
    }

    public ParseTree obtenerParseTree(String nombreArchivo) {
        return (nombreArchivo != null) ? arbolesSintacticos.get(nombreArchivo) : null;
    }
}
