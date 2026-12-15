package com.compiladores.ui.consola;

import com.compiladores.ui.util.FabricaComponentes;

import javax.swing.*;
import java.awt.*;

public class PanelConsola extends JPanel {

    private final JTextArea area;

    public PanelConsola() {
        super(new BorderLayout());
        area = FabricaComponentes.areaSoloLectura();
        add(FabricaComponentes.scrollLimpio(area), BorderLayout.CENTER);
    }

    public void mostrar(String texto) {
        area.setText(texto != null ? texto : "");
        area.setCaretPosition(0);
    }

    public void limpiar() {
        area.setText("");
    }
}
