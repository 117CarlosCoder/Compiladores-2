package com.compiladores.semantico.analizador;

import com.compiladores.ast.NodoAST;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.JerarquiaTipos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TrazaSemantica {

    private final StringBuilder textoTraza = new StringBuilder();
    private int nivelSangria = 0;

    public void escribirTablaEnTraza(TablaSimbolos tabla) {
        textoTraza.append("TablaSimbolos (estado al iniciar Pasada 2)\n");
        textoTraza.append("│\n");
        textoTraza.append("├── ambitoGlobal  (árbol de Ambito)\n");
        escribirAmbitoEnTraza(tabla.getAmbitoGlobal(), "│     ");
        textoTraza.append("│\n");

        escribirMapaSimpleEnTraza("├── contadoresAmbitos = {", "│     ", tabla.getContadoresAmbitos());
        textoTraza.append("│\n");

        Map<NodoAST, Ambito> porNodo = tabla.getAmbitosPorNodo();
        if (porNodo.isEmpty()) {
            textoTraza.append("├── ambitosPorNodo = { }\n");
        } else {
            textoTraza.append("├── ambitosPorNodo = {\n");
            for (Map.Entry<NodoAST, Ambito> e : porNodo.entrySet()) {
                NodoAST n = e.getKey();
                textoTraza.append("│     ").append(n.getClass().getSimpleName())
                        .append("@L").append(n.getLinea())
                        .append(" -> Ambito(\"").append(e.getValue().getNombre()).append("\")\n");
            }
            textoTraza.append("│   }\n");
        }
        textoTraza.append("│\n");

        JerarquiaTipos jt = tabla.getJerarquiaTipos();
        textoTraza.append("└── jerarquiaTipos\n");
        escribirMapaAmbitosEnTraza("      ├── ambitosTipos = {", "      │     ", jt.getAmbitosTipos());
        escribirMapaSimpleEnTraza("      └── padresClase  = {", "            ", jt.getPadresClase());
        textoTraza.append("\n================================================================\n\n");
    }

    public void abrirSeccionEnTraza(String descripcion) {
        escribirLineaEnTraza("→ " + descripcion);
        nivelSangria++;
    }

    public void cerrarSeccionEnTraza() {
        if (nivelSangria > 0) nivelSangria--;
    }

    public void escribirPasoEnTraza(String descripcion) {
        escribirLineaEnTraza("• " + descripcion);
    }

    public void escribirErrorEnTraza(int linea, String mensaje) {
        escribirLineaEnTraza("[ERROR L" + linea + "] " + mensaje);
    }

    public String obtenerTextoTraza() {
        return textoTraza.toString();
    }

    private void escribirLineaEnTraza(String linea) {
        textoTraza.append("  ".repeat(nivelSangria)).append(linea).append('\n');
    }

    private void escribirAmbitoEnTraza(Ambito amb, String prefijo) {
        String padre = amb.getPadre() != null ? amb.getPadre().getNombre() : "null";
        textoTraza.append(prefijo).append("Ambito(\"").append(amb.getNombre()).append("\", padre = ").append(padre).append(")\n");

        if (amb.getSimbolos().isEmpty()) {
            textoTraza.append(prefijo).append("├── simbolos = { }\n");
        } else {
            textoTraza.append(prefijo).append("├── simbolos = {\n");
            for (Map.Entry<String, Simbolo> e : amb.getSimbolos().entrySet()) {
                Simbolo s = e.getValue();
                textoTraza.append(prefijo).append("│     \"").append(e.getKey()).append("\" -> Simbolo(")
                        .append(s.getNombre()).append(", ").append(s.getCategoria())
                        .append(", ").append(s.getTipo()).append(", L").append(s.getLinea()).append(")\n");
            }
            textoTraza.append(prefijo).append("│   }\n");
        }

        List<Ambito> hijos = new ArrayList<>(amb.getHijos());
        if (hijos.isEmpty()) {
            textoTraza.append(prefijo).append("└── hijos = []\n");
        } else {
            textoTraza.append(prefijo).append("└── hijos = [\n");
            for (Ambito hijo : hijos) {
                escribirAmbitoEnTraza(hijo, prefijo + "      ");
            }
            textoTraza.append(prefijo).append("    ]\n");
        }
    }

    private void escribirMapaSimpleEnTraza(String encabezado, String prefijo, Map<?, ?> mapa) {
        if (mapa.isEmpty()) {
            textoTraza.append(encabezado).append(" }\n");
            return;
        }
        textoTraza.append(encabezado).append('\n');
        for (Map.Entry<?, ?> e : mapa.entrySet()) {
            textoTraza.append(prefijo).append("\"").append(e.getKey()).append("\" -> ").append(e.getValue()).append('\n');
        }
        textoTraza.append(prefijo.substring(0, Math.max(0, prefijo.length() - 2))).append("}\n");
    }

    private void escribirMapaAmbitosEnTraza(String encabezado, String prefijo, Map<String, Ambito> mapa) {
        if (mapa.isEmpty()) {
            textoTraza.append(encabezado).append(" }\n");
            return;
        }
        textoTraza.append(encabezado).append('\n');
        for (Map.Entry<String, Ambito> e : mapa.entrySet()) {
            textoTraza.append(prefijo).append("\"").append(e.getKey()).append("\" -> Ambito(\"")
                    .append(e.getValue().getNombre()).append("\")\n");
        }
        textoTraza.append(prefijo.substring(0, Math.max(0, prefijo.length() - 2))).append("}\n");
    }
}
