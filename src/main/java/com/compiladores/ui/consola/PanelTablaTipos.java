package com.compiladores.ui.consola;

import com.compiladores.semantico.tipos.EntradaTipo;
import com.compiladores.ui.util.FabricaComponentes;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class PanelTablaTipos extends JPanel {

    private static final String[] COLUMNAS = {
            "ID", "Nombre", "Tipo Base", "Padre", "Dimensión", "Mínimo", "Máximo", "Ámbito"
    };

    private final DefaultTableModel modelo;

    public PanelTablaTipos() {
        super(new BorderLayout());
        modelo = FabricaComponentes.modeloTablaSoloLectura(COLUMNAS);
        JTable tabla = FabricaComponentes.tabla(modelo);
        tabla.getColumnModel().getColumn(0).setMaxWidth(55);
        add(FabricaComponentes.scrollLimpio(tabla), BorderLayout.CENTER);
    }

    public void mostrar(List<EntradaTipo> tipos) {
        modelo.setRowCount(0);
        if (tipos == null) return;
        for (EntradaTipo t : tipos) {
            modelo.addRow(new Object[]{
                    t.getId(),
                    t.getNombre(),
                    t.textoO(t.getTipoBaseId()),
                    t.textoO(t.getPadreId()),
                    t.textoO(t.getDimension()),
                    t.textoO(t.getMinimo()),
                    t.textoO(t.getMaximo()),
                    t.getAmbito()
            });
        }
    }

    public void limpiar() {
        modelo.setRowCount(0);
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }
}
