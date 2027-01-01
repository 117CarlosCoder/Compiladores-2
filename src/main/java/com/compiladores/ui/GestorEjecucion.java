package com.compiladores.ui;

import com.compiladores.c3d.ejecucion.EjecutorC;
import com.compiladores.riscv.ejecucion.EjecutorRiscV;
import com.compiladores.ui.barra.BarraEstado;
import com.compiladores.ui.consola.PanelInferior;
import com.compiladores.ui.tema.TemaUi;

import javax.swing.*;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

public class GestorEjecucion {

    private final PanelInferior panelInferior;
    private final BarraEstado barraEstado;
    private final Runnable alMostrarConsola;

    private volatile EjecutorC.ProcesoC procesoC;
    private volatile EjecutorRiscV.ProcesoRiscV procesoRiscV;
    private volatile boolean detenidoPorUsuario = false;

    public GestorEjecucion(PanelInferior panelInferior, BarraEstado barraEstado, Runnable alMostrarConsola) {
        this.panelInferior = panelInferior;
        this.barraEstado = barraEstado;
        this.alMostrarConsola = alMostrarConsola;
    }

    public boolean estaActivo() {
        return procesoC != null || procesoRiscV != null;
    }

    public void ejecutarC(String codigoC) {
        iniciar(false, codigoC);
    }

    public void ejecutarRiscV(String codigoAsm) {
        iniciar(true, codigoAsm);
    }

    private void iniciar(boolean esRiscV, String codigo) {
        if (codigo == null || codigo.isBlank()) {
            String msg = esRiscV
                    ? "Compila un archivo sin errores antes de ejecutar Assembler RISC-V."
                    : "Compila un archivo sin errores antes de ejecutar el código C3D.";
            barraEstado.setEstado(msg, TemaUi.colorDestructivo());
            return;
        }

        detenerSiActivo();
        detenidoPorUsuario = false;
        alMostrarConsola.run();
        panelInferior.irAConsola();
        panelInferior.mostrarConsola(esRiscV
                ? "[RISC-V] Ensamblando y ejecutando en RARS 1.6...\n"
                : "[C3D] Compilando y ejecutando código C...\n");
        panelInferior.setConsolaEnEjecucion(true);
        barraEstado.setEstado(esRiscV ? "Ejecutando RISC-V (RARS)..." : "Ejecutando código C3D...", TemaUi.VERDE_ACENTO);

        String nombreHilo = esRiscV ? "ejecutor-riscv" : "ejecutor-c3d";
        Thread hilo = new Thread(() -> ejecutarEnFondo(esRiscV, codigo), nombreHilo);
        hilo.setDaemon(true);
        hilo.start();
    }

    public void detener() {
        if (!estaActivo()) {
            barraEstado.setEstado("No hay ninguna ejecución activa.", null);
            return;
        }
        boolean eraRiscV = procesoRiscV != null;
        detenidoPorUsuario = true;
        cerrarProcesos();
        SwingUtilities.invokeLater(() -> {
            panelInferior.setConsolaEnEjecucion(false);
            panelInferior.agregarConsola(eraRiscV
                    ? "\n[DETENIDO] Ejecución RISC-V interrumpida por el usuario.\n"
                    : "\n[DETENIDO] Ejecución interrumpida por el usuario.\n");
            barraEstado.setEstado(eraRiscV ? "Ejecución RISC-V detenida." : "Ejecución detenida.", TemaUi.colorDestructivo());
        });
    }

    public void detenerSiActivo() {
        if (estaActivo()) {
            detenidoPorUsuario = true;
            cerrarProcesos();
            SwingUtilities.invokeLater(() -> panelInferior.setConsolaEnEjecucion(false));
        }
    }

    public void enviarEntrada(String linea) {
        EjecutorC.ProcesoC c = procesoC;
        EjecutorRiscV.ProcesoRiscV rv = procesoRiscV;
        try {
            if (c != null) c.escribirLineaStdin(linea);
            else if (rv != null) rv.escribirLineaStdin(linea);
        } catch (IOException ex) {
            panelInferior.agregarConsola("[ERROR stdin] " + ex.getMessage() + "\n");
        }
    }

    private void cerrarProcesos() {
        EjecutorC.ProcesoC c = procesoC;
        if (c != null) {
            c.detener();
            procesoC = null;
        }
        EjecutorRiscV.ProcesoRiscV rv = procesoRiscV;
        if (rv != null) {
            rv.detener();
            procesoRiscV = null;
        }
    }

    private void ejecutarEnFondo(boolean esRiscV, String codigo) {
        EjecutorC.ProcesoC procC = null;
        EjecutorRiscV.ProcesoRiscV procRv = null;
        String etiqueta = esRiscV ? "RISC-V" : "C3D";
        try {
            Process proceso;
            String motor;
            if (esRiscV) {
                procRv = EjecutorRiscV.iniciarInteractivo(codigo);
                procesoRiscV = procRv;
                proceso = procRv.getProceso();
                motor = "RARS 1.6";
                SwingUtilities.invokeLater(() ->
                        panelInferior.agregarConsola("[OK] Simulador: RARS 1.6 (RV32IMF)\n----------------------------------------\n"));
            } else {
                procC = EjecutorC.iniciarInteractivo(codigo);
                procesoC = procC;
                proceso = procC.getProceso();
                motor = procC.getMotorUsado();
                SwingUtilities.invokeLater(() ->
                        panelInferior.agregarConsola("[OK] Motor: " + motor + "\n----------------------------------------\n"));
            }

            try (Reader reader = new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8)) {
                char[] buf = new char[256];
                int leidos;
                while ((leidos = reader.read(buf)) != -1) {
                    String trozo = new String(buf, 0, leidos);
                    SwingUtilities.invokeLater(() -> panelInferior.agregarConsola(trozo));
                }
            }

            int exitCode = proceso.waitFor();
            if (!detenidoPorUsuario) {
                String finTag = esRiscV ? "RARS terminado" : "Proceso terminado";
                SwingUtilities.invokeLater(() -> {
                    panelInferior.setConsolaEnEjecucion(false);
                    panelInferior.agregarConsola("\n----------------------------------------\n[FIN] " + finTag + " (código " + exitCode + ").\n");
                    if (exitCode == 0) {
                        barraEstado.setEstado("Ejecución " + etiqueta + " finalizada — " + motor, TemaUi.VERDE_ACENTO);
                    } else {
                        barraEstado.setEstado("Ejecución " + etiqueta + " terminó con código " + exitCode, TemaUi.colorDestructivo());
                    }
                });
            }
        } catch (Exception ex) {
            if (!detenidoPorUsuario) {
                String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                SwingUtilities.invokeLater(() -> {
                    panelInferior.setConsolaEnEjecucion(false);
                    panelInferior.agregarConsola("\n[ERROR] " + msg + "\n");
                    barraEstado.setEstado("Error al ejecutar " + etiqueta + ".", TemaUi.colorDestructivo());
                });
            }
        } finally {
            if (procC != null) {
                procC.limpiarTemporales();
                if (procesoC == procC) procesoC = null;
            }
            if (procRv != null) {
                procRv.limpiarTemporal();
                if (procesoRiscV == procRv) procesoRiscV = null;
            }
        }
    }
}
