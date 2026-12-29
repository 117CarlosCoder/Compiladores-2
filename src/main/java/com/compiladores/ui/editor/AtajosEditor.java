package com.compiladores.ui.editor;

import com.compiladores.ui.util.AtajosUi;

import javax.swing.*;
import javax.swing.undo.UndoManager;
import java.util.function.IntConsumer;

public final class AtajosEditor {

    private AtajosEditor() {
    }

    public static void instalar(AreaCodigo areaCodigo, UndoManager undoManager,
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

    private static void cortarLineaOSeleccion(AreaCodigo area) {
        if (area.getSelectedText() == null) {
            int linea = area.getLineaDePosicion(area.getCaretPosition());
            area.select(area.getInicioLinea(linea), area.getFinLinea(linea));
        }
        area.cut();
    }
}
