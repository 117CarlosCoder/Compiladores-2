package com.compiladores.ui.editor;

import com.compiladores.ui.util.AtajosUi;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.undo.UndoManager;
import java.util.function.IntConsumer;

public final class AtajosEditor {

    private AtajosEditor() {
    }

    public static void instalar(JTextArea areaCodigo, UndoManager undoManager,
                                BarraBusqueda barraBusqueda, IntConsumer alCambiarZoom, Runnable alResetZoom) {
        int foco = JComponent.WHEN_FOCUSED;

        AtajosUi.registrar(areaCodigo, foco, "deshacer", () -> {
            if (undoManager.canUndo()) undoManager.undo();
        }, "ctrl Z");

        AtajosUi.registrar(areaCodigo, foco, "rehacer", () -> {
            if (undoManager.canRedo()) undoManager.redo();
        }, "ctrl Y", "ctrl shift Z");

        AtajosUi.registrar(areaCodigo, foco, "cortarInteligente", () -> cortarLineaOSeleccion(areaCodigo), "ctrl X");
        AtajosUi.registrar(areaCodigo, foco, "buscar", barraBusqueda::abrir, "ctrl F");

        AtajosUi.registrar(areaCodigo, foco, "zoomMas", () -> alCambiarZoom.accept(1),
                "ctrl PLUS", "ctrl EQUALS", "ctrl ADD");
        AtajosUi.registrar(areaCodigo, foco, "zoomMenos", () -> alCambiarZoom.accept(-1),
                "ctrl MINUS", "ctrl SUBTRACT");
        AtajosUi.registrar(areaCodigo, foco, "zoomReset", alResetZoom,
                "ctrl 0", "ctrl NUMPAD0");
    }

    private static void cortarLineaOSeleccion(JTextArea area) {
        if (area.getSelectedText() == null) {
            try {
                int linea = area.getLineOfOffset(area.getCaretPosition());
                area.select(area.getLineStartOffset(linea), area.getLineEndOffset(linea));
            } catch (BadLocationException ignored) {
            }
        }
        area.cut();
    }
}
