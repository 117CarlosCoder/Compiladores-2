package com.compiladores.ui;

import com.compiladores.ui.barra.BarraEstado;
import com.compiladores.ui.barra.BarraSuperior;
import com.compiladores.ui.consola.PanelInferior;
import com.compiladores.ui.editor.PanelEditor;
import com.compiladores.ui.explorador.PanelExplorador;
import com.compiladores.ui.servicio.VerificadorLenguaje;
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
        super("Compiladores 2 — Probador de Lenguajes");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1240, 760);
        setMinimumSize(new Dimension(920, 560));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        barraSuperior = new BarraSuperior(
                this::verificarCodigo,
                this::limpiar,
                this::abrirArchivoDialogo,
                this::guardarArchivo,
                this::abrirCarpetaDialogo
        );
        panelExplorador = new PanelExplorador(this::cargarArchivo);
        panelEditor = new PanelEditor();
        panelInferior = new PanelInferior();
        barraEstado = new BarraEstado();
        panelEditor.setAlMoverCursor(barraEstado::setPosicionCursor);

        JSplitPane splitDerecho = FabricaComponentes.divisor(JSplitPane.VERTICAL_SPLIT, panelEditor, panelInferior, 440, 0.66);
        JSplitPane splitPrincipal = FabricaComponentes.divisor(JSplitPane.HORIZONTAL_SPLIT, panelExplorador, splitDerecho, 230, 0.0);

        add(barraSuperior, BorderLayout.NORTH);
        add(splitPrincipal, BorderLayout.CENTER);
        add(barraEstado, BorderLayout.SOUTH);

        // Atajos globales en toda la ventana
        AtajosUi.registrar(getRootPane(), JComponent.WHEN_IN_FOCUSED_WINDOW, "verificar", this::verificarCodigo, "ctrl ENTER");
        AtajosUi.registrar(getRootPane(), JComponent.WHEN_IN_FOCUSED_WINDOW, "guardar", this::guardarArchivo, "ctrl S");

        // Cargar carpeta ejemplos/ automáticamente si existe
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

        String lenguaje = barraSuperior.getLenguajeSeleccionado();
        String nombre = archivoActual != null ? archivoActual.getName() : "sin_titulo";

        VerificadorLenguaje.ResultadoVerificacion res = verificador.verificar(codigo, lenguaje, nombre);
        panelInferior.mostrarConsola(res.getSalidaConsola());
        panelInferior.mostrarErrores(res.getErrores());
        panelInferior.mostrarSimbolos(res.getSimbolos());

        if (res.isExito()) {
            panelInferior.seleccionarPestana(0);
            barraEstado.setEstado(res.getResumenEstado(), TemaUi.VERDE_ACENTO);
        } else {
            panelInferior.seleccionarPestana(1);
            barraEstado.setEstado(res.getResumenEstado(), TemaUi.ROJO_DESTRUCTIVO);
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
            JFileChooser fc = new JFileChooser(".");
            fc.setDialogTitle("Guardar archivo");
            fc.setFileFilter(new FileNameExtensionFilter("Archivos (*.pig, *.z, *.y)", "pig", "z", "y"));
            if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            archivoActual = fc.getSelectedFile();
            panelEditor.setNombreArchivo(archivoActual.getName());
            barraSuperior.seleccionarLenguajePorExtension(archivoActual.getName());
        }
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
}
