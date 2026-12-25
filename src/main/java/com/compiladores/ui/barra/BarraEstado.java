package com.compiladores.ui.barra;

import com.compiladores.ui.tema.TemaUi;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.*;
import java.awt.*;

public class BarraEstado extends JPanel {

    private final JLabel etiquetaEstado;
    private final JLabel etiquetaPosicion;

    public BarraEstado() {
        super(new BorderLayout());
        putClientProperty(FlatClientProperties.STYLE, "border: 1,0,0,0,$Component.borderColor");

        JPanel interior = new JPanel(new BorderLayout());
        interior.setOpaque(false);
        interior.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));

        etiquetaEstado = new JLabel("Listo");
        etiquetaEstado.setFont(TemaUi.FUENTE_UI);

        etiquetaPosicion = new JLabel("Ln 1, Col 1");
        etiquetaPosicion.setFont(TemaUi.FUENTE_UI);
        etiquetaPosicion.setEnabled(false);

        JLabel atajo = new JLabel("Ctrl+B/E/J Paneles  ·  Ctrl+Enter Compilar");
        atajo.setFont(TemaUi.FUENTE_UI);
        atajo.setEnabled(false);

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        derecha.setOpaque(false);
        derecha.add(etiquetaPosicion);
        derecha.add(atajo);

        interior.add(etiquetaEstado, BorderLayout.WEST);
        interior.add(derecha, BorderLayout.EAST);
        add(interior, BorderLayout.CENTER);
    }

    public void setEstado(String mensaje, Color color) {
        etiquetaEstado.setText(mensaje);
        etiquetaEstado.setForeground(color != null ? color : UIManager.getColor("Label.foreground"));
    }

    public void setPosicionCursor(int linea, int columna) {
        etiquetaPosicion.setText("Ln " + linea + ", Col " + columna);
    }
}
