package com.compiladores.ui.editor;

import com.compiladores.ui.editor.resaltado.PaletaCodigo;
import com.compiladores.ui.tema.TemaUi;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.text.TabSet;
import javax.swing.text.TabStop;
import java.awt.*;
import java.awt.geom.Rectangle2D;

public class AreaCodigo extends JTextPane {

    private static final int ESPACIOS_POR_TAB = 4;
    private static final int CANTIDAD_TABS = 30;

    private int ultimaLineaPintada = 0;
    private Runnable alCambiarTema;

    public AreaCodigo() {
        setFont(TemaUi.FUENTE_CODIGO);
        setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 12));
        aplicarColoresTema();
        configurarTabulacion(getFont());

        addCaretListener(e -> {
            int lineaActual = getLineaDePosicion(getCaretPosition());
            if (lineaActual != ultimaLineaPintada) {
                ultimaLineaPintada = lineaActual;
                repaint();
            }
        });
    }

    public void setAlCambiarTema(Runnable alCambiarTema) {
        this.alCambiarTema = alCambiarTema;
    }

    public void aplicarColoresTema() {
        setOpaque(false);
        setBackground(PaletaCodigo.colorFondo());
        setForeground(PaletaCodigo.colorTextoNormal());
        setCaretColor(PaletaCodigo.colorCursor());
        setSelectionColor(PaletaCodigo.colorSeleccion());
        setSelectedTextColor(PaletaCodigo.colorTextoSeleccionado());
    }

    @Override
    public void updateUI() {
        super.updateUI();
        aplicarColoresTema();
        if (alCambiarTema != null) {
            SwingUtilities.invokeLater(alCambiarTema);
        }
    }

    @Override
    public void setFont(Font fuente) {
        super.setFont(fuente);
        if (fuente != null && getDocument() != null) {
            configurarTabulacion(fuente);
        }
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        Container padre = getParent();
        if (padre == null) return true;
        return getUI().getPreferredSize(this).width <= padre.getSize().width;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            // 1. Fondo Solarized (oscuro o claro según el tema activo)
            g2.setColor(PaletaCodigo.colorFondo());
            g2.fillRect(0, 0, getWidth(), getHeight());

            // 2. Resaltado suave de la línea donde está el cursor
            Rectangle2D rectLinea = modelToView2D(getCaretPosition());
            if (rectLinea != null) {
                g2.setColor(PaletaCodigo.colorLineaActual());
                int y = (int) Math.floor(rectLinea.getY());
                int alto = (int) Math.ceil(rectLinea.getHeight());
                g2.fillRect(0, y, getWidth(), alto);
            }
        } catch (BadLocationException ignored) {
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    public String getTextoDocumento() {
        try {
            return getDocument().getText(0, getDocument().getLength());
        } catch (BadLocationException e) {
            return getText();
        }
    }

    public int getCantidadLineas() {
        Element raiz = getDocument().getDefaultRootElement();
        return Math.max(1, raiz.getElementCount());
    }

    public int getLineaDePosicion(int posicion) {
        Element raiz = getDocument().getDefaultRootElement();
        int segura = Math.max(0, Math.min(posicion, getDocument().getLength()));
        return raiz.getElementIndex(segura);
    }

    public int getInicioLinea(int linea) {
        Element raiz = getDocument().getDefaultRootElement();
        int segura = Math.max(0, Math.min(linea, raiz.getElementCount() - 1));
        return raiz.getElement(segura).getStartOffset();
    }

    public int getFinLinea(int linea) {
        Element raiz = getDocument().getDefaultRootElement();
        int segura = Math.max(0, Math.min(linea, raiz.getElementCount() - 1));
        return Math.min(raiz.getElement(segura).getEndOffset(), getDocument().getLength());
    }

    public void configurarTabulacion(Font fuente) {
        if (fuente == null) return;
        FontMetrics fm = getFontMetrics(fuente);
        int anchoTab = Math.max(16, fm.charWidth(' ') * ESPACIOS_POR_TAB);
        TabStop[] paradas = new TabStop[CANTIDAD_TABS];
        for (int i = 0; i < CANTIDAD_TABS; i++) {
            paradas[i] = new TabStop((i + 1) * anchoTab);
        }
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setTabSet(attrs, new TabSet(paradas));
        StyledDocument doc = getStyledDocument();
        doc.setParagraphAttributes(0, doc.getLength(), attrs, false);
        setParagraphAttributes(attrs, false);
    }
}
