package com.compiladores.ui.dialogos;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class UtilidadArchivos {

    private UtilidadArchivos() {
    }

    public static File crearArchivo(File carpetaDestino, String nombre) throws IOException {
        File nuevo = new File(carpetaDestino, nombre.trim());
        if (nuevo.exists()) {
            throw new IOException("Ya existe '" + nuevo.getName() + "' en esta carpeta.");
        }
        Files.createDirectories(carpetaDestino.toPath());
        Files.createFile(nuevo.toPath());
        return nuevo;
    }

    public static File crearCarpeta(File carpetaDestino, String nombre) throws IOException {
        File nueva = new File(carpetaDestino, nombre.trim());
        if (nueva.exists()) {
            throw new IOException("Ya existe '" + nueva.getName() + "' en esta carpeta.");
        }
        Files.createDirectories(nueva.toPath());
        return nueva;
    }

    public static File renombrar(File origen, String nuevoNombre) throws IOException {
        File destino = new File(origen.getParentFile(), nuevoNombre.trim());
        if (destino.exists()) {
            throw new IOException("Ya existe '" + destino.getName() + "'.");
        }
        Files.move(origen.toPath(), destino.toPath());
        return destino;
    }

    public static void eliminarRecursivo(File objetivo) throws IOException {
        if (objetivo == null || !objetivo.exists()) return;
        if (objetivo.isDirectory()) {
            File[] hijos = objetivo.listFiles();
            if (hijos != null) {
                for (File hijo : hijos) {
                    eliminarRecursivo(hijo);
                }
            }
        }
        Files.delete(objetivo.toPath());
    }

    public static void comprimirEnZip(File origen, File destinoZip) throws IOException {
        Path rutaZip = destinoZip.toPath().toAbsolutePath().normalize();
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(destinoZip))) {
            if (origen.isFile()) {
                agregarEntradaArchivo(origen, origen.getName(), zos);
            } else {
                agregarCarpetaAlZip(origen, origen.getName(), rutaZip, zos);
            }
        }
    }

    private static void agregarCarpetaAlZip(File carpeta, String prefijo, Path rutaZip, ZipOutputStream zos) throws IOException {
        File[] hijos = carpeta.listFiles();
        if (hijos == null || hijos.length == 0) {
            zos.putNextEntry(new ZipEntry(prefijo + "/"));
            zos.closeEntry();
            return;
        }
        for (File hijo : hijos) {
            if (hijo.isHidden() || hijo.getName().startsWith(".")) continue;
            if (hijo.toPath().toAbsolutePath().normalize().equals(rutaZip)) continue;
            String rutaEntrada = prefijo + "/" + hijo.getName();
            if (hijo.isDirectory()) {
                agregarCarpetaAlZip(hijo, rutaEntrada, rutaZip, zos);
            } else {
                agregarEntradaArchivo(hijo, rutaEntrada, zos);
            }
        }
    }

    private static void agregarEntradaArchivo(File archivo, String nombreEntrada, ZipOutputStream zos) throws IOException {
        zos.putNextEntry(new ZipEntry(nombreEntrada));
        Files.copy(archivo.toPath(), zos);
        zos.closeEntry();
    }
}
