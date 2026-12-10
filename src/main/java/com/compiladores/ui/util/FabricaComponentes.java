package com.compiladores.ui.util;

import com.compiladores.ui.tema.TemaUi;
import com.formdev.flatlaf.FlatClientProperties;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import java.awt.*;

public final class FabricaComponentes {

    private FabricaComponentes() {
    }

    public static FontIcon icono(Feather f) {
        return FontIcon.of(f, 14, TemaUi.colorTextoSecundario());
    }

    public static FontIcon icono(Feather f, int tamano, Color color) {
        return FontIcon.of(f, tamano, color);
    }

    public static JButton botonPrimario(String texto, Feather icono, Runnable accion) {
        return crearBoton(texto, icono, Color.WHITE, "primario", true, accion);
    }

    public static JButton botonSecundario(String texto, Feather icono, Runnable accion) {
        return crearBoton(texto, icono, TemaUi.colorTextoSecundario(), "secundario", false, accion);
    }

    private static JButton crearBoton(String texto, Feather icono, Color colorIcono, String claseEstilo, boolean negrita, Runnable accion) {
        JButton btn = new JButton(texto, FontIcon.of(icono, 14, colorIcono));
        btn.setFont(negrita ? TemaUi.FUENTE_UI_BOLD : TemaUi.FUENTE_UI);
        btn.setIconTextGap(6);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE_CLASS, claseEstilo);
        btn.addActionListener(e -> {
            if (accion != null) accion.run();
        });
        return btn;
    }

    public static JScrollPane scrollLimpio(JComponent componente) {
        JScrollPane scroll = new JScrollPane(componente);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        return scroll;
    }

    public static JTextArea areaSoloLectura() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(TemaUi.FUENTE_CODIGO);
        area.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        return area;
    }

    public static JPanel panelMensajeCentrado(String mensaje) {
        JPanel p = new JPanel(new BorderLayout());
        JLabel lbl = new JLabel(mensaje, SwingConstants.CENTER);
        lbl.setFont(TemaUi.FUENTE_UI);
        lbl.setEnabled(false);
        p.add(lbl, BorderLayout.CENTER);
        return p;
    }

    public static JSplitPane divisor(int orientacion, Component primero, Component segundo, int ubicacion, double peso) {
        JSplitPane split = new JSplitPane(orientacion, primero, segundo);
        split.setDividerLocation(ubicacion);
        split.setResizeWeight(peso);
        split.setDividerSize(4);
        split.setBorder(BorderFactory.createEmptyBorder());
        return split;
    }
}
