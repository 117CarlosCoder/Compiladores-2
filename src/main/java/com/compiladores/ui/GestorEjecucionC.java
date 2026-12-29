package com.compiladores.ui;

import com.compiladores.c3d.ejecucion.EjecutorC;
import com.compiladores.ui.barra.BarraEstado;
import com.compiladores.ui.consola.PanelInferior;
import com.compiladores.ui.tema.TemaUi;

import javax.swing.*;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

public class GestorEjecucionC {

    private final PanelInferior panelInferior;
    private final BarraEstado barraEstado;
    private final Runnable alMostrarConsola;

    private volatile EjecutorC.ProcesoC procesoActivo;
    private final AtomicBoolean detenidoPorUsuario = new AtomicBoolean(false);

    public GestorEjecucionC(PanelInferior panelInferior, BarraEstado barraEstado, Runnable alMostrarConsola) {
        this.panelInferior = panelInferior;
        this.barraEstado = barraEstado;
        this.alMostrarConsola = alMostrarConsola;
    }

    public boolean estaActivo() {
        return procesoActivo != null;
    }

    public void ejecutar(String codigoC) {
        if (codigoC == null || codigoC.isBlank()) {
            barraEstado.setEstado("Compila un archivo sin errores antes de ejecutar el código C3D.", TemaUi.colorDestructivo());
            return;
        }

        detenerSiActivo();
        detenidoPorUsuario.set(false);
        alMostrarConsola.run();
        panelInferior.irAConsola();
        panelInferior.mostrarConsola("[C3D] Compilando y ejecutando código C...\n");
        panelInferior.setConsolaEnEjecucion(true);
        barraEstado.setEstado("Ejecutando código C3D...", TemaUi.VERDE_ACENTO);

        Thread hilo = new Thread(() -> ejecutarEnFondo(codigoC), "ejecutor-c3d");
        hilo.setDaemon(true);
        hilo.start();
    }

    public void detener() {
        EjecutorC.ProcesoC actual = procesoActivo;
        if (actual == null) {
            barraEstado.setEstado("No hay ninguna ejecución activa.", null);
            return;
        }
        detenidoPorUsuario.set(true);
        actual.detener();
        procesoActivo = null;
        SwingUtilities.invokeLater(() -> {
            panelInferior.setConsolaEnEjecucion(false);
            panelInferior.agregarConsola("\n[DETENIDO] Ejecución interrumpida por el usuario.\n");
            barraEstado.setEstado("Ejecución detenida.", TemaUi.colorDestructivo());
        });
    }

    public void detenerSiActivo() {
        EjecutorC.ProcesoC actual = procesoActivo;
        if (actual != null) {
            detenidoPorUsuario.set(true);
            actual.detener();
            procesoActivo = null;
            SwingUtilities.invokeLater(() -> panelInferior.setConsolaEnEjecucion(false));
        }
    }

    public void enviarEntrada(String linea) {
        EjecutorC.ProcesoC actual = procesoActivo;
        if (actual == null) return;
        try {
            actual.escribirLineaStdin(linea);
        } catch (IOException ex) {
            panelInferior.agregarConsola("[ERROR stdin] " + ex.getMessage() + "\n");
        }
    }

    private void ejecutarEnFondo(String codigoC) {
        EjecutorC.ProcesoC proc = null;
        try {
            proc = EjecutorC.iniciarInteractivo(codigoC);
            procesoActivo = proc;

            String motor = proc.getMotorUsado();
            SwingUtilities.invokeLater(() ->
                    panelInferior.agregarConsola("[OK] Motor: " + motor + "\n----------------------------------------\n"));

            try (Reader reader = new InputStreamReader(proc.getProceso().getInputStream(), StandardCharsets.UTF_8)) {
                char[] buf = new char[256];
                int leidos;
                while ((leidos = reader.read(buf)) != -1) {
                    String trozo = new String(buf, 0, leidos);
                    SwingUtilities.invokeLater(() -> panelInferior.agregarConsola(trozo));
                }
            }

            int exitCode = proc.getProceso().waitFor();
            if (!detenidoPorUsuario.get()) {
                SwingUtilities.invokeLater(() -> {
                    panelInferior.setConsolaEnEjecucion(false);
                    panelInferior.agregarConsola("\n----------------------------------------\n[FIN] Proceso terminado (código " + exitCode + ").\n");
                    if (exitCode == 0) {
                        barraEstado.setEstado("Ejecución C3D finalizada — " + motor, TemaUi.VERDE_ACENTO);
                    } else {
                        barraEstado.setEstado("Ejecución C3D terminó con código " + exitCode, TemaUi.colorDestructivo());
                    }
                });
            }
        } catch (Exception ex) {
            if (!detenidoPorUsuario.get()) {
                String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                SwingUtilities.invokeLater(() -> {
                    panelInferior.setConsolaEnEjecucion(false);
                    panelInferior.agregarConsola("\n[ERROR] " + msg + "\n");
                    barraEstado.setEstado("Error al ejecutar código C3D.", TemaUi.colorDestructivo());
                });
            }
        } finally {
            if (proc != null) {
                proc.limpiarTemporales();
                if (procesoActivo == proc) {
                    procesoActivo = null;
                }
            }
        }
    }
}
