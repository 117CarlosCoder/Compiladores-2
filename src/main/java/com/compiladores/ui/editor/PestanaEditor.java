package com.compiladores.ui.editor;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import lombok.Getter;
import lombok.Setter;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.BiConsumer;

public class PestanaEditor extends JPanel {

    private static final int TAMANO_BASE = 13;
    private static final int TAMANO_MIN = 9;
    private static final int TAMANO_MAX = 32;

    @Getter
    @Setter
    private File archivo;

    private final JTextArea areaCodigo;
    private final NumeroLinea numeroLinea;
    private final UndoManager undoManager = new UndoManager();
    private int tamanoFuente = TAMANO_BASE;

    @Getter
    private boolean modificado;
    private boolean silenciarCambios;

    private BiConsumer<Integer, Integer> alMoverCursor;
    private Runnable alCambiarModificado;

    public PestanaEditor(File archivo) {
        super(new BorderLayout());
        this.archivo = archivo;

        areaCodigo = new JTextArea();
        areaCodigo.setFont(TemaUi.FUENTE_CODIGO);
        areaCodigo.setTabSize(4);
        areaCodigo.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 12));
        areaCodigo.getDocument().addUndoableEditListener(undoManager);
        areaCodigo.addCaretListener(e -> notificarCursor());
        areaCodigo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { marcarModificado(); }

            @Override
            public void removeUpdate(DocumentEvent e) { marcarModificado(); }

            @Override
            public void changedUpdate(DocumentEvent e) { marcarModificado(); }
        });

        numeroLinea = new NumeroLinea(areaCodigo);
        BarraBusqueda barraBusqueda = new BarraBusqueda(areaCodigo);

        add(barraBusqueda, BorderLayout.NORTH);

        JScrollPane scroll = FabricaComponentes.scrollLimpio(areaCodigo);
        scroll.setRowHeaderView(numeroLinea);
        add(scroll, BorderLayout.CENTER);

        AtajosEditor.instalar(
                areaCodigo,
                undoManager,
                barraBusqueda,
                delta -> cambiarTamanoFuente(tamanoFuente + delta),
                () -> cambiarTamanoFuente(TAMANO_BASE)
        );
    }

    private void marcarModificado() {
        if (silenciarCambios || modificado) return;
        modificado = true;
        if (alCambiarModificado != null) alCambiarModificado.run();
    }

    private void cambiarTamanoFuente(int nuevoTamano) {
        tamanoFuente = Math.max(TAMANO_MIN, Math.min(TAMANO_MAX, nuevoTamano));
        Font nuevaFuente = new Font(Font.MONOSPACED, Font.PLAIN, tamanoFuente);
        areaCodigo.setFont(nuevaFuente);
        numeroLinea.actualizarFuente(nuevaFuente);
    }

    public void notificarCursor() {
        if (alMoverCursor == null) return;
        try {
            int pos = areaCodigo.getCaretPosition();
            int linea = areaCodigo.getLineOfOffset(pos);
            int columna = pos - areaCodigo.getLineStartOffset(linea);
            alMoverCursor.accept(linea + 1, columna + 1);
        } catch (BadLocationException ignored) {
        }
    }

    public void setAlMoverCursor(BiConsumer<Integer, Integer> listener) {
        this.alMoverCursor = listener;
    }

    public void setAlCambiarModificado(Runnable listener) {
        this.alCambiarModificado = listener;
    }

    public String getCodigo() {
        return areaCodigo.getText();
    }

    public void setCodigo(String texto) {
        silenciarCambios = true;
        try {
            areaCodigo.setText(texto != null ? texto : "");
            areaCodigo.setCaretPosition(0);
            undoManager.discardAllEdits();
            modificado = false;
        } finally {
            silenciarCambios = false;
        }
        if (alCambiarModificado != null) alCambiarModificado.run();
        numeroLinea.sincronizar();
        notificarCursor();
    }

    public void marcarGuardado() {
        if (!modificado) return;
        modificado = false;
        if (alCambiarModificado != null) alCambiarModificado.run();
    }

    public boolean esVaciaSinTitulo() {
        return archivo == null && !modificado && areaCodigo.getText().isEmpty();
    }

    public boolean coincideCon(File otro) {
        if (archivo == null || otro == null) return false;
        return Objects.equals(normalizarRuta(archivo), normalizarRuta(otro));
    }

    public String getTituloPestana() {
        String base = (archivo != null) ? archivo.getName() : "Sin título";
        return modificado ? base + " •" : base;
    }

    public String getTooltipRuta() {
        return (archivo != null) ? archivo.getAbsolutePath() : "Archivo sin guardar";
    }

    public void enfocar() {
        numeroLinea.sincronizar();
        areaCodigo.requestFocusInWindow();
    }

    private static Path normalizarRuta(File f) {
        try {
            return f.toPath().toAbsolutePath().normalize();
        } catch (Exception e) {
            return f.getAbsoluteFile().toPath();
        }
    }
}
