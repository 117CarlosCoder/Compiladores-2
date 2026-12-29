package com.compiladores.ui.editor;

import com.compiladores.servicio.Lenguaje;
import com.compiladores.ui.editor.resaltado.PaletaCodigo;
import com.compiladores.ui.editor.resaltado.ResaltadorSintaxis;
import com.compiladores.ui.util.FabricaComponentes;
import lombok.Getter;
import lombok.Setter;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEdit;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.BiConsumer;

public class PestanaEditor extends JPanel {

    private static final int TAMANO_BASE = 13;
    private static final int TAMANO_MIN = 9;
    private static final int TAMANO_MAX = 32;
    private static final int RETARDO_RESALTADO_MS = 40;

    @Getter
    private File archivo;
    private Lenguaje lenguaje;

    private final AreaCodigo areaCodigo;
    private final NumeroLinea numeroLinea;
    private final JScrollPane scroll;
    private final ResaltadorSintaxis resaltador = new ResaltadorSintaxis();
    private final Timer temporizadorResaltado;
    private final UndoManager undoManager = new UndoManager();
    private int tamanoFuente = TAMANO_BASE;

    @Getter
    private boolean modificado;
    private boolean silenciarCambios;
    private boolean aplicandoResaltado;

    @Setter
    private BiConsumer<Integer, Integer> alMoverCursor;
    @Setter
    private Runnable alCambiarModificado;

    public PestanaEditor(File archivo, Lenguaje lenguajeDefecto) {
        super(new BorderLayout());
        this.archivo = archivo;
        this.lenguaje = resolverLenguaje(archivo, lenguajeDefecto);

        areaCodigo = new AreaCodigo();
        temporizadorResaltado = new Timer(RETARDO_RESALTADO_MS, e -> resaltarAhora());
        temporizadorResaltado.setRepeats(false);

        areaCodigo.getDocument().addUndoableEditListener(e -> {
            if (silenciarCambios || aplicandoResaltado) return;
            UndoableEdit edicion = e.getEdit();
            if (edicion instanceof AbstractDocument.DefaultDocumentEvent eventoDoc
                    && eventoDoc.getType() == DocumentEvent.EventType.CHANGE) {
                return;
            }
            undoManager.addEdit(edicion);
        });

        areaCodigo.addCaretListener(e -> notificarCursor());
        areaCodigo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                alEditarTexto();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                alEditarTexto();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                // Los cambios de estilo no modifican el archivo ni requieren re-colorear
            }
        });

        numeroLinea = new NumeroLinea(areaCodigo);
        BarraBusqueda barraBusqueda = new BarraBusqueda(areaCodigo);

        add(barraBusqueda, BorderLayout.NORTH);

        scroll = FabricaComponentes.scrollLimpio(areaCodigo);
        scroll.getViewport().setBackground(PaletaCodigo.colorFondo());
        scroll.setRowHeaderView(numeroLinea);
        add(scroll, BorderLayout.CENTER);

        areaCodigo.setAlCambiarTema(() -> {
            scroll.getViewport().setBackground(PaletaCodigo.colorFondo());
            numeroLinea.repaint();
            resaltarAhora();
        });

        AtajosEditor.instalar(
                areaCodigo,
                undoManager,
                barraBusqueda,
                delta -> cambiarTamanoFuente(tamanoFuente + delta),
                () -> cambiarTamanoFuente(TAMANO_BASE)
        );
    }

    private void alEditarTexto() {
        if (silenciarCambios) return;
        marcarModificado();
        temporizadorResaltado.restart();
    }

    private void marcarModificado() {
        if (silenciarCambios || modificado) return;
        modificado = true;
        if (alCambiarModificado != null) alCambiarModificado.run();
    }

    private void resaltarAhora() {
        if (aplicandoResaltado) return;
        aplicandoResaltado = true;
        try {
            resaltador.resaltar(areaCodigo.getStyledDocument(), lenguaje);
        } finally {
            aplicandoResaltado = false;
        }
    }

    private void cambiarTamanoFuente(int nuevoTamano) {
        tamanoFuente = Math.clamp(nuevoTamano, TAMANO_MIN, TAMANO_MAX);
        Font nuevaFuente = new Font(Font.MONOSPACED, Font.PLAIN, tamanoFuente);
        areaCodigo.setFont(nuevaFuente);
        numeroLinea.actualizarFuente(nuevaFuente);
    }

    public void setArchivo(File archivo) {
        this.archivo = archivo;
        Lenguaje detectado = (archivo != null) ? Lenguaje.desdeExtension(archivo.getName()) : null;
        if (detectado != null && detectado != this.lenguaje) {
            this.lenguaje = detectado;
            resaltarAhora();
        }
    }

    public void setLenguajeManual(Lenguaje nuevoLenguaje) {
        if (nuevoLenguaje == null) return;
        boolean tieneExtensionConocida = archivo != null && Lenguaje.desdeExtension(archivo.getName()) != null;
        if (tieneExtensionConocida) return;
        if (this.lenguaje != nuevoLenguaje) {
            this.lenguaje = nuevoLenguaje;
            resaltarAhora();
        }
    }

    public void notificarCursor() {
        if (alMoverCursor == null) return;
        int pos = areaCodigo.getCaretPosition();
        int linea = areaCodigo.getLineaDePosicion(pos);
        int columna = pos - areaCodigo.getInicioLinea(linea);
        alMoverCursor.accept(linea + 1, columna + 1);
    }

    public String getCodigo() {
        return areaCodigo.getTextoDocumento();
    }

    public void setCodigo(String texto) {
        temporizadorResaltado.stop();
        silenciarCambios = true;
        try {
            areaCodigo.setText(texto != null ? texto : "");
            areaCodigo.configurarTabulacion(areaCodigo.getFont());
            resaltarAhora();
            areaCodigo.setCaretPosition(0);
            undoManager.discardAllEdits();
            modificado = false;
        } finally {
            silenciarCambios = false;
        }
        if (alCambiarModificado != null) alCambiarModificado.run();
        numeroLinea.sincronizar();
        notificarCursor();
    }

    public void marcarGuardado() {
        if (!modificado) return;
        modificado = false;
        if (alCambiarModificado != null) alCambiarModificado.run();
    }

    public boolean esVaciaSinTitulo() {
        return archivo == null && !modificado && areaCodigo.getTextoDocumento().isEmpty();
    }

    public boolean coincideCon(File otro) {
        if (archivo == null || otro == null) return false;
        return Objects.equals(normalizarRuta(archivo), normalizarRuta(otro));
    }

    public String getTituloPestana() {
        String base = (archivo != null) ? archivo.getName() : "Sin título";
        return modificado ? base + " •" : base;
    }

    public String getTooltipRuta() {
        return (archivo != null) ? archivo.getAbsolutePath() : "Archivo sin guardar";
    }

    public void enfocar() {
        numeroLinea.sincronizar();
        areaCodigo.requestFocusInWindow();
    }

    private static Lenguaje resolverLenguaje(File archivo, Lenguaje lenguajeDefecto) {
        if (archivo != null) {
            Lenguaje detectado = Lenguaje.desdeExtension(archivo.getName());
            if (detectado != null) return detectado;
        }
        return lenguajeDefecto != null ? lenguajeDefecto : Lenguaje.PIG_LATIN;
    }

    private static Path normalizarRuta(File f) {
        try {
            return f.toPath().toAbsolutePath().normalize();
        } catch (Exception e) {
            return f.getAbsoluteFile().toPath();
        }
    }
}
