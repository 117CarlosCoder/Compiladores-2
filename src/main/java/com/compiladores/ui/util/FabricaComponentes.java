package com.compiladores.ui.util;

import com.compiladores.ui.tema.TemaUi;
import com.formdev.flatlaf.FlatClientProperties;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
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

    public static JButton botonDestructivo(String texto, Feather icono, Runnable accion) {
        return crearBoton(texto, icono, TemaUi.ROJO_DESTRUCTIVO, "destructivo", false, accion);
    }

    public static JButton botonSecundario(String texto, Feather icono, Runnable accion) {
        return crearBoton(texto, icono, TemaUi.colorTextoSecundario(), "secundario", false, accion);
    }

    public static JButton botonIcono(String tooltip, Feather icono, Runnable accion) {
        JButton btn = crearBoton("", icono, TemaUi.colorTextoSecundario(), "secundario", false, accion);
        btn.setToolTipText(tooltip);
        btn.setMargin(new Insets(4, 6, 4, 6));
        return btn;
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

    public static DefaultTableModel modeloTablaSoloLectura(String[] columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable tabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setFont(TemaUi.FUENTE_UI);
        tabla.getTableHeader().setFont(TemaUi.FUENTE_UI_BOLD);
        tabla.setRowHeight(24);
        tabla.setShowHorizontalLines(true);
        tabla.setFillsViewportHeight(true);
        return tabla;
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
