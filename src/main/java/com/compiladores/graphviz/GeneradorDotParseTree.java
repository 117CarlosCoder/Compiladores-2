package com.compiladores.graphviz;

import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.Map;

public final class GeneradorDotParseTree {

    private static final String COLOR_PROYECTO = "#DBEAFE";
    private static final String COLOR_PRINCIPAL = "#FEF3C7";
    private static final String COLOR_MODULO_Y = "#E0F2FE";
    private static final String COLOR_MODULO_Z = "#FFEDD5";
    private static final String COLOR_REGLA = "#F1F5F9";
    private static final String COLOR_TOKEN = "#DCFCE7";

    private GeneradorDotParseTree() {
    }

    public static String generar(ParseTree arbol, String titulo) {
        if (arbol == null) return "";
        EscritorDot dot = new EscritorDot(titulo != null ? titulo : "ParseTree");
        recorrer(dot, arbol);
        return dot.cerrar();
    }

    public static String generarProyecto(DatosGrafoAst datos) {
        if (datos == null || datos.getArbolesSintacticos().isEmpty()) return "";
        String principal = datos.getProyecto() != null ? datos.getProyecto().getArchivoPrincipal() : null;

        EscritorDot dot = new EscritorDot("ProyectoParseTree");
        int raiz = dot.nodo("Proyecto Completo\n(ParseTree)", "folder", COLOR_PROYECTO);

        for (Map.Entry<String, ParseTree> entry : datos.getArbolesSintacticos().entrySet()) {
            String archivo = entry.getKey();
            ParseTree arbol = entry.getValue();
            if (arbol == null) continue;

            boolean esPrincipal = archivo.equals(principal);
            String color = esPrincipal ? COLOR_PRINCIPAL : (archivo.endsWith(".y") ? COLOR_MODULO_Y : COLOR_MODULO_Z);
            int idMod = dot.nodo(archivo, "component", color);
            dot.arista(raiz, idMod, esPrincipal ? "principal" : "import");
            dot.arista(idMod, recorrer(dot, arbol));
        }
        return dot.cerrar();
    }

    private static int recorrer(EscritorDot dot, ParseTree nodo) {
        int id;
        if (nodo instanceof TerminalNode terminal) {
            Token tok = terminal.getSymbol();
            String texto = terminal.getText();
            if ("\n".equals(texto) || "\r\n".equals(texto)) texto = "\\n";
            String etiqueta = (tok != null && tok.getLine() > 0)
                    ? texto + "\n(L" + tok.getLine() + ":" + tok.getCharPositionInLine() + ")"
                    : texto;
            id = dot.nodoCaja(etiqueta, COLOR_TOKEN);
        } else {
            String nombreRegla = nodo.getClass().getSimpleName().replace("Context", "");
            id = dot.nodoOvalo(nombreRegla, COLOR_REGLA);
        }

        for (int i = 0; i < nodo.getChildCount(); i++) {
            dot.arista(id, recorrer(dot, nodo.getChild(i)));
        }
        return id;
    }
}
