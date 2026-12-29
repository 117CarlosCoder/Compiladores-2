package com.compiladores.ui.barra;

import com.compiladores.servicio.Lenguaje;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.function.Consumer;

public class BarraSuperior extends JToolBar {

    public record AccionesBarra(
            Runnable alCompilar,
            Runnable alDetener,
            Runnable alLimpiar,
            Runnable alNuevoProyecto,
            Runnable alAbrirArchivo,
            Runnable alGuardarArchivo,
            Runnable alGuardarComo,
            Runnable alAbrirCarpeta,
            Runnable alDescargarZip,
            Runnable alVerSimbolos,
            Runnable alVerTipos,
            Runnable alVerErrores,
            Runnable alVerTraza,
            Consumer<Boolean> alToggleExplorador,
            Consumer<Boolean> alToggleEditor,
            Consumer<Boolean> alToggleConsola
    ) {
    }

    private final JComboBox<Lenguaje> selectorLenguaje;
    private final JComboBox<String> selectorTema;
    private final JToggleButton toggleExplorador;
    private final JToggleButton toggleEditor;
    private final JToggleButton toggleConsola;
    private final JPanel panelDerecho;
    private final JPanel panelAcciones;

    public BarraSuperior(AccionesBarra acciones) {
        setFloatable(false);
        setLayout(new BorderLayout(8, 0));
        putClientProperty(FlatClientProperties.STYLE, "border: 0,0,1,0,$Component.borderColor");

        JPanel contenido = new JPanel(new BorderLayout(8, 0));
        contenido.setOpaque(false);
        contenido.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

        panelDerecho = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        panelDerecho.setOpaque(false);

        panelAcciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0)) {
            @Override
            public Dimension getPreferredSize() {
                return calcularTamanoEnvuelto(this);
            }
        };
        panelAcciones.setOpaque(false);

        // 1. Lenguaje y ejecución (Compilar es la única acción primaria sólida)
        selectorLenguaje = new JComboBox<>(Lenguaje.values());
        selectorLenguaje.setFont(TemaUi.FUENTE_UI_BOLD);
        selectorLenguaje.setPreferredSize(new Dimension(132, 30));
        selectorLenguaje.putClientProperty(FlatClientProperties.STYLE_CLASS, "selector");
        panelAcciones.add(selectorLenguaje);

        panelAcciones.add(FabricaComponentes.botonPrimario("Compilar", Feather.PLAY, acciones.alCompilar()));
        panelAcciones.add(FabricaComponentes.botonDestructivo("Detener", Feather.SQUARE, acciones.alDetener()));
        panelAcciones.add(FabricaComponentes.botonSecundario("Limpiar", Feather.ROTATE_CCW, acciones.alLimpiar()));

        agregarSeparador(panelAcciones);

        // 2. Archivos (acciones frecuentes directas + menú Archivo)
        panelAcciones.add(FabricaComponentes.botonSecundario("Abrir", Feather.FILE_TEXT, acciones.alAbrirArchivo()));
        panelAcciones.add(FabricaComponentes.botonSecundario("Guardar", Feather.SAVE, acciones.alGuardarArchivo()));

        JPopupMenu menuArchivo = new JPopupMenu();
        menuArchivo.add(FabricaComponentes.itemMenu("Nuevo proyecto", Feather.PACKAGE, acciones.alNuevoProyecto()));
        menuArchivo.add(FabricaComponentes.itemMenu("Abrir carpeta", Feather.FOLDER, acciones.alAbrirCarpeta()));
        menuArchivo.addSeparator();
        menuArchivo.add(FabricaComponentes.itemMenu("Guardar como...", Feather.SAVE, acciones.alGuardarComo()));
        menuArchivo.add(FabricaComponentes.itemMenu("Descargar proyecto (.zip)", Feather.DOWNLOAD, acciones.alDescargarZip()));
        panelAcciones.add(FabricaComponentes.botonMenu("Archivo", Feather.FOLDER, menuArchivo));

        agregarSeparador(panelAcciones);

        // 3. Reportes (menú limpio + acceso rápido a Traza)
        JPopupMenu menuReportes = new JPopupMenu();
        menuReportes.add(FabricaComponentes.itemMenu("Tabla de Símbolos", Feather.LIST, acciones.alVerSimbolos()));
        menuReportes.add(FabricaComponentes.itemMenu("Tabla de Tipos", Feather.TAG, acciones.alVerTipos()));
        menuReportes.add(FabricaComponentes.itemMenu("Reporte de Errores", Feather.ALERT_TRIANGLE, acciones.alVerErrores()));
        menuReportes.addSeparator();
        menuReportes.add(FabricaComponentes.itemMenu("Traza Semántica", Feather.TERMINAL, acciones.alVerTraza()));
        panelAcciones.add(FabricaComponentes.botonMenu("Reportes", Feather.LIST, menuReportes));
        panelAcciones.add(FabricaComponentes.botonSecundario("Traza", Feather.TERMINAL, acciones.alVerTraza()));

        // 4. Controles de paneles estilo VS Code + selector de tema a la derecha
        toggleExplorador = FabricaComponentes.botonAlternarIcono(
                "Mostrar/ocultar Explorador (Ctrl+B)", Feather.SIDEBAR, true, acciones.alToggleExplorador());
        toggleEditor = FabricaComponentes.botonAlternarIcono(
                "Mostrar/ocultar Editor (Ctrl+E)", Feather.CODE, true, acciones.alToggleEditor());
        toggleConsola = FabricaComponentes.botonAlternarIcono(
                "Mostrar/ocultar Consola (Ctrl+J)", Feather.TERMINAL, true, acciones.alToggleConsola());

        panelDerecho.add(toggleExplorador);
        panelDerecho.add(toggleEditor);
        panelDerecho.add(toggleConsola);
        agregarSeparador(panelDerecho);

        selectorTema = new JComboBox<>(TemaUi.nombresTemas());
        selectorTema.setFont(TemaUi.FUENTE_UI);
        selectorTema.setToolTipText("Tema de interfaz");
        selectorTema.setPreferredSize(new Dimension(156, 30));
        selectorTema.putClientProperty(FlatClientProperties.STYLE_CLASS, "selector");
        selectorTema.addActionListener(e -> {
            String elegido = (String) selectorTema.getSelectedItem();
            if (elegido != null) TemaUi.cambiarTema(elegido);
        });
        panelDerecho.add(selectorTema);

        JPanel envoltorioDerecho = new JPanel(new BorderLayout());
        envoltorioDerecho.setOpaque(false);
        envoltorioDerecho.add(panelDerecho, BorderLayout.NORTH);

        contenido.add(panelAcciones, BorderLayout.CENTER);
        contenido.add(envoltorioDerecho, BorderLayout.EAST);
        add(contenido, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                panelAcciones.revalidate();
                revalidate();
            }
        });
    }

    private Dimension calcularTamanoEnvuelto(JPanel panel) {
        int anchoBarra = getWidth();
        int anchoDer = panelDerecho.getPreferredSize().width;
        int anchoMax = anchoBarra > 0
                ? Math.max(240, anchoBarra - 36 - anchoDer)
                : Integer.MAX_VALUE;

        FlowLayout fl = (FlowLayout) panel.getLayout();
        int hgap = fl.getHgap();
        int vgap = fl.getVgap();
        Insets ins = panel.getInsets();
        int limite = anchoMax - ins.left - ins.right;

        int anchoFila = 0;
        int altoFila = 0;
        int anchoTotal = 0;
        int altoTotal = ins.top + ins.bottom + vgap * 2;

        for (Component c : panel.getComponents()) {
            if (!c.isVisible()) continue;
            Dimension d = c.getPreferredSize();
            int siguiente = (anchoFila == 0) ? d.width : anchoFila + hgap + d.width;
            if (anchoFila > 0 && siguiente > limite) {
                anchoTotal = Math.max(anchoTotal, anchoFila);
                altoTotal += altoFila + 4;
                anchoFila = d.width;
                altoFila = d.height;
            } else {
                anchoFila = siguiente;
                altoFila = Math.max(altoFila, d.height);
            }
        }
        anchoTotal = Math.max(anchoTotal, anchoFila) + ins.left + ins.right + hgap * 2;
        altoTotal += altoFila;
        return new Dimension(anchoTotal, altoTotal);
    }

    public void actualizarEstadoPaneles(boolean explorador, boolean editor, boolean consola) {
        toggleExplorador.setSelected(explorador);
        toggleEditor.setSelected(editor);
        toggleConsola.setSelected(consola);
    }

    private void agregarSeparador(JPanel destino) {
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(2, 18));
        destino.add(sep);
    }

    public Lenguaje getLenguajeSeleccionado() {
        return (Lenguaje) selectorLenguaje.getSelectedItem();
    }

    public void setAlCambiarLenguaje(Consumer<Lenguaje> listener) {
        selectorLenguaje.addActionListener(e -> {
            Lenguaje seleccionado = getLenguajeSeleccionado();
            if (listener != null && seleccionado != null) {
                listener.accept(seleccionado);
            }
        });
    }

    public void seleccionarLenguajePorExtension(String nombreArchivo) {
        Lenguaje detectado = Lenguaje.desdeExtension(nombreArchivo);
        if (detectado != null) {
            selectorLenguaje.setSelectedItem(detectado);
        }
    }
}
