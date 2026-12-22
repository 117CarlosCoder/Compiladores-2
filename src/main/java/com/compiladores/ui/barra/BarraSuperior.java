package com.compiladores.ui.barra;

import com.compiladores.servicio.Lenguaje;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;

public class BarraSuperior extends JToolBar {

    public record AccionesBarra(
            Runnable alCompilar,
            Runnable alDetener,
            Runnable alLimpiar,
            Runnable alNuevoProyecto,
            Runnable alAbrirArchivo,
            Runnable alGuardarArchivo,
            Runnable alGuardarComo,
            Runnable alAbrirCarpeta,
            Runnable alDescargarZip,
            Runnable alVerSimbolos,
            Runnable alVerTipos,
            Runnable alVerErrores,
            Runnable alVerTraza
    ) {
    }

    private final JComboBox<Lenguaje> selectorLenguaje;
    private final JComboBox<String> selectorTema;

    public BarraSuperior(AccionesBarra acciones) {
        setFloatable(false);
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        selectorLenguaje = new JComboBox<>(Lenguaje.values());
        selectorLenguaje.setFont(TemaUi.FUENTE_UI_BOLD);
        selectorLenguaje.setMaximumSize(new Dimension(155, 32));
        selectorLenguaje.putClientProperty(FlatClientProperties.STYLE_CLASS, "selector");
        add(selectorLenguaje);

        add(Box.createHorizontalStrut(8));
        JPanel envoltorioCompilar = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return getPreferredSize();
            }
        };
        envoltorioCompilar.setOpaque(false);
        envoltorioCompilar.add(FabricaComponentes.botonPrimario("Compilar", Feather.PLAY, acciones.alCompilar()), BorderLayout.CENTER);
        add(envoltorioCompilar);

        add(Box.createHorizontalStrut(4));
        add(FabricaComponentes.botonDestructivo("Detener", Feather.SQUARE, acciones.alDetener()));
        add(Box.createHorizontalStrut(2));
        add(FabricaComponentes.botonSecundario("Limpiar", Feather.X, acciones.alLimpiar()));

        agregarSeparador();

        add(FabricaComponentes.botonSecundario("Nuevo Proy.", Feather.PACKAGE, acciones.alNuevoProyecto()));
        add(FabricaComponentes.botonSecundario("Abrir", Feather.FILE_TEXT, acciones.alAbrirArchivo()));
        add(FabricaComponentes.botonSecundario("Carpeta", Feather.FOLDER, acciones.alAbrirCarpeta()));
        add(FabricaComponentes.botonSecundario("Guardar", Feather.SAVE, acciones.alGuardarArchivo()));
        add(FabricaComponentes.botonSecundario("Guardar Como", Feather.SAVE, acciones.alGuardarComo()));
        add(FabricaComponentes.botonSecundario("ZIP", Feather.DOWNLOAD, acciones.alDescargarZip()));

        agregarSeparador();

        add(FabricaComponentes.botonSecundario("Símbolos", Feather.LIST, acciones.alVerSimbolos()));
        add(FabricaComponentes.botonSecundario("Tipos", Feather.TAG, acciones.alVerTipos()));
        add(FabricaComponentes.botonSecundario("Errores", Feather.ALERT_TRIANGLE, acciones.alVerErrores()));
        add(FabricaComponentes.botonSecundario("Traza", Feather.TERMINAL, acciones.alVerTraza()));

        // Selector de temas a la derecha
        add(Box.createHorizontalGlue());
        JLabel lblTema = new JLabel("Tema:");
        lblTema.setFont(TemaUi.FUENTE_UI);
        lblTema.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        add(lblTema);

        selectorTema = new JComboBox<>(TemaUi.nombresTemas());
        selectorTema.setFont(TemaUi.FUENTE_UI);
        selectorTema.setMaximumSize(new Dimension(175, 30));
        selectorTema.putClientProperty(FlatClientProperties.STYLE_CLASS, "selector");
        selectorTema.addActionListener(e -> {
            String elegido = (String) selectorTema.getSelectedItem();
            if (elegido != null) TemaUi.cambiarTema(elegido);
        });
        add(selectorTema);
    }

    private void agregarSeparador() {
        add(Box.createHorizontalStrut(6));
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setMaximumSize(new Dimension(2, 20));
        add(sep);
        add(Box.createHorizontalStrut(6));
    }

    public Lenguaje getLenguajeSeleccionado() {
        return (Lenguaje) selectorLenguaje.getSelectedItem();
    }

    public void seleccionarLenguajePorExtension(String nombreArchivo) {
        Lenguaje detectado = Lenguaje.desdeExtension(nombreArchivo);
        if (detectado != null) {
            selectorLenguaje.setSelectedItem(detectado);
        }
    }
}
