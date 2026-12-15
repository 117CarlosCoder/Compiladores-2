package com.compiladores.ui.explorador;

import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;

public class MenuContextualExplorador extends JPopupMenu {

    public record AccionesExplorador(
            Runnable alNuevoArchivo,
            Runnable alNuevaCarpeta,
            Runnable alRenombrar,
            Runnable alEliminar,
            Runnable alDescargarZip,
            Runnable alAbrirEnSistema
    ) {
    }

    public MenuContextualExplorador(AccionesExplorador acciones, boolean hayElementoSeleccionado) {
        add(crearItem("Nuevo Archivo...", Feather.FILE_PLUS, acciones.alNuevoArchivo()));
        add(crearItem("Nueva Carpeta...", Feather.FOLDER_PLUS, acciones.alNuevaCarpeta()));

        if (hayElementoSeleccionado) {
            addSeparator();
            add(crearItem("Renombrar...", Feather.EDIT_2, acciones.alRenombrar()));
            add(crearItem("Eliminar", Feather.TRASH_2, acciones.alEliminar()));
        }

        addSeparator();
        add(crearItem("Descargar Carpeta (ZIP)...", Feather.ARCHIVE, acciones.alDescargarZip()));
        add(crearItem("Abrir en Explorador del Sistema", Feather.EXTERNAL_LINK, acciones.alAbrirEnSistema()));
    }

    private JMenuItem crearItem(String texto, Feather icono, Runnable accion) {
        JMenuItem item = new JMenuItem(texto, FabricaComponentes.icono(icono));
        item.addActionListener(e -> {
            if (accion != null) accion.run();
        });
        return item;
    }
}
