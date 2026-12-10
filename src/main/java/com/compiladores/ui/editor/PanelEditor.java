package com.compiladores.ui.editor;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.util.function.BiConsumer;

public class PanelEditor extends JPanel {

    private static final int TAMANO_BASE = 13;
    private static final int TAMANO_MIN = 9;
    private static final int TAMANO_MAX = 32;

    private final JLabel etiquetaPestana;
    private final JTextArea areaCodigo;
    private final NumeroLinea numeroLinea;
    private final UndoManager undoManager = new UndoManager();
    private int tamanoFuente = TAMANO_BASE;
    private BiConsumer<Integer, Integer> alMoverCursor;

    public PanelEditor() {
        super(new BorderLayout());

        areaCodigo = new JTextArea();
        areaCodigo.setFont(TemaUi.FUENTE_CODIGO);
        areaCodigo.setTabSize(4);
        areaCodigo.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 12));
        areaCodigo.getDocument().addUndoableEditListener(undoManager);
        areaCodigo.addCaretListener(e -> notificarCursor());

        numeroLinea = new NumeroLinea(areaCodigo);
        BarraBusqueda barraBusqueda = new BarraBusqueda(areaCodigo);

        JPanel barraPestana = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        etiquetaPestana = new JLabel("Editor — Sin título", FabricaComponentes.icono(Feather.FILE_TEXT), SwingConstants.LEFT);
        etiquetaPestana.setIconTextGap(7);
        etiquetaPestana.setFont(TemaUi.FUENTE_UI_BOLD);
        etiquetaPestana.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        barraPestana.add(etiquetaPestana);

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(barraPestana, BorderLayout.NORTH);
        cabecera.add(barraBusqueda, BorderLayout.SOUTH);
        add(cabecera, BorderLayout.NORTH);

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

    private void cambiarTamanoFuente(int nuevoTamano) {
        tamanoFuente = Math.max(TAMANO_MIN, Math.min(TAMANO_MAX, nuevoTamano));
        Font nuevaFuente = new Font(Font.MONOSPACED, Font.PLAIN, tamanoFuente);
        areaCodigo.setFont(nuevaFuente);
        numeroLinea.actualizarFuente(nuevaFuente);
    }

    private void notificarCursor() {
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
        notificarCursor();
    }

    public String getCodigo() {
        return areaCodigo.getText();
    }

    public void setCodigo(String texto) {
        areaCodigo.setText(texto != null ? texto : "");
        areaCodigo.setCaretPosition(0);
        undoManager.discardAllEdits();
        notificarCursor();
    }

    public void setNombreArchivo(String nombre) {
        etiquetaPestana.setText("Editor — " + nombre);
    }
}
