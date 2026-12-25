package com.compiladores.ui.explorador;

import com.compiladores.ui.util.FabricaComponentes;
import lombok.Getter;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.function.Consumer;

public class PanelExplorador extends JPanel {

    private final DefaultTreeModel modelo;
    private final JTree arbol;
    @Getter
    private File carpetaRaiz;
    private Runnable alMinimizar;

    public PanelExplorador(Consumer<File> alSeleccionarArchivo, MenuContextualExplorador.AccionesExplorador acciones) {
        super(new BorderLayout());

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 6));

        JLabel titulo = new JLabel("Explorador");
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        titulo.setEnabled(false);

        JPanel botonesMini = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        botonesMini.setOpaque(false);
        botonesMini.add(FabricaComponentes.botonIcono("Nuevo archivo", Feather.FILE_PLUS, acciones.alNuevoArchivo()));
        botonesMini.add(FabricaComponentes.botonIcono("Nueva carpeta", Feather.FOLDER_PLUS, acciones.alNuevaCarpeta()));
        botonesMini.add(FabricaComponentes.botonIcono("Recargar carpeta", Feather.REFRESH_CW, this::recargar));
        botonesMini.add(FabricaComponentes.botonIcono("Minimizar explorador (Ctrl+B)", Feather.CHEVRONS_LEFT, () -> {
            if (alMinimizar != null) alMinimizar.run();
        }));

        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(botonesMini, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        modelo = new DefaultTreeModel(new DefaultMutableTreeNode("(Sin carpeta abierta)"));
        arbol = new JTree(modelo);
        arbol.setShowsRootHandles(true);
        arbol.setBorder(BorderFactory.createEmptyBorder(4, 0, 6, 0));
        arbol.setCellRenderer(new RendererArchivo());

        arbol.addTreeSelectionListener(e -> {
            File f = getArchivoSeleccionado();
            if (f != null && f.isFile() && alSeleccionarArchivo != null) {
                alSeleccionarArchivo.accept(f);
            }
        });

        arbol.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                mostrarMenuSiPopup(e);
                if (SwingUtilities.isLeftMouseButton(e) && !e.isPopupTrigger()) {
                    TreePath path = arbol.getPathForLocation(e.getX(), e.getY());
                    if (path != null && path.equals(arbol.getSelectionPath())) {
                        File f = extraerArchivo(path.getLastPathComponent());
                        if (f != null && f.isFile() && alSeleccionarArchivo != null) {
                            alSeleccionarArchivo.accept(f);
                        }
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) { mostrarMenuSiPopup(e); }

            private void mostrarMenuSiPopup(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                TreePath path = arbol.getPathForLocation(e.getX(), e.getY());
                if (path != null) {
                    arbol.setSelectionPath(path);
                } else {
                    arbol.clearSelection();
                }
                boolean haySeleccion = getArchivoSeleccionado() != null;
                new MenuContextualExplorador(acciones, haySeleccion).show(arbol, e.getX(), e.getY());
            }
        });

        add(FabricaComponentes.scrollLimpio(arbol), BorderLayout.CENTER);
    }

    public void setAlMinimizar(Runnable alMinimizar) {
        this.alMinimizar = alMinimizar;
    }

    public void cargarCarpeta(File carpeta) {
        if (carpeta == null || !carpeta.exists() || !carpeta.isDirectory()) return;
        this.carpetaRaiz = carpeta;
        DefaultMutableTreeNode raiz = new DefaultMutableTreeNode(new NodoArchivo(carpeta));
        agregarHijos(raiz, carpeta, 0);
        modelo.setRoot(raiz);
        arbol.expandRow(0);
    }

    public void recargar() {
        if (carpetaRaiz != null) cargarCarpeta(carpetaRaiz);
    }

    public File getArchivoSeleccionado() {
        return extraerArchivo(arbol.getLastSelectedPathComponent());
    }

    private File extraerArchivo(Object componente) {
        if (componente instanceof DefaultMutableTreeNode nodo && nodo.getUserObject() instanceof NodoArchivo(File archivo)) {
            return archivo;
        }
        return null;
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
