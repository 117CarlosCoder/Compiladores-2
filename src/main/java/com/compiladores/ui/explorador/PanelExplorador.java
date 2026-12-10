package com.compiladores.ui.explorador;

import com.compiladores.ui.util.FabricaComponentes;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.function.Consumer;

public class PanelExplorador extends JPanel {

    private final DefaultTreeModel modelo;
    private final JTree arbol;

    public PanelExplorador(Consumer<File> alSeleccionarArchivo) {
        super(new BorderLayout());

        JLabel titulo = new JLabel("EXPLORADOR");
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        titulo.setEnabled(false);
        titulo.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        add(titulo, BorderLayout.NORTH);

        modelo = new DefaultTreeModel(new DefaultMutableTreeNode("(Sin carpeta abierta)"));
        arbol = new JTree(modelo);
        arbol.setShowsRootHandles(true);
        arbol.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        arbol.setCellRenderer(new RendererArchivo());

        arbol.addTreeSelectionListener(e -> {
            Object ultimo = arbol.getLastSelectedPathComponent();
            if (ultimo instanceof DefaultMutableTreeNode nodo && nodo.getUserObject() instanceof NodoArchivo na) {
                if (na.archivo.isFile() && alSeleccionarArchivo != null) {
                    alSeleccionarArchivo.accept(na.archivo);
                }
            }
        });

        add(FabricaComponentes.scrollLimpio(arbol), BorderLayout.CENTER);
    }

    public void cargarCarpeta(File carpeta) {
        if (carpeta == null || !carpeta.exists() || !carpeta.isDirectory()) return;
        DefaultMutableTreeNode raiz = new DefaultMutableTreeNode(new NodoArchivo(carpeta));
        agregarHijos(raiz, carpeta, 0);
        modelo.setRoot(raiz);
        arbol.expandRow(0);
    }

    private void agregarHijos(DefaultMutableTreeNode padre, File dir, int nivel) {
        if (nivel > 5) return;
        File[] hijos = dir.listFiles();
        if (hijos == null) return;

        Arrays.sort(hijos, Comparator.<File, Boolean>comparing(f -> !f.isDirectory())
                .thenComparing(f -> f.getName().toLowerCase()));

        for (File f : hijos) {
            if (f.isHidden() || f.getName().startsWith(".")) continue;
            DefaultMutableTreeNode nodo = new DefaultMutableTreeNode(new NodoArchivo(f));
            if (f.isDirectory()) agregarHijos(nodo, f, nivel + 1);
            padre.add(nodo);
        }
    }

    private record NodoArchivo(File archivo) {
        @Override
        public String toString() {
            return archivo.getName();
        }
    }
}
