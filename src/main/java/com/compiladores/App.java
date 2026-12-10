package com.compiladores;

import com.compiladores.ui.VentanaPrincipal;
import com.compiladores.ui.tema.TemaUi;

import javax.swing.SwingUtilities;

public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TemaUi.aplicarTema();
            VentanaPrincipal ventana = new VentanaPrincipal();
            ventana.setVisible(true);
        });
    }

}
