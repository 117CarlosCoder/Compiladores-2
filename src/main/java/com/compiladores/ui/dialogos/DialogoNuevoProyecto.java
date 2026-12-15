package com.compiladores.ui.dialogos;

import com.compiladores.ui.tema.TemaUi;
import com.compiladores.ui.util.FabricaComponentes;
import org.kordamp.ikonli.feather.Feather;

import javax.swing.*;
import java.awt.*;
import java.io.File;

public class DialogoNuevoProyecto extends JDialog {

    private final JTextField campoNombre;
    private final JTextField campoUbicacion;
    private boolean confirmado;

    public DialogoNuevoProyecto(Frame padre) {
        super(padre, "Crear Nuevo Proyecto", true);
        setSize(480, 210);
        setLocationRelativeTo(padre);
        setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        campoNombre = new JTextField("mi_proyecto");
        campoNombre.setFont(TemaUi.FUENTE_UI);
        campoUbicacion = new JTextField(new File(".").getAbsolutePath());
        campoUbicacion.setFont(TemaUi.FUENTE_UI);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        form.add(new JLabel("Nombre:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.gridwidth = 2;
        form.add(campoNombre, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.gridwidth = 1;
        form.add(new JLabel("Ubicación:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        form.add(campoUbicacion, gbc);
        gbc.gridx = 2; gbc.weightx = 0;
        form.add(FabricaComponentes.botonSecundario("...", Feather.FOLDER, this::elegirUbicacion), gbc);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        botones.add(FabricaComponentes.botonSecundario("Cancelar", Feather.X, this::dispose));
        botones.add(FabricaComponentes.botonPrimario("Crear Proyecto", Feather.CHECK, () -> {
            confirmado = true;
            dispose();
        }));

        add(form, BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);
    }

    private void elegirUbicacion() {
        JFileChooser fc = new JFileChooser(campoUbicacion.getText());
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            campoUbicacion.setText(fc.getSelectedFile().getAbsolutePath());
        }
    }

    public boolean isConfirmado() { return confirmado; }
    public String getNombreProyecto() { return campoNombre.getText().trim(); }
    public String getUbicacion() { return campoUbicacion.getText().trim(); }
}
