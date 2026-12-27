package com.compiladores.ui.consola;

import com.compiladores.ui.tema.TemaUi;
import lombok.Getter;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;

public class PanelImagenZoom extends JPanel {

    private static final double ZOOM_MIN = 0.01;
    private static final double ZOOM_MAX = 6.0;
    private static final int MAX_BLOQUE = 16000;

    @Getter
    private BufferedImage imagen;
    private double escala = 1.0;
    private double offsetX = 0;
    private double offsetY = 0;
    private Point puntoArrastre;
    private String mensajeEstado = "Compila un archivo para visualizar el árbol AST.";
    private IntConsumer alCambiarZoom;

    public PanelImagenZoom() {
        super(true);
        setOpaque(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        MouseAdapter raton = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (imagen != null) puntoArrastre = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (puntoArrastre != null) {
                    puntoArrastre = null;
                    repaint();
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (imagen == null || puntoArrastre == null) return;
                offsetX += e.getX() - puntoArrastre.x;
                offsetY += e.getY() - puntoArrastre.y;
                puntoArrastre = e.getPoint();
                repaint();
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (imagen == null) return;
                if (e.isShiftDown()) {
                    offsetX -= e.getWheelRotation() * 140.0;
                    repaint();
                } else {
                    aplicarZoomEn(e.getWheelRotation() < 0 ? 1.15 : 0.85, e.getX(), e.getY());
                }
            }
        };

        addMouseListener(raton);
        addMouseMotionListener(raton);
        addMouseWheelListener(raton);
    }

    public void setAlCambiarZoom(IntConsumer listener) {
        this.alCambiarZoom = listener;
        notificarZoom();
    }

    public void setImagen(BufferedImage img) {
        this.imagen = img;
        if (img != null) ajustarALaVentana();
        else restablecerZoom();
    }

    public void setMensajeEstado(String mensaje) {
        this.mensajeEstado = mensaje != null ? mensaje : "";
        repaint();
    }

    public void acercar() {
        aplicarZoomEn(1.25, getWidth() / 2.0, getHeight() / 2.0);
    }

    public void alejar() {
        aplicarZoomEn(0.8, getWidth() / 2.0, getHeight() / 2.0);
    }

    public void restablecerZoom() {
        this.escala = 1.0;
        centrar();
    }

    public void ajustarALaVentana() {
        if (imagen == null || getWidth() <= 20 || getHeight() <= 20) {
            restablecerZoom();
            return;
        }
        double sx = (getWidth() - 24.0) / imagen.getWidth();
        double sy = (getHeight() - 24.0) / imagen.getHeight();
        this.escala = Math.max(ZOOM_MIN, Math.min(1.0, Math.min(sx, sy)));
        centrar();
    }

    private void centrar() {
        if (imagen != null) {
            this.offsetX = (getWidth() - imagen.getWidth() * escala) / 2.0;
            this.offsetY = (getHeight() - imagen.getHeight() * escala) / 2.0;
        } else {
            this.offsetX = 0;
            this.offsetY = 0;
        }
        notificarZoom();
        repaint();
    }

    private void aplicarZoomEn(double factor, double pivoteX, double pivoteY) {
        double nueva = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, escala * factor));
        if (nueva == escala) return;
        double imgX = (pivoteX - offsetX) / escala;
        double imgY = (pivoteY - offsetY) / escala;
        this.escala = nueva;
        this.offsetX = pivoteX - imgX * escala;
        this.offsetY = pivoteY - imgY * escala;
        notificarZoom();
        repaint();
    }

    private void notificarZoom() {
        if (alCambiarZoom != null) alCambiarZoom.accept((int) Math.round(escala * 100));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            if (imagen == null) {
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(TemaUi.colorTextoSecundario());
                g2.setFont(TemaUi.FUENTE_UI);
                FontMetrics fm = g2.getFontMetrics();
                int x = Math.max(16, (getWidth() - fm.stringWidth(mensajeEstado)) / 2);
                int y = Math.max(24, (getHeight() + fm.getAscent()) / 2);
                g2.drawString(mensajeEstado, x, y);
                return;
            }

            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    puntoArrastre != null
                            ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                            : RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            dibujarPorcionVisible(g2);
        } finally {
            g2.dispose();
        }
    }

    // Dibuja solo el área visible en bloques <= 16000 px para evitar el límite de 32767 px de X11 (parpadeo/trabado)
    private void dibujarPorcionVisible(Graphics2D g2) {
        int dx1 = Math.max(0, (int) Math.floor(offsetX));
        int dy1 = Math.max(0, (int) Math.floor(offsetY));
        int dx2 = Math.min(getWidth(), (int) Math.ceil(offsetX + imagen.getWidth() * escala));
        int dy2 = Math.min(getHeight(), (int) Math.ceil(offsetY + imagen.getHeight() * escala));
        if (dx2 <= dx1 || dy2 <= dy1) return;

        int sx1 = Math.max(0, (int) Math.floor((dx1 - offsetX) / escala));
        int sy1 = Math.max(0, (int) Math.floor((dy1 - offsetY) / escala));
        int sx2 = Math.min(imagen.getWidth(), (int) Math.ceil((dx2 - offsetX) / escala));
        int sy2 = Math.min(imagen.getHeight(), (int) Math.ceil((dy2 - offsetY) / escala));
        if (sx2 <= sx1 || sy2 <= sy1) return;

        for (int tx = sx1; tx < sx2; tx += MAX_BLOQUE) {
            int tw = Math.min(MAX_BLOQUE, sx2 - tx);
            for (int ty = sy1; ty < sy2; ty += MAX_BLOQUE) {
                int th = Math.min(MAX_BLOQUE, sy2 - ty);
                int rx1 = (int) Math.round(offsetX + tx * escala);
                int ry1 = (int) Math.round(offsetY + ty * escala);
                int rx2 = (int) Math.round(offsetX + (tx + tw) * escala);
                int ry2 = (int) Math.round(offsetY + (ty + th) * escala);
                if (rx2 > rx1 && ry2 > ry1) {
                    g2.drawImage(imagen.getSubimage(tx, ty, tw, th), rx1, ry1, rx2 - rx1, ry2 - ry1, null);
                }
            }
        }
    }
}
