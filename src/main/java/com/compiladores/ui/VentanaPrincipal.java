package com.compiladores.ui;

import com.compiladores.servicio.Compilador;
import com.compiladores.servicio.Lenguaje;
import com.compiladores.servicio.modelo.ResultadoCompilacion;
import com.compiladores.ui.barra.BarraEstado;
import com.compiladores.ui.barra.BarraSuperior;
import com.compiladores.ui.consola.PanelInferior;
import com.compiladores.ui.dialogos.DialogoReportes;
import com.compiladores.ui.dialogos.GestorArchivosUi;
import com.compiladores.ui.editor.PanelEditor;
import com.compiladores.ui.explorador.MenuContextualExplorador;
import com.compiladores.ui.explorador.PanelExplorador;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.AtajosUi;
import com.compiladores.ui.util.FabricaComponentes;

import javax.swing.*;
import java.awt.*;
import java.io.File;

public class VentanaPrincipal extends JFrame {

    private final BarraSuperior barraSuperior;
    private final PanelExplorador panelExplorador;
    private final PanelEditor panelEditor;
    private final PanelInferior panelInferior;
    private final BarraEstado barraEstado;
    private final GestorArchivosUi gestorArchivos;
    private final Compilador compilador = new Compilador();
    private String ultimaTraza = "Compila un archivo para ver la traza paso a paso del análisis semántico.";

    public VentanaPrincipal() {
        super("Compiladores 2 — Entorno de Compilación");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1340, 780);
        setMinimumSize(new Dimension(1020, 580));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        panelEditor = new PanelEditor();
        barraEstado = new BarraEstado();
        panelEditor.setAlMoverCursor(barraEstado::setPosicionCursor);

        panelInferior = new PanelInferior(
                () -> gestorArchivos().avisoPendiente("Exportar Código C3D (.c)"),
                () -> gestorArchivos().avisoPendiente("Exportar Assembler RISC-V (.s)"),
                () -> gestorArchivos().avisoPendiente("Exportar AST (.dot)"),
                () -> gestorArchivos().avisoPendiente("Exportar AST (.svg)")
        );

        barraSuperior = new BarraSuperior(new BarraSuperior.AccionesBarra(
                this::compilar,
                () -> gestorArchivos().avisoPendiente("Detener ejecución"),
                this::limpiar,
                () -> gestorArchivos().nuevoProyectoDialogo(),
                () -> gestorArchivos().abrirArchivoDialogo(),
                () -> gestorArchivos().guardarArchivo(),
                () -> gestorArchivos().guardarArchivoComo(),
                () -> gestorArchivos().abrirCarpetaDialogo(),
                () -> gestorArchivos().avisoPendiente("Descargar proyecto en ZIP"),
                () -> DialogoReportes.mostrarTabla(this, "Tabla de Símbolos", panelInferior.getModeloSimbolos()),
                () -> DialogoReportes.mostrarTabla(this, "Catálogo de Tipos", panelInferior.getModeloTipos()),
                () -> DialogoReportes.mostrarTabla(this, "Reporte de Errores", panelInferior.getModeloErrores()),
                () -> DialogoReportes.mostrarTexto(this, "Traza del Análisis Semántico", ultimaTraza)
        ));

        panelExplorador = new PanelExplorador(
                archivo -> gestorArchivos().cargarArchivo(archivo),
                new MenuContextualExplorador.AccionesExplorador(
                        () -> gestorArchivos().nuevoArchivoEnExplorador(),
                        () -> gestorArchivos().nuevaCarpetaEnExplorador(),
                        () -> gestorArchivos().renombrarEnExplorador(),
                        () -> gestorArchivos().eliminarEnExplorador(),
                        () -> gestorArchivos().avisoPendiente("Descargar carpeta en ZIP"),
                        () -> gestorArchivos().avisoPendiente("Abrir en explorador del sistema")
                )
        );

        gestorArchivos = new GestorArchivosUi(this, panelEditor, barraSuperior, panelExplorador, barraEstado);

        JSplitPane splitDerecho = FabricaComponentes.divisor(JSplitPane.VERTICAL_SPLIT, panelEditor, panelInferior, 440, 0.65);
        JSplitPane splitPrincipal = FabricaComponentes.divisor(JSplitPane.HORIZONTAL_SPLIT, panelExplorador, splitDerecho, 240, 0.0);

        add(barraSuperior, BorderLayout.NORTH);
        add(splitPrincipal, BorderLayout.CENTER);
        add(barraEstado, BorderLayout.SOUTH);

        AtajosUi.registrar(getRootPane(), JComponent.WHEN_IN_FOCUSED_WINDOW, "compilar", this::compilar, "ctrl ENTER");
        AtajosUi.registrar(getRootPane(), JComponent.WHEN_IN_FOCUSED_WINDOW, "guardar", gestorArchivos::guardarArchivo, "ctrl S");

        File carpetaEjemplos = new File("ejemplos");
        if (carpetaEjemplos.exists() && carpetaEjemplos.isDirectory()) {
            panelExplorador.cargarCarpeta(carpetaEjemplos);
        }
    }

    private GestorArchivosUi gestorArchivos() {
        return gestorArchivos;
    }

    private void compilar() {
        String codigo = panelEditor.getCodigo();
        if (codigo.trim().isEmpty()) {
            barraEstado.setEstado("Editor vacío. Escribe código o abre un archivo.", TemaUi.ROJO_DESTRUCTIVO);
            return;
        }

        File archivoActual = gestorArchivos.getArchivoActual();
        Lenguaje lenguaje = barraSuperior.getLenguajeSeleccionado();
        String nombre = archivoActual != null ? archivoActual.getName() : "sin_titulo";
        File carpetaArchivo = archivoActual != null ? archivoActual.getParentFile() : null;
        File carpetaRaiz = panelExplorador.getCarpetaRaiz();

        ResultadoCompilacion res = compilador.compilar(codigo, lenguaje, nombre, carpetaArchivo, carpetaRaiz);
        ultimaTraza = res.trazaSemantica();
        panelInferior.mostrarConsola(res.salidaConsola());
        panelInferior.mostrarErrores(res.errores());
        panelInferior.mostrarSimbolos(res.simbolos());

        if (res.exito()) {
            panelInferior.irAConsola();
            barraEstado.setEstado(res.resumenEstado(), TemaUi.VERDE_ACENTO);
        } else {
            panelInferior.irAErrores();
            barraEstado.setEstado(res.resumenEstado(), TemaUi.ROJO_DESTRUCTIVO);
        }
    }

    private void limpiar() {
        panelEditor.setCodigo("");
        panelEditor.setNombreArchivo("Sin título");
        panelInferior.limpiar();
        gestorArchivos.limpiarArchivoActual();
        ultimaTraza = "Compila un archivo para ver la traza paso a paso del análisis semántico.";
        barraEstado.setEstado("Listo.", null);
    }
}
