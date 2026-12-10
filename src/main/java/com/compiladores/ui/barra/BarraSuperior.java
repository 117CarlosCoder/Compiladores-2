package com.compiladores.ui.barra;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;

public class BarraSuperior extends JToolBar {

    private final JComboBox<String> selectorLenguaje;
    private final JComboBox<String> selectorTema;

    public BarraSuperior(Runnable alCompilar, Runnable alLimpiar, Runnable alAbrirArchivo, Runnable alGuardarArchivo, Runnable alAbrirCarpeta) {
        setFloatable(false);
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        selectorLenguaje = new JComboBox<>(new String[]{"Pig Latin (.pig)", "Zetariano (.z)", "Y? (.y)"});
        selectorLenguaje.setFont(TemaUi.FUENTE_UI_BOLD);
        selectorLenguaje.setMaximumSize(new Dimension(170, 32));
        selectorLenguaje.putClientProperty(FlatClientProperties.STYLE_CLASS, "selector");
        add(selectorLenguaje);

        add(Box.createHorizontalStrut(10));
        JPanel envoltorioCompilar = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return getPreferredSize();
            }
        };
        envoltorioCompilar.setOpaque(false);
        envoltorioCompilar.add(FabricaComponentes.botonPrimario("Compilar", Feather.PLAY, alCompilar), BorderLayout.CENTER);
        add(envoltorioCompilar);
        add(Box.createHorizontalStrut(6));
        add(FabricaComponentes.botonSecundario("Limpiar", Feather.X, alLimpiar));

        add(Box.createHorizontalStrut(8));
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setMaximumSize(new Dimension(2, 20));
        add(sep);
        add(Box.createHorizontalStrut(8));

        add(FabricaComponentes.botonSecundario("Abrir archivo", Feather.FILE_TEXT, alAbrirArchivo));
        add(Box.createHorizontalStrut(4));
        add(FabricaComponentes.botonSecundario("Guardar", Feather.SAVE, alGuardarArchivo));
        add(Box.createHorizontalStrut(4));
        add(FabricaComponentes.botonSecundario("Abrir carpeta", Feather.FOLDER, alAbrirCarpeta));

        // Selector de temas a la derecha
        add(Box.createHorizontalGlue());
        JLabel lblTema = new JLabel("Tema:");
        lblTema.setFont(TemaUi.FUENTE_UI);
        lblTema.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        add(lblTema);

        selectorTema = new JComboBox<>(TemaUi.nombresTemas());
        selectorTema.setFont(TemaUi.FUENTE_UI);
        selectorTema.setMaximumSize(new Dimension(210, 30));
        selectorTema.putClientProperty(FlatClientProperties.STYLE_CLASS, "selector");
        selectorTema.addActionListener(e -> {
            String elegido = (String) selectorTema.getSelectedItem();
            if (elegido != null) {
                TemaUi.cambiarTema(elegido);
            }
        });
        add(selectorTema);
    }

    public String getLenguajeSeleccionado() {
        return (String) selectorLenguaje.getSelectedItem();
    }

    public void seleccionarLenguajePorExtension(String nombreArchivo) {
        if (nombreArchivo == null) return;
        String lower = nombreArchivo.toLowerCase();
        if (lower.endsWith(".pig")) selectorLenguaje.setSelectedItem("Pig Latin (.pig)");
        else if (lower.endsWith(".z")) selectorLenguaje.setSelectedItem("Zetariano (.z)");
        else if (lower.endsWith(".y")) selectorLenguaje.setSelectedItem("Y? (.y)");
    }
}
