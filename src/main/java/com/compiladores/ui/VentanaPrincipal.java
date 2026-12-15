package com.compiladores.ui;

import com.compiladores.servicio.Lenguaje;
import com.compiladores.servicio.VerificadorLenguaje;
import com.compiladores.servicio.modelo.ResultadoVerificacion;
import com.compiladores.ui.barra.BarraEstado;
import com.compiladores.ui.barra.BarraSuperior;
import com.compiladores.ui.consola.PanelInferior;
import com.compiladores.ui.dialogos.DialogoNuevoProyecto;
import com.compiladores.ui.dialogos.DialogoReportes;
import com.compiladores.ui.dialogos.DialogosArchivo;
import com.compiladores.ui.editor.PanelEditor;
import com.compiladores.ui.explorador.MenuContextualExplorador;
import com.compiladores.ui.explorador.PanelExplorador;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.AtajosUi;
import com.compiladores.ui.util.FabricaComponentes;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class VentanaPrincipal extends JFrame {

    private final BarraSuperior barraSuperior;
    private final PanelExplorador panelExplorador;
    private final PanelEditor panelEditor;
    private final PanelInferior panelInferior;
    private final BarraEstado barraEstado;
    private final VerificadorLenguaje verificador = new VerificadorLenguaje();

    private File archivoActual;

    public VentanaPrincipal() {
        super("Compiladores 2 — Entorno de Compilación");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1340, 780);
        setMinimumSize(new Dimension(1020, 580));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        panelEditor = new PanelEditor();
        panelInferior = new PanelInferior(
                () -> avisoPendiente("Exportar Código C3D (.c)"),
                () -> avisoPendiente("Exportar Assembler RISC-V (.s)"),
                () -> avisoPendiente("Exportar AST (.dot)"),
                () -> avisoPendiente("Exportar AST (.svg)")
        );
        barraEstado = new BarraEstado();
        panelEditor.setAlMoverCursor(barraEstado::setPosicionCursor);

        barraSuperior = new BarraSuperior(new BarraSuperior.AccionesBarra(
                this::verificarCodigo,
                () -> avisoPendiente("Detener ejecución"),
                this::limpiar,
                this::nuevoProyectoDialogo,
                this::abrirArchivoDialogo,
                this::guardarArchivo,
                this::guardarArchivoComo,
                this::abrirCarpetaDialogo,
                () -> avisoPendiente("Descargar proyecto en ZIP"),
                () -> DialogoReportes.mostrarTabla(this, "Tabla de Símbolos", panelInferior.getModeloSimbolos()),
                () -> DialogoReportes.mostrarTabla(this, "Catálogo de Tipos", panelInferior.getModeloTipos()),
                () -> DialogoReportes.mostrarTabla(this, "Reporte de Errores", panelInferior.getModeloErrores())
        ));

        panelExplorador = new PanelExplorador(this::cargarArchivo, new MenuContextualExplorador.AccionesExplorador(
                this::nuevoArchivoEnExplorador,
                this::nuevaCarpetaEnExplorador,
                this::renombrarEnExplorador,
                this::eliminarEnExplorador,
                () -> avisoPendiente("Descargar carpeta en ZIP"),
                () -> avisoPendiente("Abrir en explorador del sistema")
        ));

        JSplitPane splitDerecho = FabricaComponentes.divisor(JSplitPane.VERTICAL_SPLIT, panelEditor, panelInferior, 440, 0.65);
        JSplitPane splitPrincipal = FabricaComponentes.divisor(JSplitPane.HORIZONTAL_SPLIT, panelExplorador, splitDerecho, 240, 0.0);

        add(barraSuperior, BorderLayout.NORTH);
        add(splitPrincipal, BorderLayout.CENTER);
        add(barraEstado, BorderLayout.SOUTH);

        AtajosUi.registrar(getRootPane(), JComponent.WHEN_IN_FOCUSED_WINDOW, "verificar", this::verificarCodigo, "ctrl ENTER");
        AtajosUi.registrar(getRootPane(), JComponent.WHEN_IN_FOCUSED_WINDOW, "guardar", this::guardarArchivo, "ctrl S");

        File carpetaEjemplos = new File("ejemplos");
        if (carpetaEjemplos.exists() && carpetaEjemplos.isDirectory()) {
            panelExplorador.cargarCarpeta(carpetaEjemplos);
        }
    }

    private void verificarCodigo() {
        String codigo = panelEditor.getCodigo();
        if (codigo.trim().isEmpty()) {
            barraEstado.setEstado("Editor vacío. Escribe código o abre un archivo.", TemaUi.ROJO_DESTRUCTIVO);
            return;
        }

        Lenguaje lenguaje = barraSuperior.getLenguajeSeleccionado();
        String nombre = archivoActual != null ? archivoActual.getName() : "sin_titulo";
        File carpetaArchivo = archivoActual != null ? archivoActual.getParentFile() : null;
        File carpetaRaiz = panelExplorador.getCarpetaRaiz();

        ResultadoVerificacion res = verificador.verificar(codigo, lenguaje, nombre, carpetaArchivo, carpetaRaiz);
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
        archivoActual = null;
        barraEstado.setEstado("Listo.", null);
    }

    private void cargarArchivo(File archivo) {
        try {
            String contenido = Files.readString(archivo.toPath(), StandardCharsets.UTF_8);
            archivoActual = archivo;
            panelEditor.setCodigo(contenido);
            panelEditor.setNombreArchivo(archivo.getName());
            barraSuperior.seleccionarLenguajePorExtension(archivo.getName());
            barraEstado.setEstado("Abierto: " + archivo.getName(), null);
        } catch (IOException ex) {
            barraEstado.setEstado("Error al leer archivo: " + ex.getMessage(), TemaUi.ROJO_DESTRUCTIVO);
        }
    }

    private void guardarArchivo() {
        if (archivoActual == null) {
            guardarArchivoComo();
            return;
        }
        escribirArchivoActual();
    }

    private void guardarArchivoComo() {
        JFileChooser fc = new JFileChooser(".");
        fc.setDialogTitle("Guardar archivo como");
        fc.setFileFilter(new FileNameExtensionFilter("Archivos (*.pig, *.z, *.y)", "pig", "z", "y"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        archivoActual = fc.getSelectedFile();
        panelEditor.setNombreArchivo(archivoActual.getName());
        barraSuperior.seleccionarLenguajePorExtension(archivoActual.getName());
        escribirArchivoActual();
    }

    private void escribirArchivoActual() {
        try {
            Files.writeString(archivoActual.toPath(), panelEditor.getCodigo(), StandardCharsets.UTF_8);
            barraEstado.setEstado("Guardado: " + archivoActual.getName(), TemaUi.VERDE_ACENTO);
        } catch (IOException ex) {
            barraEstado.setEstado("Error al guardar: " + ex.getMessage(), TemaUi.ROJO_DESTRUCTIVO);
        }
    }

    private void abrirArchivoDialogo() {
        JFileChooser fc = new JFileChooser(".");
        fc.setFileFilter(new FileNameExtensionFilter("Archivos (*.pig, *.z, *.y)", "pig", "z", "y"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            cargarArchivo(fc.getSelectedFile());
        }
    }

    private void abrirCarpetaDialogo() {
        JFileChooser fc = new JFileChooser(".");
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            panelExplorador.cargarCarpeta(fc.getSelectedFile());
            barraEstado.setEstado("Carpeta cargada: " + fc.getSelectedFile().getName(), null);
        }
    }

    private void nuevoProyectoDialogo() {
        DialogoNuevoProyecto dlg = new DialogoNuevoProyecto(this);
        dlg.setVisible(true);
        if (dlg.isConfirmado()) {
            avisoPendiente("Crear proyecto '" + dlg.getNombreProyecto() + "' en " + dlg.getUbicacion());
        }
    }

    private void nuevoArchivoEnExplorador() {
        String nombre = DialogosArchivo.pedirNombreArchivo(this);
        if (nombre != null && !nombre.isBlank()) avisoPendiente("Crear archivo '" + nombre + "'");
    }

    private void nuevaCarpetaEnExplorador() {
        String nombre = DialogosArchivo.pedirNombreCarpeta(this);
        if (nombre != null && !nombre.isBlank()) avisoPendiente("Crear carpeta '" + nombre + "'");
    }

    private void renombrarEnExplorador() {
        File sel = panelExplorador.getArchivoSeleccionado();
        if (sel != null) {
            String nuevo = DialogosArchivo.pedirNuevoNombre(this, sel.getName());
            if (nuevo != null && !nuevo.isBlank()) avisoPendiente("Renombrar a '" + nuevo + "'");
        }
    }

    private void eliminarEnExplorador() {
        File sel = panelExplorador.getArchivoSeleccionado();
        if (sel != null && DialogosArchivo.confirmarEliminacion(this, sel.getName())) {
            avisoPendiente("Eliminar '" + sel.getName() + "'");
        }
    }

    private void avisoPendiente(String accion) {
        DialogosArchivo.mostrarAviso(this, "Próxima fase", accion + " estará disponible en la siguiente fase.");
    }
}
