package com.compiladores.ui.util;

import javax.swing.*;
import java.awt.event.ActionEvent;

public final class AtajosUi {

    private AtajosUi() {
    }

    public static void registrar(JComponent componente, int condicion, String nombreAccion, Runnable accion, String... teclas) {
        InputMap im = componente.getInputMap(condicion);
        ActionMap am = componente.getActionMap();
        for (String tecla : teclas) {
            im.put(KeyStroke.getKeyStroke(tecla), nombreAccion);
        }
        am.put(nombreAccion, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                accion.run();
            }
        });
    }
}
