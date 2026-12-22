package com.compiladores.ui.dialogos;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public final class DialogoReportes {

    private DialogoReportes() {
    }

    public static void mostrarTabla(Frame padre, String titulo, DefaultTableModel modelo) {
        JTable tabla = FabricaComponentes.tabla(modelo);
        mostrarContenido(padre, titulo, FabricaComponentes.scrollLimpio(tabla));
    }

    public static void mostrarTexto(Frame padre, String titulo, String texto) {
        JTextArea area = new JTextArea(texto != null && !texto.isBlank() ? texto : "Sin datos para mostrar.");
        area.setEditable(false);
        area.setFont(TemaUi.FUENTE_CODIGO);
        area.setMargin(new Insets(10, 12, 10, 12));
        area.setCaretPosition(0);
        mostrarContenido(padre, titulo, FabricaComponentes.scrollLimpio(area));
    }

    private static void mostrarContenido(Frame padre, String titulo, Component contenido) {
        JDialog dialogo = new JDialog(padre, titulo, true);
        dialogo.setSize(780, 480);
        dialogo.setLocationRelativeTo(padre);
        dialogo.setLayout(new BorderLayout(8, 8));

        dialogo.add(contenido, BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        pie.add(FabricaComponentes.botonSecundario("Cerrar", Feather.X, dialogo::dispose));
        dialogo.add(pie, BorderLayout.SOUTH);

        dialogo.setVisible(true);
    }
}
