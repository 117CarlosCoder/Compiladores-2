package com.compiladores.ui.editor;

import com.compiladores.ui.editor.resaltado.PaletaCodigo;
import com.compiladores.ui.tema.TemaUi;

import javax.swing.*;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Rectangle2D;

public class NumeroLinea extends JPanel implements DocumentListener, CaretListener {

    private static final int PAD_IZQ = 12;
    private static final int PAD_DER = 12;
    private static final int DIGITOS_MIN = 3;

    private final AreaCodigo editor;
    private int digitosActuales = DIGITOS_MIN;
    private int ultimaLineaActiva = 0;
    private boolean actualizacionPendiente = false;

    public NumeroLinea(AreaCodigo editor) {
        this.editor = editor;
        setFont(TemaUi.FUENTE_CODIGO);
        setOpaque(true);

        editor.getDocument().addDocumentListener(this);
        editor.addCaretListener(this);
        editor.addPropertyChangeListener("font", e -> actualizarFuente(editor.getFont()));
        editor.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                sincronizar();
            }
        });
        sincronizar();
    }

    public void actualizarFuente(Font nuevaFuente) {
        if (nuevaFuente == null) return;
        setFont(nuevaFuente);
        digitosActuales = calcularDigitos();
        revalidate();
        repaint();
    }

    public void sincronizar() {
        digitosActuales = calcularDigitos();
        ultimaLineaActiva = obtenerLineaActual();
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int ancho = PAD_IZQ + fm.charWidth('0') * digitosActuales + PAD_DER;
        int alto = Math.max(editor.getHeight(), editor.getPreferredSize().height);
        return new Dimension(ancho, alto);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(PaletaCodigo.colorFondo());
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Línea divisoria sutil a la derecha de la canaleta
            g2.setColor(PaletaCodigo.colorBordeGutter());
            g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());

            Rectangle clip = g2.getClipBounds();
            if (clip == null) return;

            Font fuenteNormal = getFont();
            Font fuenteActiva = fuenteNormal.deriveFont(Font.BOLD);
            FontMetrics fm = g2.getFontMetrics(fuenteNormal);
            Color colorNormal = PaletaCodigo.colorGutterNormal();
            Color colorActivo = PaletaCodigo.colorGutterActivo();

            int totalLineas = editor.getCantidadLineas();
            int lineaActiva = obtenerLineaActual();
            int offsetInicio = editor.viewToModel2D(new Point(0, Math.max(0, clip.y - fm.getHeight())));
            int offsetFin = editor.viewToModel2D(new Point(0, clip.y + clip.height + fm.getHeight()));

            int primeraLinea = Math.max(0, editor.getLineaDePosicion(offsetInicio));
            int ultimaLinea = Math.min(totalLineas - 1, editor.getLineaDePosicion(offsetFin));

            for (int linea = primeraLinea; linea <= ultimaLinea; linea++) {
                int inicio = editor.getInicioLinea(linea);
                Rectangle2D r = editor.modelToView2D(inicio);
                if (r == null) continue;

                String texto = String.valueOf(linea + 1);
                boolean esActiva = (linea == lineaActiva);
                g2.setFont(esActiva ? fuenteActiva : fuenteNormal);
                g2.setColor(esActiva ? colorActivo : colorNormal);

                FontMetrics fmActual = g2.getFontMetrics();
                int x = getWidth() - PAD_DER - fmActual.stringWidth(texto);
                int y = (int) Math.round(r.getY()) + fmActual.getAscent();
                g2.drawString(texto, x, y);
            }
        } catch (BadLocationException ignored) {
        } finally {
            g2.dispose();
        }
    }

    private void programarActualizacion() {
        if (actualizacionPendiente) return;
        actualizacionPendiente = true;
        SwingUtilities.invokeLater(() -> {
            actualizacionPendiente = false;
            int nuevosDigitos = calcularDigitos();
            if (nuevosDigitos != digitosActuales) {
                digitosActuales = nuevosDigitos;
            }
            revalidate();
            repaint();
        });
    }

    private int calcularDigitos() {
        int lineas = editor.getCantidadLineas();
        return Math.max(DIGITOS_MIN, String.valueOf(lineas).length());
    }

    private int obtenerLineaActual() {
        return editor.getLineaDePosicion(editor.getCaretPosition());
    }

    @Override
    public void insertUpdate(DocumentEvent e) {
        programarActualizacion();
    }

    @Override
    public void removeUpdate(DocumentEvent e) {
        programarActualizacion();
    }

    @Override
    public void changedUpdate(DocumentEvent e) {
        // Los cambios de color/estilo no cambian la cantidad de líneas
    }

    @Override
    public void caretUpdate(CaretEvent e) {
        int linea = obtenerLineaActual();
        if (linea != ultimaLineaActiva) {
            ultimaLineaActiva = linea;
            repaint();
        }
    }
}
