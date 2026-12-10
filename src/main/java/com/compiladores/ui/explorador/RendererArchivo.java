package com.compiladores.ui.explorador;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.*;

public class RendererArchivo extends DefaultTreeCellRenderer {

    private static final Border BORDE_SELECCIONADO = BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, TemaUi.VERDE_ACENTO), BorderFactory.createEmptyBorder(0, 6, 0, 8));
    private static final Border BORDE_NORMAL = BorderFactory.createEmptyBorder(0, 9, 0, 8);

    @Override
    public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded, boolean leaf, int row, boolean hasFocus) {
        super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
        setFont(sel ? TemaUi.FUENTE_UI_BOLD : TemaUi.FUENTE_UI);
        Color fg = sel ? getTextSelectionColor() : getTextNonSelectionColor();
        setIcon(FabricaComponentes.icono(leaf ? Feather.FILE_TEXT : Feather.FOLDER, 14, fg != null ? fg : TemaUi.colorTextoSecundario()));
        setIconTextGap(7);
        setBorder(sel ? BORDE_SELECCIONADO : BORDE_NORMAL);
        return this;
    }
}
