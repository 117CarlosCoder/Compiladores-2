package com.compiladores.ui.consola;

import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class PanelInferior extends JPanel {

    private static final String[] COLUMNAS_SIMBOLOS = {
            "Nombre", "Categoría", "Tipo", "Ámbito", "Archivo", "Línea", "Columna", "Posición"
    };

    private final JTabbedPane pestanas;
    private final JTextArea areaConsola;
    private final JTextArea areaErrores;
    private final DefaultTableModel modeloSimbolos;

    public PanelInferior() {
        super(new BorderLayout());

        pestanas = new JTabbedPane();
        pestanas.setFont(TemaUi.FUENTE_UI_BOLD);

        areaConsola = FabricaComponentes.areaSoloLectura();
        areaErrores = FabricaComponentes.areaSoloLectura();

        modeloSimbolos = new DefaultTableModel(COLUMNAS_SIMBOLOS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tablaSimbolos = new JTable(modeloSimbolos);
        tablaSimbolos.setFont(TemaUi.FUENTE_UI);
        tablaSimbolos.getTableHeader().setFont(TemaUi.FUENTE_UI_BOLD);
        tablaSimbolos.setRowHeight(24);
        tablaSimbolos.setShowHorizontalLines(true);
        tablaSimbolos.setFillsViewportHeight(true);

        pestanas.addTab("Consola", FabricaComponentes.icono(Feather.TERMINAL), FabricaComponentes.scrollLimpio(areaConsola));
        pestanas.addTab("Errores", FabricaComponentes.icono(Feather.ALERT_TRIANGLE), FabricaComponentes.scrollLimpio(areaErrores));
        pestanas.addTab("Tabla de Símbolos", FabricaComponentes.icono(Feather.LIST), FabricaComponentes.scrollLimpio(tablaSimbolos));
        pestanas.addTab("Código C3D (C)", FabricaComponentes.icono(Feather.CODE), FabricaComponentes.panelMensajeCentrado("Próxima fase: Código de Tres Direcciones"));
        pestanas.addTab("AST / ParseTree", FabricaComponentes.icono(Feather.GIT_BRANCH), FabricaComponentes.panelMensajeCentrado("Próxima fase: Visualización con Graphviz"));

        add(pestanas, BorderLayout.CENTER);
    }

    public void mostrarConsola(String texto) {
        areaConsola.setText(texto != null ? texto : "");
        areaConsola.setCaretPosition(0);
    }

    public void mostrarErrores(List<String> errores) {
        areaErrores.setText((errores == null || errores.isEmpty())
                ? "Sin errores léxicos ni sintácticos."
                : String.join("\n", errores));
        areaErrores.setCaretPosition(0);
    }

    public void mostrarSimbolos(List<Simbolo> simbolos) {
        modeloSimbolos.setRowCount(0);
        if (simbolos == null) return;
        for (Simbolo s : simbolos) {
            modeloSimbolos.addRow(new Object[]{
                    s.getFirma(),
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
        areaConsola.setText("");
        areaErrores.setText("");
        modeloSimbolos.setRowCount(0);
    }

    public void seleccionarPestana(int indice) {
        pestanas.setSelectedIndex(indice);
    }
}
