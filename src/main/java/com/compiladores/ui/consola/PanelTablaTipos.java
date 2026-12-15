package com.compiladores.ui.consola;

import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.TipoBase;
import com.compiladores.ui.util.FabricaComponentes;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class PanelTablaTipos extends JPanel {

    private static final String[] COLUMNAS = {
            "Tipo", "Categoría", "Equivalencias / Origen", "Archivo", "Línea"
    };

    private final DefaultTableModel modelo;

    public PanelTablaTipos() {
        super(new BorderLayout());
        modelo = FabricaComponentes.modeloTablaSoloLectura(COLUMNAS);
        cargarPrimitivos();
        add(FabricaComponentes.scrollLimpio(FabricaComponentes.tabla(modelo)), BorderLayout.CENTER);
    }

    public void cargarPrimitivos() {
        modelo.setRowCount(0);
        for (TipoBase tipo : TipoBase.values()) {
            if (tipo.isPrimitivo()) {
                modelo.addRow(new Object[]{tipo.name(), "PRIMITIVO", tipo.getEquivalencias(), "Sistema", "-"});
            }
        }
    }

    public void mostrarDesdeSimbolos(List<Simbolo> simbolos) {
        cargarPrimitivos();
        if (simbolos == null) return;
        for (Simbolo s : simbolos) {
            if (s.getCategoria() == CategoriaSimbolo.CLASE || s.getCategoria() == CategoriaSimbolo.ESTRUCTURA) {
                modelo.addRow(new Object[]{
                        s.getNombre(),
                        s.getCategoria().name(),
                        s.getCategoria() == CategoriaSimbolo.CLASE ? "Clase (Zetariano)" : "Estructura (Y?)",
                        s.getArchivo() != null ? s.getArchivo() : "-",
                        s.getLinea()
                });
            }
        }
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }
}
