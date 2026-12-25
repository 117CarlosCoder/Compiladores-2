package com.compiladores.ui;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import lombok.Getter;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class GestorPanelesUi {

    private final JPanel contenedor = new JPanel(new BorderLayout());
    private final JComponent panelExplorador;
    private final JComponent panelEditor;
    private final JComponent panelConsola;

    private final JPanel tiraExploradorMinimizado;
    private final JPanel barraEditorMinimizado;
    private final JPanel barraConsolaMinimizada;
    private final JPanel panelVacio;

    @Getter
    private JButton btnRestaurarExplorador;
    @Getter
    private JButton btnRestaurarEditor;
    @Getter
    private JButton btnRestaurarConsola;

    @Getter
    private boolean exploradorVisible = true;
    @Getter
    private boolean editorVisible = true;
    @Getter
    private boolean consolaVisible = true;

    private int ultimaPosHorizontal = 240;
    private int ultimaPosVertical = 440;

    private JSplitPane splitHorizontalActual;
    private JSplitPane splitVerticalActual;
    private LookAndFeel ultimoLaf = UIManager.getLookAndFeel();
    private Runnable alCambiarVisibilidad;

    public GestorPanelesUi(JComponent panelExplorador, JComponent panelEditor, JComponent panelConsola) {
        this.panelExplorador = panelExplorador;
        this.panelEditor = panelEditor;
        this.panelConsola = panelConsola;
        this.tiraExploradorMinimizado = construirTiraExplorador();
        this.barraEditorMinimizado = construirBarraHorizontal(
                "Editor de Código",
                Feather.CODE,
                Feather.CHEVRON_DOWN,
                "Desminimizar editor (Ctrl+E)",
                "border: 0,0,1,0,$Component.borderColor; background: $ToolBar.background",
                () -> setEditorVisible(true),
                true
        );
        this.barraConsolaMinimizada = construirBarraHorizontal(
                "Consola / Resultados",
                Feather.TERMINAL,
                Feather.CHEVRON_UP,
                "Desminimizar consola (Ctrl+J)",
                "border: 1,0,0,0,$Component.borderColor; background: $ToolBar.background",
                () -> setConsolaVisible(true),
                false
        );
        this.panelVacio = construirPanelVacio();
        reconstruirLayout();
    }

    public JComponent getContenedor() {
        return contenedor;
    }

    public void setAlCambiarVisibilidad(Runnable listener) {
        this.alCambiarVisibilidad = listener;
    }

    public void setExploradorVisible(boolean visible) {
        if (this.exploradorVisible == visible) return;
        guardarPosiciones();
        this.exploradorVisible = visible;
        reconstruirLayout();
    }

    public void setEditorVisible(boolean visible) {
        if (this.editorVisible == visible) return;
        guardarPosiciones();
        this.editorVisible = visible;
        reconstruirLayout();
    }

    public void setConsolaVisible(boolean visible) {
        if (this.consolaVisible == visible) return;
        guardarPosiciones();
        this.consolaVisible = visible;
        reconstruirLayout();
    }

    public void alternarExplorador() {
        setExploradorVisible(!exploradorVisible);
    }

    public void alternarEditor() {
        setEditorVisible(!editorVisible);
    }

    public void alternarConsola() {
        setConsolaVisible(!consolaVisible);
    }

    public void restaurarTodo() {
        if (exploradorVisible && editorVisible && consolaVisible) return;
        guardarPosiciones();
        exploradorVisible = true;
        editorVisible = true;
        consolaVisible = true;
        reconstruirLayout();
    }

    private void guardarPosiciones() {
        if (splitHorizontalActual != null && splitHorizontalActual.getWidth() > 0) {
            int pos = splitHorizontalActual.getDividerLocation();
            if (pos > 60 && pos < splitHorizontalActual.getWidth() - 60) {
                ultimaPosHorizontal = pos;
            }
        }
        if (splitVerticalActual != null && splitVerticalActual.getHeight() > 0) {
            int pos = splitVerticalActual.getDividerLocation();
            if (pos > 60 && pos < splitVerticalActual.getHeight() - 60) {
                ultimaPosVertical = pos;
            }
        }
    }

    private void reconstruirLayout() {
        sincronizarTemaSiCambio();
        if (splitHorizontalActual != null) {
            splitHorizontalActual.removeAll();
            splitHorizontalActual = null;
        }
        if (splitVerticalActual != null) {
            splitVerticalActual.removeAll();
            splitVerticalActual = null;
        }
        contenedor.removeAll();

        JComponent ladoDerecho = construirLadoDerecho();

        if (exploradorVisible) {
            splitHorizontalActual = FabricaComponentes.divisor(
                    JSplitPane.HORIZONTAL_SPLIT, panelExplorador, ladoDerecho, ultimaPosHorizontal, 0.0);
            contenedor.add(splitHorizontalActual, BorderLayout.CENTER);
        } else {
            contenedor.add(tiraExploradorMinimizado, BorderLayout.WEST);
            contenedor.add(ladoDerecho, BorderLayout.CENTER);
        }

        contenedor.revalidate();
        contenedor.repaint();

        if (alCambiarVisibilidad != null) {
            alCambiarVisibilidad.run();
        }
    }

    private void sincronizarTemaSiCambio() {
        LookAndFeel actual = UIManager.getLookAndFeel();
        if (actual == ultimoLaf) return;
        ultimoLaf = actual;
        SwingUtilities.updateComponentTreeUI(panelExplorador);
        SwingUtilities.updateComponentTreeUI(panelEditor);
        SwingUtilities.updateComponentTreeUI(panelConsola);
        SwingUtilities.updateComponentTreeUI(tiraExploradorMinimizado);
        SwingUtilities.updateComponentTreeUI(barraEditorMinimizado);
        SwingUtilities.updateComponentTreeUI(barraConsolaMinimizada);
        SwingUtilities.updateComponentTreeUI(panelVacio);
    }

    private JComponent construirLadoDerecho() {
        if (editorVisible && consolaVisible) {
            splitVerticalActual = FabricaComponentes.divisor(
                    JSplitPane.VERTICAL_SPLIT, panelEditor, panelConsola, ultimaPosVertical, 0.65);
            return splitVerticalActual;
        }

        JPanel derecho = new JPanel(new BorderLayout());
        if (editorVisible) {
            derecho.add(panelEditor, BorderLayout.CENTER);
            derecho.add(barraConsolaMinimizada, BorderLayout.SOUTH);
        } else if (consolaVisible) {
            derecho.add(barraEditorMinimizado, BorderLayout.NORTH);
            derecho.add(panelConsola, BorderLayout.CENTER);
        } else {
            derecho.add(barraEditorMinimizado, BorderLayout.NORTH);
            derecho.add(panelVacio, BorderLayout.CENTER);
            derecho.add(barraConsolaMinimizada, BorderLayout.SOUTH);
        }
        return derecho;
    }

    private JPanel construirTiraExplorador() {
        JPanel tira = new JPanel(new BorderLayout());
        tira.setPreferredSize(new Dimension(36, 0));
        tira.putClientProperty(FlatClientProperties.STYLE,
                "border: 0,0,0,1,$Component.borderColor; background: $ToolBar.background");

        JPanel esquinaSuperior = new JPanel();
        esquinaSuperior.setOpaque(false);
        esquinaSuperior.setLayout(new BoxLayout(esquinaSuperior, BoxLayout.Y_AXIS));
        esquinaSuperior.setBorder(BorderFactory.createEmptyBorder(6, 3, 6, 3));

        btnRestaurarExplorador = FabricaComponentes.botonIcono(
                "Desminimizar Explorador (Ctrl+B)", Feather.CHEVRONS_RIGHT, () -> setExploradorVisible(true));
        btnRestaurarExplorador.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnIconoCarpeta = FabricaComponentes.botonIcono(
                "Abrir Explorador (Ctrl+B)", Feather.SIDEBAR, () -> setExploradorVisible(true));
        btnIconoCarpeta.setAlignmentX(Component.CENTER_ALIGNMENT);

        esquinaSuperior.add(btnRestaurarExplorador);
        esquinaSuperior.add(Box.createVerticalStrut(4));
        esquinaSuperior.add(btnIconoCarpeta);

        tira.add(esquinaSuperior, BorderLayout.NORTH);
        tira.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tira.setToolTipText("Clic para desminimizar Explorador (Ctrl+B)");
        tira.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) setExploradorVisible(true);
            }
        });
        return tira;
    }

    private JPanel construirBarraHorizontal(String titulo, Feather iconoPanel, Feather iconoRestaurar,
                                            String tooltip, String estiloFlat, Runnable alRestaurar, boolean esEditor) {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setPreferredSize(new Dimension(0, 34));
        barra.putClientProperty(FlatClientProperties.STYLE, estiloFlat);

        JLabel lbl = new JLabel(titulo + " (minimizado)", FabricaComponentes.icono(iconoPanel), SwingConstants.LEFT);
        lbl.setFont(TemaUi.FUENTE_UI_BOLD);
        lbl.setIconTextGap(7);
        lbl.setEnabled(false);
        lbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));

        JButton btnRestaurar = FabricaComponentes.botonSecundario("Restaurar", iconoRestaurar, alRestaurar);
        btnRestaurar.setToolTipText(tooltip);
        if (esEditor) {
            btnRestaurarEditor = btnRestaurar;
        } else {
            btnRestaurarConsola = btnRestaurar;
        }

        JPanel esquinaDerecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        esquinaDerecha.setOpaque(false);
        esquinaDerecha.add(btnRestaurar);

        barra.add(lbl, BorderLayout.WEST);
        barra.add(esquinaDerecha, BorderLayout.EAST);
        barra.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2) {
                    alRestaurar.run();
                }
            }
        });
        return barra;
    }

    private JPanel construirPanelVacio() {
        JPanel centro = new JPanel(new GridBagLayout());
        JPanel caja = new JPanel();
        caja.setOpaque(false);
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));

        JLabel titulo = new JLabel("Editor y Consola minimizados");
        titulo.setFont(TemaUi.FUENTE_UI_BOLD);
        titulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitulo = new JLabel("Usa los botones de restaurar en cada barra o restaura todo aquí.");
        subtitulo.setFont(TemaUi.FUENTE_UI);
        subtitulo.setEnabled(false);
        subtitulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnTodo = FabricaComponentes.botonPrimario("Restaurar todo", Feather.LAYOUT, this::restaurarTodo);
        btnTodo.setAlignmentX(Component.CENTER_ALIGNMENT);

        caja.add(titulo);
        caja.add(Box.createVerticalStrut(6));
        caja.add(subtitulo);
        caja.add(Box.createVerticalStrut(12));
        caja.add(btnTodo);

        centro.add(caja);
        return centro;
    }
}
