package com.compiladores.ui.consola;

import com.compiladores.semantico.tabla.CategoriaSimbolo;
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
            "ID", "Nombre", "Categoría", "Tipo", "NumParam", "ListParam", "Dir", "Ámbito"
    };

    private final DefaultTableModel modelo;

    public PanelTablaSimbolos() {
        super(new BorderLayout());
        modelo = FabricaComponentes.modeloTablaSoloLectura(COLUMNAS);
        JTable tabla = FabricaComponentes.tabla(modelo);
        tabla.getColumnModel().getColumn(0).setMaxWidth(55);
        add(FabricaComponentes.scrollLimpio(tabla), BorderLayout.CENTER);
    }

    public void mostrar(List<Simbolo> simbolos) {
        modelo.setRowCount(0);
        if (simbolos == null) return;
        for (Simbolo s : simbolos) {
            boolean esRetorno = s.getCategoria() == CategoriaSimbolo.RETORNO;
            boolean esSubrutina = s.getCategoria() == CategoriaSimbolo.FUNCION
                    || s.getCategoria() == CategoriaSimbolo.METODO
                    || s.getCategoria() == CategoriaSimbolo.CONSTRUCTOR;

            modelo.addRow(new Object[]{
                    s.getId() >= 0 ? s.getId() : "—",
                    s.getNombre(),
                    esRetorno ? "—" : s.getCategoria().name(),
                    esRetorno ? "—" : (s.getTipoId() >= 0 ? s.getTipoId() : "—"),
                    esSubrutina ? s.getIdsTiposParametros().size() : "—",
                    esSubrutina ? s.getIdsTiposParametros().toString() : "—",
                    s.getPosicion() >= 0 ? s.getPosicion() : "—",
                    s.getAmbito()
            });
        }
    }

    public void limpiar() {
        modelo.setRowCount(0);
    }
}
