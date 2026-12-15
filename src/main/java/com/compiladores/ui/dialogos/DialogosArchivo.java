package com.compiladores.ui.dialogos;

import javax.swing.*;
import java.awt.*;

public final class DialogosArchivo {

    private DialogosArchivo() {
    }

    public static String pedirNombreArchivo(Component padre) {
        return JOptionPane.showInputDialog(padre, "Nombre del archivo (ej. Modulo.y, Clase.z, main.pig):",
                "Nuevo Archivo", JOptionPane.PLAIN_MESSAGE);
    }

    public static String pedirNombreCarpeta(Component padre) {
        return JOptionPane.showInputDialog(padre, "Nombre de la nueva carpeta:",
                "Nueva Carpeta", JOptionPane.PLAIN_MESSAGE);
    }

    public static String pedirNuevoNombre(Component padre, String nombreActual) {
        return (String) JOptionPane.showInputDialog(padre, "Nuevo nombre para '" + nombreActual + "':",
                "Renombrar", JOptionPane.PLAIN_MESSAGE, null, null, nombreActual);
    }

    public static boolean confirmarEliminacion(Component padre, String nombre) {
        int r = JOptionPane.showConfirmDialog(padre, "¿Eliminar '" + nombre + "'?",
                "Confirmar Eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return r == JOptionPane.YES_OPTION;
    }

    public static void mostrarAviso(Component padre, String titulo, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, titulo, JOptionPane.INFORMATION_MESSAGE);
    }
}
