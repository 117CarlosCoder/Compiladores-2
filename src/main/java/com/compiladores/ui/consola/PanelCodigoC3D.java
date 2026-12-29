package com.compiladores.ui.consola;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import lombok.Getter;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;

public class PanelCodigoC3D extends JPanel {

    private static final String PLACEHOLDER = "// Compila un archivo sin errores para generar el Código de Tres Direcciones (C).";

    private final JTextArea areaCodigo;
    private final JLabel lblInfo;
    @Getter
    private String codigoActual = "";

    public PanelCodigoC3D(Runnable alEjecutarC, Runnable alExportarC) {
        super(new BorderLayout());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel titulo = new JLabel("Código de Tres Direcciones (C)");
        titulo.setFont(TemaUi.FUENTE_UI_BOLD);

        lblInfo = new JLabel("0 líneas");
        lblInfo.setFont(TemaUi.FUENTE_UI);
        lblInfo.setEnabled(false);

        barra.add(titulo);
        barra.add(lblInfo);
        barra.add(FabricaComponentes.botonPrimario("Ejecutar C", Feather.PLAY, alEjecutarC));
        barra.add(FabricaComponentes.botonSecundario("Exportar .c", Feather.DOWNLOAD, alExportarC));
        barra.add(FabricaComponentes.botonSecundario("Copiar", Feather.COPY, this::copiar));

        areaCodigo = FabricaComponentes.areaSoloLectura();
        areaCodigo.setText(PLACEHOLDER);

        add(barra, BorderLayout.NORTH);
        add(FabricaComponentes.scrollLimpio(areaCodigo), BorderLayout.CENTER);
    }

    public void mostrar(String codigo) {
        this.codigoActual = (codigo != null) ? codigo : "";
        if (this.codigoActual.isBlank()) {
            areaCodigo.setText(PLACEHOLDER);
            lblInfo.setText("0 líneas");
        } else {
            areaCodigo.setText(this.codigoActual);
            areaCodigo.setCaretPosition(0);
            lblInfo.setText(this.codigoActual.lines().count() + " líneas");
        }
    }

    public void limpiar() {
        this.codigoActual = "";
        areaCodigo.setText(PLACEHOLDER);
        lblInfo.setText("0 líneas");
    }

    private void copiar() {
        if (codigoActual.isBlank()) return;
        areaCodigo.selectAll();
        areaCodigo.copy();
        areaCodigo.select(0, 0);
    }
}
