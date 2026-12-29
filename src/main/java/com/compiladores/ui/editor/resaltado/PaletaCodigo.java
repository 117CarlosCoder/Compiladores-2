package com.compiladores.ui.editor.resaltado;

import com.compiladores.ui.tema.TemaUi;
import com.formdev.flatlaf.FlatLaf;

import javax.swing.UIManager;
import javax.swing.text.AttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import java.awt.Color;

public final class PaletaCodigo {

    public enum CategoriaEstilo {
        NORMAL,
        PALABRA_CLAVE,
        TIPO,
        FUNCION,
        LITERAL,
        REFERENCIA,
        SECCION,
        COMENTARIO
    }

    private static final AttributeSet ESTILO_PALABRA_CLAVE = crearEstilo("#859900", false);
    private static final AttributeSet ESTILO_TIPO = crearEstilo("#B58900", false);
    private static final AttributeSet ESTILO_FUNCION = crearEstilo("#268BD2", false);
    private static final AttributeSet ESTILO_LITERAL = crearEstilo("#2AA198", false);
    private static final AttributeSet ESTILO_REFERENCIA = crearEstilo("#DC322F", false);
    private static final AttributeSet ESTILO_SECCION = crearEstilo("#CB4B16", false);
    private static final AttributeSet ESTILO_COMENTARIO_OSCURO = crearEstilo("#657B83", true);
    private static final AttributeSet ESTILO_COMENTARIO_CLARO = crearEstilo("#839496", true);

    private PaletaCodigo() {
    }

    public static Color colorFondo() {
        return colorUi("TextArea.background", "TextPane.background",
                FlatLaf.isLafDark() ? Color.decode("#1E1E1E") : Color.WHITE);
    }

    public static Color colorLineaActual() {
        Color fondo = colorFondo();
        return FlatLaf.isLafDark()
                ? mezclar(fondo, Color.WHITE, 0.06f)
                : mezclar(fondo, Color.BLACK, 0.045f);
    }

    public static Color colorSeleccion() {
        return colorUi("TextArea.selectionBackground", "TextPane.selectionBackground",
                FlatLaf.isLafDark() ? Color.decode("#264F78") : Color.decode("#ADD6FF"));
    }

    public static Color colorTextoNormal() {
        return colorUi("TextArea.foreground", "TextPane.foreground", TemaUi.colorTextoPrimario());
    }

    public static Color colorTextoSeleccionado() {
        return colorUi("TextArea.selectionForeground", "TextPane.selectionForeground", colorTextoNormal());
    }

    public static Color colorCursor() {
        return colorUi("TextArea.caretForeground", "TextPane.caretForeground", colorTextoNormal());
    }

    public static Color colorBordeGutter() {
        Color c = UIManager.getColor("Component.borderColor");
        return c != null ? c : new Color(128, 128, 128, 45);
    }

    public static Color colorGutterNormal() {
        return TemaUi.colorTextoSecundario();
    }

    public static Color colorGutterActivo() {
        return TemaUi.colorTextoPrimario();
    }

    public static AttributeSet estilo(CategoriaEstilo categoria) {
        return switch (categoria) {
            case NORMAL -> crearEstilo(colorTextoNormal(), false);
            case PALABRA_CLAVE -> ESTILO_PALABRA_CLAVE;
            case TIPO -> ESTILO_TIPO;
            case FUNCION -> ESTILO_FUNCION;
            case LITERAL -> ESTILO_LITERAL;
            case REFERENCIA -> ESTILO_REFERENCIA;
            case SECCION -> ESTILO_SECCION;
            case COMENTARIO -> FlatLaf.isLafDark() ? ESTILO_COMENTARIO_OSCURO : ESTILO_COMENTARIO_CLARO;
        };
    }

    private static Color colorUi(String clave1, String clave2, Color respaldo) {
        Color c = UIManager.getColor(clave1);
        if (c == null) c = UIManager.getColor(clave2);
        return c != null ? c : respaldo;
    }

    private static AttributeSet crearEstilo(String hex, boolean cursiva) {
        return crearEstilo(Color.decode(hex), cursiva);
    }

    private static AttributeSet crearEstilo(Color color, boolean cursiva) {
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setForeground(attrs, color);
        StyleConstants.setItalic(attrs, cursiva);
        return attrs;
    }

    private static Color mezclar(Color base, Color destino, float factor) {
        int r = Math.clamp(Math.round(base.getRed() + (destino.getRed() - base.getRed()) * factor), 0, 255);
        int g = Math.clamp(Math.round(base.getGreen() + (destino.getGreen() - base.getGreen()) * factor), 0, 255);
        int b = Math.clamp(Math.round(base.getBlue() + (destino.getBlue() - base.getBlue()) * factor), 0, 255);
        return new Color(r, g, b);
    }
}
