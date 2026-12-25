package com.compiladores.ui.util;

import com.compiladores.ui.tema.TemaUi;
import com.formdev.flatlaf.FlatClientProperties;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class FabricaComponentes {

    private static final int TAMANO_ICONO = 15;

    private FabricaComponentes() {
    }

    public static Icon icono(Feather f) {
        return iconoDinamico(f, TAMANO_ICONO, TemaUi::colorTextoSecundario);
    }

    public static Icon icono(Feather f, int tamano, Color color) {
        return FontIcon.of(f, tamano, color);
    }

    public static Icon iconoDinamico(Feather f, int tamano, Supplier<Color> proveedorColor) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Color color = proveedorColor.get();
                FontIcon.of(f, tamano, color != null ? color : Color.GRAY).paintIcon(c, g, x, y);
            }

            @Override
            public int getIconWidth() {
                return tamano;
            }

            @Override
            public int getIconHeight() {
                return tamano;
            }
        };
    }

    public static JButton botonPrimario(String texto, Feather icono, Runnable accion) {
        JButton btn = crearBoton(texto, iconoDinamico(icono, TAMANO_ICONO, () -> Color.WHITE), "primario", true, false, accion);
        btn.setFocusable(false);
        return btn;
    }

    public static JButton botonDestructivo(String texto, Feather icono, Runnable accion) {
        JButton btn = new JButton(texto, iconoDinamico(icono, TAMANO_ICONO, TemaUi::colorDestructivo)) {
            @Override
            public void updateUI() {
                super.updateUI();
                setForeground(TemaUi.colorDestructivo());
            }
        };
        configurarBoton(btn, "destructivo", false, true, accion);
        btn.setForeground(TemaUi.colorDestructivo());
        return btn;
    }

    public static JButton botonSecundario(String texto, Feather icono, Runnable accion) {
        return crearBoton(texto, icono(icono), "secundario", false, true, accion);
    }

    public static JButton botonMenu(String texto, Feather icono, JPopupMenu menu) {
        JButton btn = new JButton(texto + " ▾", icono(icono)) {
            @Override
            public void updateUI() {
                super.updateUI();
                if (menu != null) {
                    SwingUtilities.updateComponentTreeUI(menu);
                }
            }
        };
        configurarBoton(btn, "secundario", false, true, null);
        btn.addActionListener(e -> {
            SwingUtilities.updateComponentTreeUI(menu);
            menu.pack();
            menu.show(btn, 0, btn.getHeight() + 2);
        });
        return btn;
    }

    public static JMenuItem itemMenu(String texto, Feather icono, Runnable accion) {
        JMenuItem item = new JMenuItem(texto, icono(icono));
        item.setFont(TemaUi.FUENTE_UI);
        item.setIconTextGap(8);
        item.addActionListener(e -> {
            if (accion != null) accion.run();
        });
        return item;
    }

    public static JButton botonIcono(String tooltip, Feather icono, Runnable accion) {
        JButton btn = crearBoton("", icono(icono), "icono", false, true, accion);
        btn.setToolTipText(tooltip);
        btn.setPreferredSize(new Dimension(28, 28));
        return btn;
    }

    public static JToggleButton botonAlternarIcono(String tooltip, Feather icono, boolean seleccionado, Consumer<Boolean> alAlternar) {
        JToggleButton btn = new JToggleButton(icono(icono), seleccionado);
        btn.setToolTipText(tooltip);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFocusable(false);
        btn.setPreferredSize(new Dimension(28, 28));
        btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        btn.putClientProperty(FlatClientProperties.STYLE_CLASS, "panelToggle");
        btn.addActionListener(e -> {
            if (alAlternar != null) alAlternar.accept(btn.isSelected());
        });
        return btn;
    }

    private static JButton crearBoton(String texto, Icon icono, String claseEstilo, boolean negrita, boolean tipoToolbar, Runnable accion) {
        JButton btn = new JButton(texto, icono);
        configurarBoton(btn, claseEstilo, negrita, tipoToolbar, accion);
        return btn;
    }

    private static void configurarBoton(JButton btn, String claseEstilo, boolean negrita, boolean tipoToolbar, Runnable accion) {
        btn.setFont(negrita ? TemaUi.FUENTE_UI_BOLD : TemaUi.FUENTE_UI);
        btn.setIconTextGap(6);
        btn.setFocusable(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (tipoToolbar) {
            btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        }
        btn.putClientProperty(FlatClientProperties.STYLE_CLASS, claseEstilo);
        if (accion != null) {
            btn.addActionListener(e -> accion.run());
        }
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
