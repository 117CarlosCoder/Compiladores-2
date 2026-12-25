package com.compiladores.ui.tema;

import com.formdev.flatlaf.*;
import com.formdev.flatlaf.intellijthemes.FlatAllIJThemes;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.themes.FlatMacLightLaf;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

public final class TemaUi {

    public static final Color VERDE_ACENTO = Color.decode("#16A34A");
    public static final Color ROJO_DESTRUCTIVO = Color.decode("#DC2626");
    public static final Color ROJO_DESTRUCTIVO_OSCURO = Color.decode("#F87171");

    public static final Font FUENTE_UI = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font FUENTE_UI_BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 12);
    public static final Font FUENTE_CODIGO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    public static final String TEMA_POR_DEFECTO = "macOS Oscuro (FlatMacDark)";

    private static final Map<String, Runnable> TEMAS = new LinkedHashMap<>();

    static {
        // Temas núcleo de FlatLaf (el tema por defecto va primero para coincidir con selectorTema)
        TEMAS.put(TEMA_POR_DEFECTO, FlatMacDarkLaf::setup);
        TEMAS.put("Papel Claro (FlatMacLight)", FlatMacLightLaf::setup);
        TEMAS.put("Flat Light", FlatLightLaf::setup);
        TEMAS.put("Flat Dark", FlatDarkLaf::setup);
        TEMAS.put("Flat IntelliJ", FlatIntelliJLaf::setup);
        TEMAS.put("Flat Darcula", FlatDarculaLaf::setup);

        // Todos los temas incluidos en flatlaf-intellij-themes
        for (FlatAllIJThemes.FlatIJLookAndFeelInfo info : FlatAllIJThemes.INFOS) {
            TEMAS.put(info.getName(), () -> instalarPorClase(info.getClassName()));
        }
    }

    private TemaUi() {
    }

    public static void aplicarTema() {
        FlatLaf.registerCustomDefaultsSource("com.compiladores.ui.tema");
        FlatMacDarkLaf.setup();
        JFrame.setDefaultLookAndFeelDecorated(true);
        JDialog.setDefaultLookAndFeelDecorated(true);
    }

    public static String[] nombresTemas() {
        return TEMAS.keySet().toArray(new String[0]);
    }

    public static void cambiarTema(String nombre) {
        Runnable setup = TEMAS.get(nombre);
        if (setup != null) {
            setup.run();
            FlatLaf.updateUI();
        }
    }

    private static void instalarPorClase(String className) {
        try {
            UIManager.setLookAndFeel(className);
        } catch (Exception e) {
            System.err.println("No se pudo cargar el tema " + className + ": " + e.getMessage());
        }
    }

    public static Color colorTextoPrimario() {
        Color c = UIManager.getColor("Label.foreground");
        return c != null ? c : Color.DARK_GRAY;
    }

    public static Color colorTextoSecundario() {
        Color c = UIManager.getColor("Label.disabledForeground");
        return c != null ? c : Color.GRAY;
    }

    public static Color colorDestructivo() {
        return FlatLaf.isLafDark() ? ROJO_DESTRUCTIVO_OSCURO : ROJO_DESTRUCTIVO;
    }
}
