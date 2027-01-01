package com.compiladores.ui.dialogos;

import com.compiladores.ui.barra.BarraEstado;
import com.compiladores.ui.barra.BarraSuperior;
import com.compiladores.ui.editor.PanelEditor;
import com.compiladores.ui.explorador.PanelExplorador;
import com.compiladores.ui.tema.TemaUi;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class GestorArchivosUi {

    private final Component padre;
    private final PanelEditor panelEditor;
    private final BarraSuperior barraSuperior;
    private final PanelExplorador panelExplorador;
    private final BarraEstado barraEstado;
    private final Runnable alAsegurarEditorVisible;

    public GestorArchivosUi(Component padre, PanelEditor panelEditor, BarraSuperior barraSuperior,
                            PanelExplorador panelExplorador, BarraEstado barraEstado,
                            Runnable alAsegurarEditorVisible) {
        this.padre = padre;
        this.panelEditor = panelEditor;
        this.barraSuperior = barraSuperior;
        this.panelExplorador = panelExplorador;
        this.barraEstado = barraEstado;
        this.alAsegurarEditorVisible = alAsegurarEditorVisible;
    }

    public File getArchivoActual() {
        return panelEditor.getArchivoActual();
    }

    public void cargarArchivo(File archivo) {
        if (archivo == null) return;
        if (alAsegurarEditorVisible != null) alAsegurarEditorVisible.run();

        if (panelEditor.enfocarSiAbierto(archivo)) {
            barraSuperior.seleccionarLenguajePorExtension(archivo.getName());
            barraEstado.setEstado("Pestaña activa: " + archivo.getName(), null);
            return;
        }

        try {
            String contenido = Files.readString(archivo.toPath(), StandardCharsets.UTF_8);
            panelEditor.abrirArchivo(archivo, contenido);
            barraSuperior.seleccionarLenguajePorExtension(archivo.getName());
            barraEstado.setEstado("Abierto: " + archivo.getName(), null);
        } catch (IOException ex) {
            mostrarError("Error al leer archivo: " + ex.getMessage());
        }
    }

    public void guardarArchivo() {
        File actual = panelEditor.getArchivoActual();
        if (actual == null) {
            guardarArchivoComo();
            return;
        }
        escribirArchivo(actual);
    }

    public void guardarArchivoComo() {
        JFileChooser fc = selectorCodigo("Guardar archivo como");
        if (fc.showSaveDialog(padre) != JFileChooser.APPROVE_OPTION) return;
        File destino = fc.getSelectedFile();
        panelEditor.setArchivoActual(destino);
        barraSuperior.seleccionarLenguajePorExtension(destino.getName());
        escribirArchivo(destino);
        panelExplorador.recargar();
    }

    public void abrirArchivoDialogo() {
        JFileChooser fc = selectorCodigo("Abrir archivo");
        if (fc.showOpenDialog(padre) == JFileChooser.APPROVE_OPTION) {
            cargarArchivo(fc.getSelectedFile());
        }
    }

    public void abrirCarpetaDialogo() {
        JFileChooser fc = new JFileChooser(".");
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showOpenDialog(padre) == JFileChooser.APPROVE_OPTION) {
            panelExplorador.cargarCarpeta(fc.getSelectedFile());
            barraEstado.setEstado("Carpeta cargada: " + fc.getSelectedFile().getName(), null);
        }
    }

    public void nuevoArchivoEnExplorador() {
        File carpeta = obtenerCarpetaDestino();
        if (carpeta == null) {
            mostrarError("Abre una carpeta primero para crear archivos.");
            return;
        }
        String nombre = DialogosArchivo.pedirNombreArchivo(padre);
        if (nombre == null || nombre.isBlank()) return;
        try {
            File creado = UtilidadArchivos.crearArchivo(carpeta, nombre);
            panelExplorador.recargar();
            cargarArchivo(creado);
            barraEstado.setEstado("Archivo creado: " + creado.getName(), TemaUi.VERDE_ACENTO);
        } catch (IOException ex) {
            mostrarError("No se pudo crear el archivo: " + ex.getMessage());
        }
    }

    public void nuevaCarpetaEnExplorador() {
        File carpeta = obtenerCarpetaDestino();
        if (carpeta == null) {
            mostrarError("Abre una carpeta primero para crear subcarpetas.");
            return;
        }
        String nombre = DialogosArchivo.pedirNombreCarpeta(padre);
        if (nombre == null || nombre.isBlank()) return;
        try {
            File creada = UtilidadArchivos.crearCarpeta(carpeta, nombre);
            panelExplorador.recargar();
            barraEstado.setEstado("Carpeta creada: " + creada.getName(), TemaUi.VERDE_ACENTO);
        } catch (IOException ex) {
            mostrarError("No se pudo crear la carpeta: " + ex.getMessage());
        }
    }

    public void renombrarEnExplorador() {
        File sel = panelExplorador.getArchivoSeleccionado();
        if (sel == null) return;
        if (sel.equals(panelExplorador.getCarpetaRaiz())) {
            mostrarError("No se puede renombrar la carpeta raíz abierta.");
            return;
        }
        String nuevo = DialogosArchivo.pedirNuevoNombre(padre, sel.getName());
        if (nuevo == null || nuevo.isBlank() || nuevo.trim().equals(sel.getName())) return;
        try {
            File renombrado = UtilidadArchivos.renombrar(sel, nuevo);
            panelEditor.actualizarRutaSiAbierto(sel, renombrado);
            panelExplorador.recargar();
            barraEstado.setEstado("Renombrado a: " + renombrado.getName(), TemaUi.VERDE_ACENTO);
        } catch (IOException ex) {
            mostrarError("No se pudo renombrar: " + ex.getMessage());
        }
    }

    public void eliminarEnExplorador() {
        File sel = panelExplorador.getArchivoSeleccionado();
        if (sel == null) return;
        if (sel.equals(panelExplorador.getCarpetaRaiz())) {
            mostrarError("No se puede eliminar la carpeta raíz abierta.");
            return;
        }
        if (!DialogosArchivo.confirmarEliminacion(padre, sel.getName())) return;
        try {
            UtilidadArchivos.eliminarRecursivo(sel);
            panelEditor.cerrarSiAbierto(sel);
            panelExplorador.recargar();
            barraEstado.setEstado("Eliminado: " + sel.getName(), TemaUi.VERDE_ACENTO);
        } catch (IOException ex) {
            mostrarError("No se pudo eliminar: " + ex.getMessage());
        }
    }

    public void descargarProyectoZip() {
        File raiz = panelExplorador.getCarpetaRaiz();
        if (raiz == null || !raiz.exists()) {
            mostrarError("No hay una carpeta de proyecto abierta para descargar.");
            return;
        }
        exportarComoZip(raiz, "Descargar proyecto en ZIP");
    }

    public void descargarSeleccionadoZip() {
        File objetivo = panelExplorador.getArchivoSeleccionado();
        if (objetivo == null) objetivo = panelExplorador.getCarpetaRaiz();
        if (objetivo == null || !objetivo.exists()) {
            mostrarError("Selecciona un archivo o carpeta para descargar.");
            return;
        }
        exportarComoZip(objetivo, "Descargar '" + objetivo.getName() + "' en ZIP");
    }

    private void exportarComoZip(File origen, String titulo) {
        JFileChooser fc = new JFileChooser(".");
        fc.setDialogTitle(titulo);
        fc.setSelectedFile(new File(origen.getName() + ".zip"));
        fc.setFileFilter(new FileNameExtensionFilter("Archivo ZIP (*.zip)", "zip"));
        if (fc.showSaveDialog(padre) != JFileChooser.APPROVE_OPTION) return;

        File destino = fc.getSelectedFile();
        if (!destino.getName().toLowerCase().endsWith(".zip")) {
            destino = new File(destino.getParentFile(), destino.getName() + ".zip");
        }
        try {
            UtilidadArchivos.comprimirEnZip(origen, destino);
            barraEstado.setEstado("ZIP guardado: " + destino.getName(), TemaUi.VERDE_ACENTO);
            DialogosArchivo.mostrarAviso(padre, "Descarga completada", "Se guardó correctamente:\n" + destino.getAbsolutePath());
        } catch (IOException ex) {
            mostrarError("Error al generar ZIP: " + ex.getMessage());
        }
    }

    private File obtenerCarpetaDestino() {
        File sel = panelExplorador.getArchivoSeleccionado();
        if (sel != null) return sel.isDirectory() ? sel : sel.getParentFile();
        return panelExplorador.getCarpetaRaiz();
    }

    private void escribirArchivo(File archivo) {
        try {
            Files.writeString(archivo.toPath(), panelEditor.getCodigo(), StandardCharsets.UTF_8);
            panelEditor.marcarGuardadoActual();
            barraEstado.setEstado("Guardado: " + archivo.getName(), TemaUi.VERDE_ACENTO);
        } catch (IOException ex) {
            mostrarError("Error al guardar: " + ex.getMessage());
        }
    }

    private void mostrarError(String mensaje) {
        barraEstado.setEstado(mensaje, TemaUi.colorDestructivo());
        JOptionPane.showMessageDialog(padre, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private JFileChooser selectorCodigo(String titulo) {
        JFileChooser fc = new JFileChooser(".");
        fc.setDialogTitle(titulo);
        fc.setFileFilter(new FileNameExtensionFilter("Archivos (*.pig, *.z, *.y)", "pig", "z", "y"));
        return fc;
    }
}
