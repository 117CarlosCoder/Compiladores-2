package com.compiladores.ui.consola;

import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.ui.util.FabricaComponentes;
import lombok.Getter;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

@Getter
public class PanelTablaSimbolos extends JPanel {

    private static final String[] COLUMNAS = {
            "Nombre", "Categoría", "Tipo", "Ámbito", "Archivo", "Línea", "Columna", "Posición"
    };

    private final DefaultTableModel modelo;

    public PanelTablaSimbolos() {
        super(new BorderLayout());
        modelo = FabricaComponentes.modeloTablaSoloLectura(COLUMNAS);
        add(FabricaComponentes.scrollLimpio(FabricaComponentes.tabla(modelo)), BorderLayout.CENTER);
    }

    public void mostrar(List<Simbolo> simbolos) {
        modelo.setRowCount(0);
        if (simbolos == null) return;
        for (Simbolo s : simbolos) {
            modelo.addRow(new Object[]{
                    s.getIdentificador(),
                    s.getCategoria().name(),
                    s.getTipo() != null ? s.getTipo().toString() : "-",
                    s.getAmbito(),
                    s.getArchivo() != null ? s.getArchivo() : "-",
                    s.getLinea(),
                    s.getColumna(),
                    s.getPosicion() >= 0 ? s.getPosicion() : "-"
            });
        }
    }

    public void limpiar() {
        modelo.setRowCount(0);
    }

}
