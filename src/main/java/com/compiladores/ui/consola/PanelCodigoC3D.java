package com.compiladores.ui.consola;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;

public class PanelCodigoC3D extends JPanel {

    private final JTextArea areaCodigo;

    public PanelCodigoC3D(Runnable alExportarC) {
        super(new BorderLayout());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel titulo = new JLabel("Código de Tres Direcciones (C)");
        titulo.setFont(TemaUi.FUENTE_UI_BOLD);
        barra.add(titulo);
        barra.add(FabricaComponentes.botonSecundario("Exportar .c", Feather.DOWNLOAD, alExportarC));
        barra.add(FabricaComponentes.botonSecundario("Copiar", Feather.COPY, this::copiar));

        areaCodigo = FabricaComponentes.areaSoloLectura();
        areaCodigo.setText("// Próxima fase: aquí se mostrará el Código de Tres Direcciones (C3D) generado.");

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
