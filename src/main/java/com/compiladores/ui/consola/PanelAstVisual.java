package com.compiladores.ui.consola;

import com.compiladores.graphviz.DatosGrafoAst;
import com.compiladores.graphviz.GeneradorDotAst;
import com.compiladores.graphviz.GeneradorDotParseTree;
import com.compiladores.graphviz.RenderizadorGraphviz;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import lombok.Getter;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

public class PanelAstVisual extends JPanel {

    private static final String VISTA_AST = "AST Unificado";
    private static final String VISTA_PARSE = "ParseTree (Léxico)";
    private static final String ALCANCE_PROYECTO = "Proyecto completo";

    private final JComboBox<String> selectorVista;
    private final JComboBox<String> selectorArchivo;
    private final JButton btnOrientacion;
    private final JLabel lblZoom;
    private final PanelImagenZoom panelImagen;
    private final JTextArea areaDot;

    private DatosGrafoAst datosActuales;
    @Getter
    private String dotActual = "";
    private boolean horizontal = false;
    private boolean actualizandoCombos = false;
    private boolean renderPendiente = false;
    private SwingWorker<BufferedImage, Void> tareaRender;

    public PanelAstVisual(Runnable alExportarDot, Runnable alExportarSvg) {
        super(new BorderLayout());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        selectorVista = new JComboBox<>(new String[]{VISTA_AST, VISTA_PARSE});
        selectorVista.setFont(TemaUi.FUENTE_UI);
        selectorVista.putClientProperty(FlatClientProperties.STYLE_CLASS, "selector");
        selectorVista.addActionListener(e -> regenerarSiListo());

        selectorArchivo = new JComboBox<>(new String[]{ALCANCE_PROYECTO});
        selectorArchivo.setFont(TemaUi.FUENTE_UI);
        selectorArchivo.putClientProperty(FlatClientProperties.STYLE_CLASS, "selector");
        selectorArchivo.addActionListener(e -> regenerarSiListo());

        btnOrientacion = FabricaComponentes.botonSecundario("Vertical", Feather.ARROW_DOWN, this::alternarOrientacion);
        btnOrientacion.setToolTipText("Cambiar orientación del árbol (Vertical / Horizontal)");

        lblZoom = new JLabel("100%");
        lblZoom.setFont(TemaUi.FUENTE_UI);
        lblZoom.setEnabled(false);

        panelImagen = new PanelImagenZoom();
        panelImagen.setAlCambiarZoom(pct -> lblZoom.setText(pct + "%"));

        barra.add(selectorVista);
        barra.add(selectorArchivo);
        barra.add(btnOrientacion);
        barra.add(FabricaComponentes.botonIcono("Alejar", Feather.ZOOM_OUT, panelImagen::alejar));
        barra.add(lblZoom);
        barra.add(FabricaComponentes.botonIcono("Acercar", Feather.ZOOM_IN, panelImagen::acercar));
        barra.add(FabricaComponentes.botonSecundario("Ajustar", Feather.MAXIMIZE_2, panelImagen::ajustarALaVentana));
        barra.add(FabricaComponentes.botonSecundario("Exportar .dot", Feather.DOWNLOAD, alExportarDot));
        barra.add(FabricaComponentes.botonSecundario("Exportar .svg", Feather.IMAGE, alExportarSvg));

        JTabbedPane subPestanas = new JTabbedPane();
        subPestanas.setFont(TemaUi.FUENTE_UI);

        areaDot = FabricaComponentes.areaSoloLectura();
        areaDot.setText("// Compila un archivo para generar el código Graphviz (.dot).");

        subPestanas.addTab("Gráfico Visual", FabricaComponentes.icono(Feather.GIT_BRANCH), panelImagen);
        subPestanas.addTab("Código DOT", FabricaComponentes.icono(Feather.FILE_TEXT), FabricaComponentes.scrollLimpio(areaDot));

        add(barra, BorderLayout.NORTH);
        add(subPestanas, BorderLayout.CENTER);

        // Renderizado perezoso: solo ejecuta Graphviz cuando el usuario abre esta pestaña
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing() && renderPendiente) {
                lanzarRenderEnSegundoPlano(dotActual);
            }
        });
    }

    public void mostrarDatos(DatosGrafoAst datos) {
        this.datosActuales = datos;
        cancelarRenderActivo();

        actualizandoCombos = true;
        try {
            selectorArchivo.removeAllItems();
            if (datos == null || datos.obtenerNombresArchivos().isEmpty()) {
                selectorArchivo.addItem(ALCANCE_PROYECTO);
                limpiarVista("Compila un archivo para visualizar el árbol AST.");
                return;
            }
            selectorArchivo.addItem(ALCANCE_PROYECTO);
            List<String> archivos = datos.obtenerNombresArchivos();
            for (String arch : archivos) selectorArchivo.addItem(arch);
            selectorArchivo.setSelectedIndex(archivos.size() > 1 ? 1 : 0);
        } finally {
            actualizandoCombos = false;
        }
        regenerarVista();
    }

    public String getSvgActual() {
        return (dotActual != null && !dotActual.isBlank()) ? RenderizadorGraphviz.renderizarSvg(dotActual) : "";
    }

    public void limpiar() {
        this.datosActuales = null;
        cancelarRenderActivo();
        actualizandoCombos = true;
        try {
            selectorArchivo.removeAllItems();
            selectorArchivo.addItem(ALCANCE_PROYECTO);
        } finally {
            actualizandoCombos = false;
        }
        limpiarVista("Compila un archivo para visualizar el árbol AST.");
    }

    private void alternarOrientacion() {
        horizontal = !horizontal;
        btnOrientacion.setText(horizontal ? "Horizontal" : "Vertical");
        btnOrientacion.setIcon(FabricaComponentes.icono(horizontal ? Feather.ARROW_RIGHT : Feather.ARROW_DOWN));
        regenerarSiListo();
    }

    private void regenerarSiListo() {
        if (!actualizandoCombos && datosActuales != null) regenerarVista();
    }

    private void regenerarVista() {
        if (datosActuales == null) return;
        cancelarRenderActivo();

        String vista = (String) selectorVista.getSelectedItem();
        String archivoSel = (String) selectorArchivo.getSelectedItem();
        String dot = generarDotSegunSeleccion(vista, archivoSel);
        if (horizontal && !dot.isBlank()) {
            dot = dot.replaceFirst("rankdir=TB;", "rankdir=LR;");
        }

        this.dotActual = dot;
        areaDot.setText(dot);
        areaDot.setCaretPosition(0);

        if (dot.isBlank()) {
            renderPendiente = false;
            panelImagen.setImagen(null);
            panelImagen.setMensajeEstado("No hay nodos para graficar en la selección actual.");
            return;
        }

        panelImagen.setImagen(null);
        if (!isShowing()) {
            renderPendiente = true;
            panelImagen.setMensajeEstado("Abre esta pestaña para renderizar el grafo con Graphviz.");
            return;
        }
        lanzarRenderEnSegundoPlano(dot);
    }

    private void lanzarRenderEnSegundoPlano(String dot) {
        renderPendiente = false;
        if (dot == null || dot.isBlank()) return;
        cancelarRenderActivo();
        panelImagen.setMensajeEstado("Renderizando grafo con Graphviz...");

        tareaRender = new SwingWorker<>() {
            @Override
            protected BufferedImage doInBackground() {
                return RenderizadorGraphviz.renderizarImagen(dot);
            }

            @Override
            protected void done() {
                if (isCancelled()) return;
                try {
                    BufferedImage img = get();
                    if (img != null) panelImagen.setImagen(img);
                    else panelImagen.setMensajeEstado("No se pudo generar la imagen del grafo.");
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    panelImagen.setMensajeEstado("Error al renderizar Graphviz: " + causa.getMessage());
                }
            }
        };
        tareaRender.execute();
    }

    private String generarDotSegunSeleccion(String vista, String archivoSel) {
        if (VISTA_PARSE.equals(vista)) {
            if (ALCANCE_PROYECTO.equals(archivoSel)) {
                return GeneradorDotParseTree.generarProyecto(datosActuales);
            }
            return GeneradorDotParseTree.generar(datosActuales.obtenerParseTree(archivoSel), archivoSel);
        }
        if (ALCANCE_PROYECTO.equals(archivoSel)) {
            return GeneradorDotAst.generarProyecto(datosActuales.getProyecto());
        }
        return GeneradorDotAst.generarPrograma(datosActuales.obtenerPrograma(archivoSel), archivoSel);
    }

    private void limpiarVista(String mensaje) {
        this.renderPendiente = false;
        this.dotActual = "";
        areaDot.setText("");
        panelImagen.setImagen(null);
        panelImagen.setMensajeEstado(mensaje);
    }

    private void cancelarRenderActivo() {
        if (tareaRender != null && !tareaRender.isDone()) tareaRender.cancel(true);
    }
}
