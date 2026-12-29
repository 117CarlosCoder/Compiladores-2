package com.compiladores.ui.consola;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class PanelConsola extends JPanel {

    private final JTextArea area;
    private final JPanel barraEntrada;
    private final JTextField campoEntrada;
    private Consumer<String> alEnviarEntrada;

    public PanelConsola() {
        super(new BorderLayout());
        area = FabricaComponentes.areaSoloLectura();
        add(FabricaComponentes.scrollLimpio(area), BorderLayout.CENTER);

        barraEntrada = new JPanel(new BorderLayout(6, 0));
        barraEntrada.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        barraEntrada.putClientProperty(FlatClientProperties.STYLE, "border: 1,0,0,0,$Component.borderColor");

        JLabel lblPrompt = new JLabel("Entrada (stdin) >");
        lblPrompt.setFont(TemaUi.FUENTE_CODIGO);
        lblPrompt.setForeground(TemaUi.VERDE_ACENTO);

        campoEntrada = new JTextField();
        campoEntrada.setFont(TemaUi.FUENTE_CODIGO);
        campoEntrada.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Escribe un valor y presiona Enter...");
        campoEntrada.addActionListener(e -> enviarEntrada());

        JButton btnEnviar = FabricaComponentes.botonSecundario("Enviar", Feather.ARROW_RIGHT, this::enviarEntrada);

        barraEntrada.add(lblPrompt, BorderLayout.WEST);
        barraEntrada.add(campoEntrada, BorderLayout.CENTER);
        barraEntrada.add(btnEnviar, BorderLayout.EAST);
        barraEntrada.setVisible(false);

        add(barraEntrada, BorderLayout.SOUTH);
    }

    public void mostrar(String texto) {
        area.setText(texto != null ? texto : "");
        area.setCaretPosition(0);
    }

    public void agregar(String texto) {
        if (texto == null || texto.isEmpty()) return;
        area.append(texto);
        area.setCaretPosition(area.getDocument().getLength());
    }

    public void limpiar() {
        area.setText("");
        campoEntrada.setText("");
    }

    public void setAlEnviarEntrada(Consumer<String> listener) {
        this.alEnviarEntrada = listener;
    }

    public void setModoEjecucion(boolean activo) {
        barraEntrada.setVisible(activo);
        campoEntrada.setEnabled(activo);
        if (activo) {
            campoEntrada.setText("");
            campoEntrada.requestFocusInWindow();
        }
        revalidate();
        repaint();
    }

    private void enviarEntrada() {
        if (alEnviarEntrada == null) return;
        String texto = campoEntrada.getText();
        campoEntrada.setText("");
        agregar("> " + texto + "\n");
        alEnviarEntrada.accept(texto);
    }
}
