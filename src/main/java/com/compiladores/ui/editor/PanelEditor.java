package com.compiladores.ui.editor;

import com.compiladores.servicio.Lenguaje;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import lombok.Setter;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class PanelEditor extends JPanel {

    private final JTabbedPane pestanas;
    private Lenguaje lenguajeDefecto = Lenguaje.PIG_LATIN;
    private BiConsumer<Integer, Integer> alMoverCursor;
    @Setter
    private Consumer<File> alCambiarArchivoActivo;
    @Setter
    private Runnable alMinimizar;

    public PanelEditor() {
        super(new BorderLayout());

        pestanas = new JTabbedPane();
        pestanas.setFont(TemaUi.FUENTE_UI_BOLD);
        pestanas.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSABLE, true);
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSE_TOOLTIPTEXT, "Cerrar pestaña");
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSE_CALLBACK,
                (BiConsumer<JTabbedPane, Integer>) (tp, idx) -> cerrarPestana(idx));
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_SHOW_TAB_SEPARATORS, true);
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_SCROLL_BUTTONS_POLICY,
                FlatClientProperties.TABBED_PANE_POLICY_AS_NEEDED);
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_TABS_POPUP_POLICY,
                FlatClientProperties.TABBED_PANE_POLICY_AS_NEEDED);

        JPanel accionesBarra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 2));
        accionesBarra.setOpaque(false);
        accionesBarra.add(FabricaComponentes.botonIcono("Nueva pestaña (Ctrl+N)", Feather.PLUS, this::nuevaPestana));
        accionesBarra.add(FabricaComponentes.botonIcono("Minimizar editor (Ctrl+E)", Feather.MINUS, () -> {
            if (alMinimizar != null) alMinimizar.run();
        }));
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_TRAILING_COMPONENT, accionesBarra);

        pestanas.addChangeListener(e -> notificarCambioPestana());
        pestanas.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isMiddleMouseButton(e)) {
                    int idx = pestanas.indexAtLocation(e.getX(), e.getY());
                    if (idx >= 0) cerrarPestana(idx);
                }
            }
        });

        add(pestanas, BorderLayout.CENTER);
        agregarPestana(null, "");
    }

    public int buscarIndiceArchivo(File archivo) {
        if (archivo == null) return -1;
        for (int i = 0; i < pestanas.getTabCount(); i++) {
            PestanaEditor p = getPestana(i);
            if (p != null && p.coincideCon(archivo)) {
                return i;
            }
        }
        return -1;
    }

    public boolean enfocarSiAbierto(File archivo) {
        int idx = buscarIndiceArchivo(archivo);
        if (idx < 0) return false;
        pestanas.setSelectedIndex(idx);
        PestanaEditor activa = getPestana(idx);
        if (activa != null) activa.enfocar();
        return true;
    }

    public void abrirArchivo(File archivo, String contenido) {
        if (enfocarSiAbierto(archivo)) return;

        if (pestanas.getTabCount() == 1) {
            PestanaEditor unica = getPestana(0);
            if (unica != null && unica.esVaciaSinTitulo()) {
                unica.setArchivo(archivo);
                unica.setCodigo(contenido);
                actualizarTituloPestana(0);
                notificarCambioPestana();
                unica.enfocar();
                return;
            }
        }
        agregarPestana(archivo, contenido);
    }

    public void nuevaPestana() {
        agregarPestana(null, "");
    }

    public void cerrarPestanaActiva() {
        int idx = pestanas.getSelectedIndex();
        if (idx >= 0) cerrarPestana(idx);
    }

    public void cerrarPestana(int indice) {
        cerrarPestana(indice, true);
    }

    public void cerrarPestana(int indice, boolean confirmarSiModificado) {
        if (indice < 0 || indice >= pestanas.getTabCount()) return;
        PestanaEditor p = getPestana(indice);
        if (p == null) return;

        if (confirmarSiModificado && p.isModificado()) {
            String nombre = (p.getArchivo() != null) ? p.getArchivo().getName() : "Sin título";
            int opcion = JOptionPane.showConfirmDialog(
                    this,
                    "'" + nombre + "' tiene cambios sin guardar.\n¿Cerrar pestaña de todos modos?",
                    "Cambios sin guardar",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (opcion != JOptionPane.YES_OPTION) return;
        }

        if (pestanas.getTabCount() == 1) {
            p.setArchivo(null);
            p.setCodigo("");
            actualizarTituloPestana(0);
            notificarCambioPestana();
            p.enfocar();
            return;
        }

        pestanas.removeTabAt(indice);
        PestanaEditor nuevaActiva = getPestanaActiva();
        if (nuevaActiva != null) nuevaActiva.enfocar();
    }

    public void limpiarPestanaActiva() {
        PestanaEditor activa = getPestanaActiva();
        if (activa == null) return;
        activa.setArchivo(null);
        activa.setCodigo("");
        actualizarTituloPestana(pestanas.getSelectedIndex());
        notificarCambioPestana();
    }

    public File getArchivoActual() {
        PestanaEditor activa = getPestanaActiva();
        return activa != null ? activa.getArchivo() : null;
    }

    public void setArchivoActual(File archivo) {
        PestanaEditor activa = getPestanaActiva();
        if (activa == null) return;
        activa.setArchivo(archivo);
        actualizarTituloPestana(pestanas.getSelectedIndex());
        notificarCambioPestana();
    }

    public void marcarGuardadoActual() {
        PestanaEditor activa = getPestanaActiva();
        if (activa == null) return;
        activa.marcarGuardado();
        actualizarTituloPestana(pestanas.getSelectedIndex());
    }

    public String getCodigo() {
        PestanaEditor activa = getPestanaActiva();
        return activa != null ? activa.getCodigo() : "";
    }

    public void setCodigo(String texto) {
        PestanaEditor activa = getPestanaActiva();
        if (activa != null) activa.setCodigo(texto);
    }

    public int getCantidadPestanas() {
        return pestanas.getTabCount();
    }

    public int getIndicePestanaActiva() {
        return pestanas.getSelectedIndex();
    }

    public void setAlMoverCursor(BiConsumer<Integer, Integer> listener) {
        this.alMoverCursor = listener;
        PestanaEditor activa = getPestanaActiva();
        if (activa != null) activa.notificarCursor();
    }

    public void setLenguajeActivo(Lenguaje lenguaje) {
        if (lenguaje == null) return;
        this.lenguajeDefecto = lenguaje;
        PestanaEditor activa = getPestanaActiva();
        if (activa != null) {
            activa.setLenguajeManual(lenguaje);
        }
    }

    public void actualizarRutaSiAbierto(File anterior, File nuevo) {
        if (anterior == null || nuevo == null) return;
        var rutaAnt = anterior.toPath().toAbsolutePath().normalize();
        var rutaNueva = nuevo.toPath().toAbsolutePath().normalize();
        for (int i = 0; i < pestanas.getTabCount(); i++) {
            PestanaEditor p = getPestana(i);
            if (p == null || p.getArchivo() == null) continue;
            var rutaTab = p.getArchivo().toPath().toAbsolutePath().normalize();
            if (rutaTab.equals(rutaAnt)) {
                p.setArchivo(nuevo);
                actualizarTituloPestana(i);
            } else if (rutaTab.startsWith(rutaAnt)) {
                p.setArchivo(rutaNueva.resolve(rutaAnt.relativize(rutaTab)).toFile());
                actualizarTituloPestana(i);
            }
        }
        notificarCambioPestana();
    }

    public void cerrarSiAbierto(File eliminado) {
        if (eliminado == null) return;
        var rutaElim = eliminado.toPath().toAbsolutePath().normalize();
        for (int i = pestanas.getTabCount() - 1; i >= 0; i--) {
            PestanaEditor p = getPestana(i);
            if (p == null || p.getArchivo() == null) continue;
            var rutaTab = p.getArchivo().toPath().toAbsolutePath().normalize();
            if (rutaTab.equals(rutaElim) || rutaTab.startsWith(rutaElim)) {
                cerrarPestana(i, false);
            }
        }
    }

    private void agregarPestana(File archivo, String contenido) {
        PestanaEditor nueva = new PestanaEditor(archivo, lenguajeDefecto);
        nueva.setAlMoverCursor((ln, col) -> {
            if (alMoverCursor != null && nueva == getPestanaActiva()) {
                alMoverCursor.accept(ln, col);
            }
        });
        nueva.setAlCambiarModificado(() -> {
            int idx = pestanas.indexOfComponent(nueva);
            if (idx >= 0) actualizarTituloPestana(idx);
        });
        nueva.setCodigo(contenido);

        pestanas.addTab(nueva.getTituloPestana(), FabricaComponentes.icono(Feather.FILE_TEXT), nueva, nueva.getTooltipRuta());
        int idx = pestanas.getTabCount() - 1;
        pestanas.setSelectedIndex(idx);
        nueva.enfocar();
    }

    private void actualizarTituloPestana(int indice) {
        if (indice < 0 || indice >= pestanas.getTabCount()) return;
        PestanaEditor p = getPestana(indice);
        if (p == null) return;
        pestanas.setTitleAt(indice, p.getTituloPestana());
        pestanas.setToolTipTextAt(indice, p.getTooltipRuta());
    }

    private void notificarCambioPestana() {
        PestanaEditor activa = getPestanaActiva();
        if (activa != null) {
            activa.notificarCursor();
        }
        if (alCambiarArchivoActivo != null) {
            alCambiarArchivoActivo.accept(activa != null ? activa.getArchivo() : null);
        }
    }

    private PestanaEditor getPestanaActiva() {
        int idx = pestanas.getSelectedIndex();
        return idx >= 0 ? getPestana(idx) : null;
    }

    private PestanaEditor getPestana(int indice) {
        Component c = pestanas.getComponentAt(indice);
        return (c instanceof PestanaEditor p) ? p : null;
    }
}
