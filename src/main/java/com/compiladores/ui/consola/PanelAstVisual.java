package com.compiladores.ui.consola;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;

public class PanelAstVisual extends JPanel {

    private final JTextArea areaDot;

    public PanelAstVisual(Runnable alExportarDot, Runnable alExportarSvg) {
        super(new BorderLayout());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel titulo = new JLabel("AST / ParseTree");
        titulo.setFont(TemaUi.FUENTE_UI_BOLD);
        barra.add(titulo);
        barra.add(FabricaComponentes.botonSecundario("Exportar .dot", Feather.DOWNLOAD, alExportarDot));
        barra.add(FabricaComponentes.botonSecundario("Exportar .svg", Feather.IMAGE, alExportarSvg));

        JTabbedPane subPestanas = new JTabbedPane();
        subPestanas.setFont(TemaUi.FUENTE_UI);

        JPanel panelGrafico = FabricaComponentes.panelMensajeCentrado("Próxima fase: visualización gráfica del AST con Graphviz");
        areaDot = FabricaComponentes.areaSoloLectura();
        areaDot.setText("// Próxima fase: aquí se mostrará el código Graphviz (.dot) del ProyectoAST.");

        subPestanas.addTab("Gráfico Visual", FabricaComponentes.icono(Feather.GIT_BRANCH), panelGrafico);
        subPestanas.addTab("Código DOT", FabricaComponentes.icono(Feather.FILE_TEXT), FabricaComponentes.scrollLimpio(areaDot));

        add(barra, BorderLayout.NORTH);
        add(subPestanas, BorderLayout.CENTER);
    }

    public void mostrarDot(String dot) {
        areaDot.setText(dot != null ? dot : "");
        areaDot.setCaretPosition(0);
    }

    public void limpiar() {
        areaDot.setText("");
    }
}
