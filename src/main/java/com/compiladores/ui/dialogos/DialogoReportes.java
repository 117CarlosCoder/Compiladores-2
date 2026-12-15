package com.compiladores.ui.dialogos;

import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public final class DialogoReportes {

    private DialogoReportes() {
    }

    public static void mostrarTabla(Frame padre, String titulo, DefaultTableModel modelo) {
        JDialog dialogo = new JDialog(padre, titulo, true);
        dialogo.setSize(780, 440);
        dialogo.setLocationRelativeTo(padre);
        dialogo.setLayout(new BorderLayout(8, 8));

        JTable tabla = FabricaComponentes.tabla(modelo);
        dialogo.add(FabricaComponentes.scrollLimpio(tabla), BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        pie.add(FabricaComponentes.botonSecundario("Cerrar", Feather.X, dialogo::dispose));
        dialogo.add(pie, BorderLayout.SOUTH);

        dialogo.setVisible(true);
    }
}
