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

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class VentanaPrincipal extends JFrame {

    private static final String TITULO_BASE = "Compiladores 2 — Entorno de Compilación";

    private final BarraSuperior barraSuperior;
    private final PanelExplorador panelExplorador;
    private final PanelEditor panelEditor;
    private final PanelInferior panelInferior;
    private final BarraEstado barraEstado;
    private final GestorPanelesUi gestorPaneles;
    private final GestorArchivosUi gestorArchivos;
    private final GestorEjecucion gestorEjecucion;
    private final Compilador compilador = new Compilador();
    private String ultimaTraza = "Compila un archivo para ver la traza paso a paso del análisis semántico.";

    public VentanaPrincipal() {
        super(TITULO_BASE);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1340, 780);
        setMinimumSize(new Dimension(1020, 580));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        panelEditor = new PanelEditor();
        barraEstado = new BarraEstado();
        panelEditor.setAlMoverCursor(barraEstado::setPosicionCursor);

        panelInferior = new PanelInferior(
                this::ejecutarC,
                this::exportarC,
                this::ejecutarRiscV,
                this::exportarAsm,
                this::exportarDot,
                this::exportarSvg
        );

        panelExplorador = new PanelExplorador(
                archivo -> gestorArchivos().cargarArchivo(archivo),
                new MenuContextualExplorador.AccionesExplorador(
                        () -> gestorArchivos().nuevoArchivoEnExplorador(),
                        () -> gestorArchivos().nuevaCarpetaEnExplorador(),
                        () -> gestorArchivos().renombrarEnExplorador(),
                        () -> gestorArchivos().eliminarEnExplorador(),
                        () -> gestorArchivos().descargarSeleccionadoZip()
                )
        );

        gestorPaneles = new GestorPanelesUi(panelExplorador, panelEditor, panelInferior);
        gestorEjecucion = new GestorEjecucion(panelInferior, barraEstado, () -> gestorPaneles.setConsolaVisible(true));
        panelInferior.setAlEnviarEntradaConsola(gestorEjecucion::enviarEntrada);

        barraSuperior = new BarraSuperior(new BarraSuperior.AccionesBarra(
                this::compilar,
                this::detenerEjecucion,
                this::limpiar,
                () -> gestorArchivos().abrirArchivoDialogo(),
                () -> gestorArchivos().guardarArchivo(),
                () -> gestorArchivos().guardarArchivoComo(),
                () -> gestorArchivos().abrirCarpetaDialogo(),
                () -> gestorArchivos().descargarProyectoZip(),
                () -> DialogoReportes.mostrarTabla(this, "Tabla de Símbolos", panelInferior.getModeloSimbolos()),
                () -> DialogoReportes.mostrarTabla(this, "Catálogo de Tipos", panelInferior.getModeloTipos()),
                () -> DialogoReportes.mostrarTabla(this, "Reporte de Errores", panelInferior.getModeloErrores()),
                () -> DialogoReportes.mostrarTexto(this, "Traza del Análisis Semántico", ultimaTraza),
                gestorPaneles::setExploradorVisible,
                gestorPaneles::setEditorVisible,
                gestorPaneles::setConsolaVisible
        ));

        panelExplorador.setAlMinimizar(() -> gestorPaneles.setExploradorVisible(false));
        panelEditor.setAlMinimizar(() -> gestorPaneles.setEditorVisible(false));
        panelInferior.setAlMinimizar(() -> gestorPaneles.setConsolaVisible(false));

        gestorPaneles.setAlCambiarVisibilidad(() -> barraSuperior.actualizarEstadoPaneles(
                gestorPaneles.isExploradorVisible(),
                gestorPaneles.isEditorVisible(),
                gestorPaneles.isConsolaVisible()
        ));

        panelEditor.setAlCambiarArchivoActivo(this::sincronizarArchivoActivo);
        barraSuperior.setAlCambiarLenguaje(panelEditor::setLenguajeActivo);
        panelEditor.setLenguajeActivo(barraSuperior.getLenguajeSeleccionado());

        gestorArchivos = new GestorArchivosUi(
                this, panelEditor, barraSuperior, panelExplorador, barraEstado,
                () -> gestorPaneles.setEditorVisible(true)
        );

        add(barraSuperior, BorderLayout.NORTH);
        add(gestorPaneles.getContenedor(), BorderLayout.CENTER);
        add(barraEstado, BorderLayout.SOUTH);

        JRootPane root = getRootPane();
        int global = JComponent.WHEN_IN_FOCUSED_WINDOW;
        AtajosUi.registrar(root, global, "compilar", this::compilar, "ctrl ENTER");
        AtajosUi.registrar(root, global, "guardar", gestorArchivos::guardarArchivo, "ctrl S");
        AtajosUi.registrar(root, global, "nuevaPestana", this::nuevaPestana, "ctrl N");
        AtajosUi.registrar(root, global, "cerrarPestana", panelEditor::cerrarPestanaActiva, "ctrl W");
        AtajosUi.registrar(root, global, "toggleExplorador", gestorPaneles::alternarExplorador, "ctrl B");
        AtajosUi.registrar(root, global, "toggleEditor", gestorPaneles::alternarEditor, "ctrl E");
        AtajosUi.registrar(root, global, "toggleConsola", gestorPaneles::alternarConsola, "ctrl J");

        File carpetaEjemplos = new File("ejemplos");
        if (carpetaEjemplos.exists() && carpetaEjemplos.isDirectory()) {
            panelExplorador.cargarCarpeta(carpetaEjemplos);
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                detenerTodoSiActivo();
            }
        });
    }

    private GestorArchivosUi gestorArchivos() {
        return gestorArchivos;
    }

    private void nuevaPestana() {
        gestorPaneles.setEditorVisible(true);
        panelEditor.nuevaPestana();
    }

    private void sincronizarArchivoActivo(File archivo) {
        if (archivo != null) {
            barraSuperior.seleccionarLenguajePorExtension(archivo.getName());
            setTitle(archivo.getName() + " — " + TITULO_BASE);
        } else {
            setTitle(TITULO_BASE);
        }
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

        detenerTodoSiActivo();
        ResultadoCompilacion res = compilador.compilar(codigo, lenguaje, nombre, carpetaArchivo, carpetaRaiz);
        ultimaTraza = res.trazaSemantica();
        gestorPaneles.setConsolaVisible(true);
        panelInferior.mostrarConsola(res.salidaConsola());
        panelInferior.mostrarErrores(res.errores());
        panelInferior.mostrarSimbolos(res.simbolos());
        panelInferior.mostrarTipos(res.tipos());
        panelInferior.mostrarCuartetas(res.cuartetas());
        panelInferior.mostrarCodigoC3D(res.codigoC3D());
        panelInferior.mostrarCodigoRiscV(res.codigoRiscV());
        panelInferior.mostrarAst(res.datosAst());

        if (res.exito()) {
            panelInferior.irAConsola();
            barraEstado.setEstado(res.resumenEstado(), TemaUi.VERDE_ACENTO);
        } else {
            panelInferior.irAErrores();
            barraEstado.setEstado(res.resumenEstado(), TemaUi.ROJO_DESTRUCTIVO);
        }
    }

    private void ejecutarC() {
        gestorEjecucion.ejecutarC(panelInferior.getCodigoC3DActual());
    }

    private void ejecutarRiscV() {
        gestorEjecucion.ejecutarRiscV(panelInferior.getCodigoRiscVActual());
    }

    private void detenerEjecucion() {
        gestorEjecucion.detener();
    }

    private void detenerTodoSiActivo() {
        gestorEjecucion.detenerSiActivo();
    }

    private void exportarC() {
        String codigoC = panelInferior.getCodigoC3DActual();
        if (codigoC == null || codigoC.isBlank()) {
            barraEstado.setEstado("Compila un archivo sin errores primero para exportar el .c.", TemaUi.colorDestructivo());
            return;
        }
        guardarArchivoTexto("Exportar Código C3D (.c)", "programa_c3d.c", "Código Fuente C (*.c)", "c", codigoC);
    }

    private void exportarAsm() {
        String codigoAsm = panelInferior.getCodigoRiscVActual();
        if (codigoAsm == null || codigoAsm.isBlank()) {
            barraEstado.setEstado("Compila un archivo sin errores primero para exportar el .s.", TemaUi.colorDestructivo());
            return;
        }
        guardarArchivoTexto("Exportar Assembler RISC-V (.s)", "programa_riscv.s", "Assembler RISC-V (*.s)", "s", codigoAsm);
    }

    private void limpiar() {
        detenerTodoSiActivo();
        panelEditor.limpiarPestanaActiva();
        panelInferior.limpiar();
        ultimaTraza = "Compila un archivo para ver la traza paso a paso del análisis semántico.";
        barraEstado.setEstado("Listo.", null);
    }

    private void exportarDot() {
        String dot = panelInferior.getDotAstActual();
        if (dot == null || dot.isBlank()) {
            barraEstado.setEstado("Compila un archivo primero para exportar el .dot.", TemaUi.colorDestructivo());
            return;
        }
        guardarArchivoTexto("Exportar AST (.dot)", "ast.dot", "Graphviz DOT (*.dot)", "dot", dot);
    }

    private void exportarSvg() {
        String svg = panelInferior.getSvgAstActual();
        if (svg == null || svg.isBlank()) {
            barraEstado.setEstado("Compila un archivo primero para exportar el .svg.", TemaUi.colorDestructivo());
            return;
        }
        guardarArchivoTexto("Exportar AST (.svg)", "ast.svg", "Imagen Vectorial SVG (*.svg)", "svg", svg);
    }

    private void guardarArchivoTexto(String titulo, String nombreSugerido, String descFiltro, String ext, String contenido) {
        JFileChooser fc = new JFileChooser(".");
        fc.setDialogTitle(titulo);
        fc.setSelectedFile(new File(nombreSugerido));
        fc.setFileFilter(new FileNameExtensionFilter(descFiltro, ext));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File destino = fc.getSelectedFile();
        if (!destino.getName().toLowerCase().endsWith("." + ext)) {
            destino = new File(destino.getParentFile(), destino.getName() + "." + ext);
        }
        try {
            Files.writeString(destino.toPath(), contenido, StandardCharsets.UTF_8);
            barraEstado.setEstado("Exportado: " + destino.getName(), TemaUi.VERDE_ACENTO);
        } catch (Exception ex) {
            barraEstado.setEstado("Error al exportar: " + ex.getMessage(), TemaUi.colorDestructivo());
        }
    }
}
