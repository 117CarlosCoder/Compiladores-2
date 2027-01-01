package com.compiladores.ui.consola;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import lombok.Getter;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;

public class PanelCodigoGenerado extends JPanel {

    private final String placeholder;
    private final JTextArea areaCodigo;
    private final JLabel lblInfo;
    @Getter
    private String codigoActual = "";

    public PanelCodigoGenerado(String tituloTexto, String placeholder,
                               String textoEjecutar, String textoExportar,
                               Runnable alEjecutar, Runnable alExportar) {
        super(new BorderLayout());
        this.placeholder = placeholder;

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel titulo = new JLabel(tituloTexto);
        titulo.setFont(TemaUi.FUENTE_UI_BOLD);

        lblInfo = new JLabel("0 líneas");
        lblInfo.setFont(TemaUi.FUENTE_UI);
        lblInfo.setEnabled(false);

        barra.add(titulo);
        barra.add(lblInfo);
        barra.add(FabricaComponentes.botonPrimario(textoEjecutar, Feather.PLAY, alEjecutar));
        barra.add(FabricaComponentes.botonSecundario(textoExportar, Feather.DOWNLOAD, alExportar));
        barra.add(FabricaComponentes.botonSecundario("Copiar", Feather.COPY, this::copiar));

        areaCodigo = FabricaComponentes.areaSoloLectura();
        areaCodigo.setText(placeholder);

        add(barra, BorderLayout.NORTH);
        add(FabricaComponentes.scrollLimpio(areaCodigo), BorderLayout.CENTER);
    }

    public void mostrar(String codigo) {
        this.codigoActual = (codigo != null) ? codigo : "";
        if (this.codigoActual.isBlank()) {
            areaCodigo.setText(placeholder);
            lblInfo.setText("0 líneas");
        } else {
            areaCodigo.setText(this.codigoActual);
            areaCodigo.setCaretPosition(0);
            lblInfo.setText(this.codigoActual.lines().count() + " líneas");
        }
    }

    public void limpiar() {
        this.codigoActual = "";
        areaCodigo.setText(placeholder);
        lblInfo.setText("0 líneas");
    }

    private void copiar() {
        if (codigoActual.isBlank()) return;
        areaCodigo.selectAll();
        areaCodigo.copy();
        areaCodigo.select(0, 0);
    }
}
