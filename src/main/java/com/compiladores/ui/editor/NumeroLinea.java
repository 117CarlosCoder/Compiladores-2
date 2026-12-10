package com.compiladores.ui.editor;

import com.compiladores.ui.tema.TemaUi;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class NumeroLinea extends JTextArea implements DocumentListener {

    private final JTextArea editor;

    public NumeroLinea(JTextArea editor) {
        this.editor = editor;
        setEditable(false);
        setFocusable(false);
        setEnabled(false);
        setFont(TemaUi.FUENTE_CODIGO);
        setBorder(new EmptyBorder(8, 12, 8, 10));
        editor.getDocument().addDocumentListener(this);
        actualizar();
    }

    public void actualizarFuente(java.awt.Font nuevaFuente) {
        setFont(nuevaFuente);
        revalidate();
        repaint();
    }

    private void actualizar() {
        int lineas = Math.max(1, editor.getLineCount());
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= lineas; i++) {
            sb.append(i).append("\n");
        }
        setText(sb.toString());
    }

    @Override public void insertUpdate(DocumentEvent e) { actualizar(); }
    @Override public void removeUpdate(DocumentEvent e) { actualizar(); }
    @Override public void changedUpdate(DocumentEvent e) { actualizar(); }
}
