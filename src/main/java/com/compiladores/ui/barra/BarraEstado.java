package com.compiladores.ui.barra;

import com.compiladores.ui.tema.TemaUi;

import javax.swing.*;
import java.awt.*;

public class BarraEstado extends JPanel {

    private final JLabel etiquetaEstado;
    private final JLabel etiquetaPosicion;

    public BarraEstado() {
        super(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));

        etiquetaEstado = new JLabel("Listo.");
        etiquetaEstado.setFont(TemaUi.FUENTE_UI);

        etiquetaPosicion = new JLabel("Ln 1, Col 1");
        etiquetaPosicion.setFont(TemaUi.FUENTE_UI);
        etiquetaPosicion.setEnabled(false);

        JLabel atajo = new JLabel("Ctrl+Enter = Compilar");
        atajo.setFont(TemaUi.FUENTE_UI);
        atajo.setEnabled(false);

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        derecha.setOpaque(false);
        derecha.add(etiquetaPosicion);
        derecha.add(atajo);

        add(etiquetaEstado, BorderLayout.WEST);
        add(derecha, BorderLayout.EAST);
    }

    public void setEstado(String mensaje, Color color) {
        etiquetaEstado.setText(mensaje);
        etiquetaEstado.setForeground(color != null ? color : UIManager.getColor("Label.foreground"));
    }

    public void setPosicionCursor(int linea, int columna) {
        etiquetaPosicion.setText("Ln " + linea + ", Col " + columna);
    }
}
