package com.compiladores.ui.consola;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;

public class PanelAssembler extends JPanel {

    private final JTextArea areaCodigo;

    public PanelAssembler(Runnable alExportarAsm) {
        super(new BorderLayout());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel titulo = new JLabel("Assembler RISC-V (.s)");
        titulo.setFont(TemaUi.FUENTE_UI_BOLD);
        barra.add(titulo);
        barra.add(FabricaComponentes.botonSecundario("Exportar .s", Feather.DOWNLOAD, alExportarAsm));
        barra.add(FabricaComponentes.botonSecundario("Copiar", Feather.COPY, this::copiar));

        areaCodigo = FabricaComponentes.areaSoloLectura();
        areaCodigo.setText("# Próxima fase: aquí se mostrará el código Assembler RISC-V (.s) generado.");

        add(barra, BorderLayout.NORTH);
        add(FabricaComponentes.scrollLimpio(areaCodigo), BorderLayout.CENTER);
    }

    public void mostrar(String codigo) {
        areaCodigo.setText(codigo != null ? codigo : "");
        areaCodigo.setCaretPosition(0);
    }

    public void limpiar() {
        areaCodigo.setText("");
    }

    private void copiar() {
        areaCodigo.selectAll();
        areaCodigo.copy();
        areaCodigo.select(0, 0);
    }
}
