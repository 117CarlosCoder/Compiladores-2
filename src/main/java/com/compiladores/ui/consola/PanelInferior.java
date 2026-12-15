package com.compiladores.ui.consola;

import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.servicio.modelo.ErrorCompilacion;
import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class PanelInferior extends JPanel {

    private static final int TAB_CONSOLA = 0;
    private static final int TAB_SIMBOLOS = 1;
    private static final int TAB_TIPOS = 2;
    private static final int TAB_ERRORES = 3;

    private final JTabbedPane pestanas;
    private final PanelConsola panelConsola;
    private final PanelTablaSimbolos panelSimbolos;
    private final PanelTablaTipos panelTipos;
    private final PanelErrores panelErrores;
    private final PanelCodigoC3D panelC3D;
    private final PanelAssembler panelAssembler;
    private final PanelAstVisual panelAst;

    public PanelInferior(Runnable alExportarC, Runnable alExportarAsm,
                         Runnable alExportarDot, Runnable alExportarSvg) {
        super(new BorderLayout());

        pestanas = new JTabbedPane();
        pestanas.setFont(TemaUi.FUENTE_UI_BOLD);

        panelConsola = new PanelConsola();
        panelSimbolos = new PanelTablaSimbolos();
        panelTipos = new PanelTablaTipos();
        panelErrores = new PanelErrores();
        panelC3D = new PanelCodigoC3D(alExportarC);
        panelAssembler = new PanelAssembler(alExportarAsm);
        panelAst = new PanelAstVisual(alExportarDot, alExportarSvg);

        pestanas.addTab("Consola", FabricaComponentes.icono(Feather.TERMINAL), panelConsola);
        pestanas.addTab("Tabla de Símbolos", FabricaComponentes.icono(Feather.LIST), panelSimbolos);
        pestanas.addTab("Tabla de Tipos", FabricaComponentes.icono(Feather.TAG), panelTipos);
        pestanas.addTab("Errores", FabricaComponentes.icono(Feather.ALERT_TRIANGLE), panelErrores);
        pestanas.addTab("Código C3D (C)", FabricaComponentes.icono(Feather.CODE), panelC3D);
        pestanas.addTab("Assembler RISC-V (.s)", FabricaComponentes.icono(Feather.CPU), panelAssembler);
        pestanas.addTab("AST / ParseTree", FabricaComponentes.icono(Feather.GIT_BRANCH), panelAst);

        add(pestanas, BorderLayout.CENTER);
    }

    public void mostrarConsola(String texto) {
        panelConsola.mostrar(texto);
    }

    public void mostrarErrores(List<ErrorCompilacion> errores) {
        panelErrores.mostrar(errores);
    }

    public void mostrarSimbolos(List<Simbolo> simbolos) {
        panelSimbolos.mostrar(simbolos);
        panelTipos.mostrarDesdeSimbolos(simbolos);
    }

    public void limpiar() {
        panelConsola.limpiar();
        panelSimbolos.limpiar();
        panelTipos.cargarPrimitivos();
        panelErrores.limpiar();
        panelC3D.limpiar();
        panelAssembler.limpiar();
        panelAst.limpiar();
    }

    public void irAConsola() { pestanas.setSelectedIndex(TAB_CONSOLA); }
    public void irASimbolos() { pestanas.setSelectedIndex(TAB_SIMBOLOS); }
    public void irATipos() { pestanas.setSelectedIndex(TAB_TIPOS); }
    public void irAErrores() { pestanas.setSelectedIndex(TAB_ERRORES); }

    public DefaultTableModel getModeloSimbolos() { return panelSimbolos.getModelo(); }
    public DefaultTableModel getModeloTipos() { return panelTipos.getModelo(); }
    public DefaultTableModel getModeloErrores() { return panelErrores.getModelo(); }
}
