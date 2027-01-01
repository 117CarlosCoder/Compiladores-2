package com.compiladores.ui.consola;

import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.graphviz.DatosGrafoAst;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.EntradaTipo;
import com.compiladores.servicio.modelo.ErrorCompilacion;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import com.formdev.flatlaf.FlatClientProperties;
import lombok.Setter;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

public class PanelInferior extends JPanel {

    private static final int TAB_CONSOLA = 0;
    private static final int TAB_ERRORES = 3;

    private final JTabbedPane pestanas;
    private final PanelConsola panelConsola;
    private final PanelTablaSimbolos panelSimbolos;
    private final PanelTablaTipos panelTipos;
    private final PanelErrores panelErrores;
    private final PanelCuartetas panelCuartetas;
    private final PanelCodigoGenerado panelC3D;
    private final PanelCodigoGenerado panelAssembler;
    private final PanelAstVisual panelAst;
    @Setter
    private Runnable alMinimizar;

    public PanelInferior(Runnable alEjecutarC, Runnable alExportarC,
                         Runnable alEjecutarAsm, Runnable alExportarAsm,
                         Runnable alExportarDot, Runnable alExportarSvg) {
        super(new BorderLayout());

        pestanas = new JTabbedPane();
        pestanas.setFont(TemaUi.FUENTE_UI_BOLD);
        pestanas.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_SCROLL_BUTTONS_POLICY,
                FlatClientProperties.TABBED_PANE_POLICY_AS_NEEDED);

        JPanel accionesBarra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 2));
        accionesBarra.setOpaque(false);
        accionesBarra.add(FabricaComponentes.botonIcono("Minimizar consola (Ctrl+J)", Feather.CHEVRON_DOWN, () -> {
            if (alMinimizar != null) alMinimizar.run();
        }));
        pestanas.putClientProperty(FlatClientProperties.TABBED_PANE_TRAILING_COMPONENT, accionesBarra);

        panelConsola = new PanelConsola();
        panelSimbolos = new PanelTablaSimbolos();
        panelTipos = new PanelTablaTipos();
        panelErrores = new PanelErrores();
        panelCuartetas = new PanelCuartetas();
        panelC3D = new PanelCodigoGenerado(
                "Código de Tres Direcciones (C)",
                "// Compila un archivo sin errores para generar el Código de Tres Direcciones (C).",
                "Ejecutar C",
                "Exportar .c",
                alEjecutarC,
                alExportarC
        );
        panelAssembler = new PanelCodigoGenerado(
                "Assembler RISC-V (.s)",
                "# Compila un archivo sin errores para generar el código Assembler RISC-V (.s).",
                "Ejecutar RISC-V",
                "Exportar .s",
                alEjecutarAsm,
                alExportarAsm
        );
        panelAst = new PanelAstVisual(alExportarDot, alExportarSvg);

        pestanas.addTab("Consola", FabricaComponentes.icono(Feather.TERMINAL), panelConsola);
        pestanas.addTab("Tabla de Símbolos", FabricaComponentes.icono(Feather.LIST), panelSimbolos);
        pestanas.addTab("Tabla de Tipos", FabricaComponentes.icono(Feather.TAG), panelTipos);
        pestanas.addTab("Errores", FabricaComponentes.icono(Feather.ALERT_TRIANGLE), panelErrores);
        pestanas.addTab("Cuartetas", FabricaComponentes.icono(Feather.LAYERS), panelCuartetas);
        pestanas.addTab("Código C3D (C)", FabricaComponentes.icono(Feather.CODE), panelC3D);
        pestanas.addTab("Assembler RISC-V (.s)", FabricaComponentes.icono(Feather.CPU), panelAssembler);
        pestanas.addTab("AST / ParseTree", FabricaComponentes.icono(Feather.GIT_BRANCH), panelAst);

        add(pestanas, BorderLayout.CENTER);
    }

    public void mostrarConsola(String texto) {
        panelConsola.mostrar(texto);
    }

    public void agregarConsola(String texto) {
        panelConsola.agregar(texto);
    }

    public void setConsolaEnEjecucion(boolean activo) {
        panelConsola.setModoEjecucion(activo);
    }

    public void setAlEnviarEntradaConsola(Consumer<String> listener) {
        panelConsola.setAlEnviarEntrada(listener);
    }

    public void mostrarErrores(List<ErrorCompilacion> errores) {
        panelErrores.mostrar(errores);
    }

    public void mostrarSimbolos(List<Simbolo> simbolos) {
        panelSimbolos.mostrar(simbolos);
    }

    public void mostrarTipos(List<EntradaTipo> tipos) {
        panelTipos.mostrar(tipos);
    }

    public void mostrarCuartetas(List<Cuarteta> cuartetas) {
        panelCuartetas.mostrar(cuartetas);
    }

    public void mostrarCodigoC3D(String codigo) {
        panelC3D.mostrar(codigo);
    }

    public String getCodigoC3DActual() {
        return panelC3D.getCodigoActual();
    }

    public void mostrarCodigoRiscV(String codigo) {
        panelAssembler.mostrar(codigo);
    }

    public String getCodigoRiscVActual() {
        return panelAssembler.getCodigoActual();
    }

    public void mostrarAst(DatosGrafoAst datosAst) {
        panelAst.mostrarDatos(datosAst);
    }

    public String getDotAstActual() {
        return panelAst.getDotActual();
    }

    public String getSvgAstActual() {
        return panelAst.getSvgActual();
    }

    public void limpiar() {
        panelConsola.limpiar();
        panelSimbolos.limpiar();
        panelTipos.limpiar();
        panelErrores.limpiar();
        panelCuartetas.limpiar();
        panelC3D.limpiar();
        panelAssembler.limpiar();
        panelAst.limpiar();
    }

    public void irAConsola() { pestanas.setSelectedIndex(TAB_CONSOLA); }
    public void irAErrores() { pestanas.setSelectedIndex(TAB_ERRORES); }

    public DefaultTableModel getModeloSimbolos() { return panelSimbolos.getModelo(); }
    public DefaultTableModel getModeloTipos() { return panelTipos.getModelo(); }
    public DefaultTableModel getModeloErrores() { return panelErrores.getModelo(); }
}
