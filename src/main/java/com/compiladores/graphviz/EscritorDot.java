package com.compiladores.graphviz;

public class EscritorDot {

    private final StringBuilder sb = new StringBuilder();
    private int siguienteId = 0;

    public EscritorDot(String titulo) {
        sb.append("digraph \"").append(escapar(titulo != null ? titulo : "AST")).append("\" {\n");
        sb.append("    rankdir=TB;\n");
        sb.append("    node [shape=box, style=\"rounded,filled\", fontname=\"SansSerif\", fontsize=11, color=\"#CBD5E1\", fontcolor=\"#1E293B\"];\n");
        sb.append("    edge [color=\"#64748B\", arrowhead=vee, arrowsize=0.75, fontname=\"SansSerif\", fontsize=9, fontcolor=\"#475569\"];\n\n");
    }

    public int nodo(String etiqueta, String forma, String colorFondo) {
        int id = siguienteId++;
        sb.append("    n").append(id)
                .append(" [label=\"").append(escapar(etiqueta)).append("\"")
                .append(", shape=").append(forma)
                .append(", fillcolor=\"").append(colorFondo).append("\"];\n");
        return id;
    }

    public int nodoCaja(String etiqueta, String colorFondo) {
        return nodo(etiqueta, "box", colorFondo);
    }

    public int nodoOvalo(String etiqueta, String colorFondo) {
        return nodo(etiqueta, "oval", colorFondo);
    }

    public void arista(int origen, int destino) {
        if (origen < 0 || destino < 0) return;
        sb.append("    n").append(origen).append(" -> n").append(destino).append(";\n");
    }

    public void arista(int origen, int destino, String etiqueta) {
        if (origen < 0 || destino < 0) return;
        sb.append("    n").append(origen).append(" -> n").append(destino)
                .append(" [label=\" ").append(escapar(etiqueta)).append("\"];\n");
    }

    public String cerrar() {
        sb.append("}\n");
        return sb.toString();
    }

    public static String escapar(String texto) {
        if (texto == null) return "";
        return texto.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}
