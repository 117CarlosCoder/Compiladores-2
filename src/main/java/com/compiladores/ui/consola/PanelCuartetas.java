package com.compiladores.ui.consola;

import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import lombok.Getter;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.Collections;
import java.util.List;

public class PanelCuartetas extends JPanel {

    private static final String[] COLUMNAS = {
            "#", "Operador", "Arg 1", "Arg 2", "Resultado"
    };

    @Getter
    private final DefaultTableModel modelo;
    private final JLabel lblConteo;
    private List<Cuarteta> ultimasCuartetas = Collections.emptyList();

    public PanelCuartetas() {
        super(new BorderLayout());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel titulo = new JLabel("Cuartetas (Código Intermedio)");
        titulo.setFont(TemaUi.FUENTE_UI_BOLD);
        lblConteo = new JLabel("0 cuarteta(s)");
        lblConteo.setFont(TemaUi.FUENTE_UI);
        lblConteo.setEnabled(false);

        barra.add(titulo);
        barra.add(lblConteo);
        barra.add(FabricaComponentes.botonSecundario("Copiar", Feather.COPY, this::copiar));

        modelo = FabricaComponentes.modeloTablaSoloLectura(COLUMNAS);
        JTable tabla = FabricaComponentes.tabla(modelo);
        tabla.setFont(TemaUi.FUENTE_CODIGO);
        tabla.getColumnModel().getColumn(0).setMaxWidth(60);

        add(barra, BorderLayout.NORTH);
        add(FabricaComponentes.scrollLimpio(tabla), BorderLayout.CENTER);
    }

    public void mostrar(List<Cuarteta> cuartetas) {
        modelo.setRowCount(0);
        ultimasCuartetas = (cuartetas != null) ? cuartetas : Collections.emptyList();
        for (int i = 0; i < ultimasCuartetas.size(); i++) {
            Cuarteta c = ultimasCuartetas.get(i);
            modelo.addRow(new Object[]{
                    i,
                    c.op().getSimbolo(),
                    c.arg1Texto(),
                    c.arg2Texto(),
                    c.resultadoTexto()
            });
        }
        lblConteo.setText(ultimasCuartetas.size() + " cuarteta(s)");
    }

    public void limpiar() {
        modelo.setRowCount(0);
        ultimasCuartetas = Collections.emptyList();
        lblConteo.setText("0 cuarteta(s)");
    }

    private void copiar() {
        if (ultimasCuartetas.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ultimasCuartetas.size(); i++) {
            sb.append(String.format("%3d: %s%n", i, ultimasCuartetas.get(i)));
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(sb.toString()), null);
    }
}
