package com.compiladores.graphviz;

import guru.nidi.graphviz.engine.Format;
import guru.nidi.graphviz.engine.Graphviz;
import guru.nidi.graphviz.engine.GraphvizCmdLineEngine;
import guru.nidi.graphviz.engine.GraphvizJdkEngine;

import java.awt.image.BufferedImage;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class RenderizadorGraphviz {

    private static volatile boolean inicializado = false;

    private RenderizadorGraphviz() {
    }

    private static void asegurarMotor() {
        if (inicializado) return;
        synchronized (RenderizadorGraphviz.class) {
            if (inicializado) return;
            System.setProperty("polyglot.engine.WarnInterpreterOnly", "false");
            silenciarLogsExternos();
            // Prioridad: 1) dot nativo si existe (rápido), 2) motor GraalJS embebido vía Maven (sin instalar Graphviz)
            Graphviz.useEngine(new GraphvizCmdLineEngine(), new GraphvizJdkEngine());
            inicializado = true;
        }
    }

    public static BufferedImage renderizarImagen(String codigoDot) {
        if (codigoDot == null || codigoDot.isBlank()) return null;
        asegurarMotor();
        return Graphviz.fromString(codigoDot).render(Format.PNG).toImage();
    }

    public static String renderizarSvg(String codigoDot) {
        if (codigoDot == null || codigoDot.isBlank()) return "";
        asegurarMotor();
        return Graphviz.fromString(codigoDot).render(Format.SVG).toString();
    }

    private static void silenciarLogsExternos() {
        try {
            Logger.getLogger("com.kitfox.svg.Text").setLevel(Level.OFF);
            Logger.getLogger("com.kitfox.svg").setLevel(Level.OFF);
            Logger.getLogger("svgSalamandeLogger").setLevel(Level.OFF);
        } catch (Throwable ignored) {
        }
    }
}
