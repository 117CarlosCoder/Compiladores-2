package com.compiladores.ui.dialogos;

import com.compiladores.ui.barra.BarraEstado;
import com.compiladores.ui.barra.BarraSuperior;
import com.compiladores.ui.editor.PanelEditor;
import com.compiladores.ui.explorador.PanelExplorador;
import com.compiladores.ui.tema.TemaUi;
import lombok.Getter;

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

    @Getter
    private File archivoActual;

    public GestorArchivosUi(Component padre, PanelEditor panelEditor, BarraSuperior barraSuperior, PanelExplorador panelExplorador, BarraEstado barraEstado) {
        this.padre = padre;
        this.panelEditor = panelEditor;
        this.barraSuperior = barraSuperior;
        this.panelExplorador = panelExplorador;
        this.barraEstado = barraEstado;
    }

    public void limpiarArchivoActual() {
        this.archivoActual = null;
    }

    public void cargarArchivo(File archivo) {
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

    public void guardarArchivo() {
        if (archivoActual == null) {
            guardarArchivoComo();
            return;
        }
        escribirArchivoActual();
    }

    public void guardarArchivoComo() {
        JFileChooser fc = selectorCodigo("Guardar archivo como");
        if (fc.showSaveDialog(padre) != JFileChooser.APPROVE_OPTION) return;
        archivoActual = fc.getSelectedFile();
        panelEditor.setNombreArchivo(archivoActual.getName());
        barraSuperior.seleccionarLenguajePorExtension(archivoActual.getName());
        escribirArchivoActual();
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

    public void nuevoProyectoDialogo() {
        Frame owner = (padre instanceof Frame f) ? f : null;
        DialogoNuevoProyecto dlg = new DialogoNuevoProyecto(owner);
        dlg.setVisible(true);
        if (dlg.isConfirmado()) {
            avisoPendiente("Crear proyecto '" + dlg.getNombreProyecto() + "' en " + dlg.getUbicacion());
        }
    }

    public void nuevoArchivoEnExplorador() {
        String nombre = DialogosArchivo.pedirNombreArchivo(padre);
        if (nombre != null && !nombre.isBlank()) avisoPendiente("Crear archivo '" + nombre + "'");
    }

    public void nuevaCarpetaEnExplorador() {
        String nombre = DialogosArchivo.pedirNombreCarpeta(padre);
        if (nombre != null && !nombre.isBlank()) avisoPendiente("Crear carpeta '" + nombre + "'");
    }

    public void renombrarEnExplorador() {
        File sel = panelExplorador.getArchivoSeleccionado();
        if (sel != null) {
            String nuevo = DialogosArchivo.pedirNuevoNombre(padre, sel.getName());
            if (nuevo != null && !nuevo.isBlank()) avisoPendiente("Renombrar a '" + nuevo + "'");
        }
    }

    public void eliminarEnExplorador() {
        File sel = panelExplorador.getArchivoSeleccionado();
        if (sel != null && DialogosArchivo.confirmarEliminacion(padre, sel.getName())) {
            avisoPendiente("Eliminar '" + sel.getName() + "'");
        }
    }

    public void avisoPendiente(String accion) {
        DialogosArchivo.mostrarAviso(padre, "Próxima fase", accion + " estará disponible en la siguiente fase.");
    }

    private void escribirArchivoActual() {
        try {
            Files.writeString(archivoActual.toPath(), panelEditor.getCodigo(), StandardCharsets.UTF_8);
            barraEstado.setEstado("Guardado: " + archivoActual.getName(), TemaUi.VERDE_ACENTO);
        } catch (IOException ex) {
            barraEstado.setEstado("Error al guardar: " + ex.getMessage(), TemaUi.ROJO_DESTRUCTIVO);
        }
    }

    private JFileChooser selectorCodigo(String titulo) {
        JFileChooser fc = new JFileChooser(".");
        fc.setDialogTitle(titulo);
        fc.setFileFilter(new FileNameExtensionFilter("Archivos (*.pig, *.z, *.y)", "pig", "z", "y"));
        return fc;
    }
}
