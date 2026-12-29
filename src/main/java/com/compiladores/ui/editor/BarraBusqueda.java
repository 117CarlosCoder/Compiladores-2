package com.compiladores.ui.editor;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;

public class BarraBusqueda extends JPanel {

    private final AreaCodigo editor;
    private final JTextField campoTexto;
    private final JLabel etiquetaResultado;

    public BarraBusqueda(AreaCodigo editor) {
        super(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        this.editor = editor;
        setVisible(false);
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")));

        campoTexto = new JTextField(20);
        campoTexto.setFont(TemaUi.FUENTE_UI);
        campoTexto.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Buscar en el archivo...");
        campoTexto.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    buscar(!e.isShiftDown(), false);
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    cerrar();
                }
            }
        });
        campoTexto.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { buscar(true, true); }
            @Override public void removeUpdate(DocumentEvent e) { buscar(true, true); }
            @Override public void changedUpdate(DocumentEvent e) { buscar(true, true); }
        });

        etiquetaResultado = new JLabel("");
        etiquetaResultado.setFont(TemaUi.FUENTE_UI);
        etiquetaResultado.setEnabled(false);

        add(campoTexto);
        add(etiquetaResultado);
        add(FabricaComponentes.botonSecundario("Anterior", Feather.CHEVRON_UP, () -> buscar(false, false)));
        add(FabricaComponentes.botonSecundario("Siguiente", Feather.CHEVRON_DOWN, () -> buscar(true, false)));
        add(FabricaComponentes.botonSecundario("", Feather.X, this::cerrar));
    }

    public void abrir() {
        String seleccion = editor.getSelectedText();
        if (seleccion != null && !seleccion.isEmpty() && !seleccion.contains("\n")) {
            campoTexto.setText(seleccion);
        }
        setVisible(true);
        campoTexto.requestFocusInWindow();
        campoTexto.selectAll();
        if (!campoTexto.getText().isEmpty()) {
            buscar(true, true);
        }
    }

    public void cerrar() {
        setVisible(false);
        etiquetaResultado.setText("");
        editor.requestFocusInWindow();
    }

    private void buscar(boolean haciaAdelante, boolean desdeInicio) {
        String consulta = campoTexto.getText();
        if (consulta.isEmpty()) {
            etiquetaResultado.setText("");
            return;
        }

        String texto = editor.getTextoDocumento().toLowerCase();
        String objetivo = consulta.toLowerCase();
        int idx;

        if (desdeInicio) {
            idx = texto.indexOf(objetivo, 0);
        } else if (haciaAdelante) {
            int inicio = editor.getSelectionEnd();
            idx = texto.indexOf(objetivo, inicio);
            if (idx == -1) {
                idx = texto.indexOf(objetivo, 0);
            }
        } else {
            int inicio = editor.getSelectionStart() - 1;
            idx = inicio >= 0 ? texto.lastIndexOf(objetivo, inicio) : -1;
            if (idx == -1) {
                idx = texto.lastIndexOf(objetivo);
            }
        }

        if (idx != -1) {
            editor.select(idx, idx + consulta.length());
            editor.getCaret().setSelectionVisible(true);
            desplazarHacia(idx);
            etiquetaResultado.setText(contarCoincidencia(texto, objetivo, idx));
        } else {
            etiquetaResultado.setText("Sin resultados");
        }
    }

    private void desplazarHacia(int posicion) {
        try {
            Rectangle2D rect = editor.modelToView2D(posicion);
            if (rect != null) {
                editor.scrollRectToVisible(rect.getBounds());
            }
        } catch (Exception ignored) {
        }
    }

    private String contarCoincidencia(String texto, String objetivo, int idxActual) {
        int total = 0;
        int actual = 0;
        int pos = 0;
        while ((pos = texto.indexOf(objetivo, pos)) != -1) {
            total++;
            if (pos == idxActual) {
                actual = total;
            }
            pos += objetivo.length();
        }
        return actual + " / " + total;
    }
}
