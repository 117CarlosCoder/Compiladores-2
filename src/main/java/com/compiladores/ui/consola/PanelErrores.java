package com.compiladores.ui.consola;

import com.compiladores.servicio.modelo.ErrorCompilacion;
import com.compiladores.ui.util.FabricaComponentes;
import lombok.Getter;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

@Getter
public class PanelErrores extends JPanel {

    private static final String[] COLUMNAS = {
            "#", "Tipo", "Archivo", "Línea", "Columna", "Descripción"
    };

    private final DefaultTableModel modelo;

    public PanelErrores() {
        super(new BorderLayout());
        modelo = FabricaComponentes.modeloTablaSoloLectura(COLUMNAS);
        JTable tabla = FabricaComponentes.tabla(modelo);
        tabla.getColumnModel().getColumn(0).setMaxWidth(55);
        add(FabricaComponentes.scrollLimpio(tabla), BorderLayout.CENTER);
    }

    public void mostrar(List<ErrorCompilacion> errores) {
        modelo.setRowCount(0);
        if (errores == null) return;
        for (int i = 0; i < errores.size(); i++) {
            ErrorCompilacion e = errores.get(i);
            modelo.addRow(new Object[]{
                    i + 1,
                    e.tipo(),
                    e.archivo() != null ? e.archivo() : "-",
                    e.linea() > 0 ? e.linea() : "-",
                    e.linea() > 0 ? e.columna() : "-",
                    e.descripcion()
            });
        }
    }

    public void limpiar() {
        modelo.setRowCount(0);
    }

}
