package com.compiladores.c3d.ejecucion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class ExtractorTinyCC {

    private static Path dirTccCache;

    private ExtractorTinyCC() {
    }

    public static List<String> construirComandoEjecucion(Path archivoC) throws IOException {
        Path raiz = asegurarExtraido();
        if (esWindows()) {
            return List.of(raiz.resolve("tcc.exe").toString(), "-B" + raiz,
                    "-I" + raiz.resolve("include"), "-run", archivoC.toString());
        }
        Path libcInc = raiz.resolve("include/libc");
        Path inc = Files.exists(libcInc) ? libcInc : raiz.resolve("lib/tcc/include");
        return List.of(raiz.resolve("bin/tcc").toString(), "-B" + raiz.resolve("lib/tcc"),
                "-I" + inc, "-run", archivoC.toString());
    }

    private static synchronized Path asegurarExtraido() throws IOException {
        if (dirTccCache != null && Files.exists(dirTccCache)) return dirTccCache;

        Path destino = Path.of(System.getProperty("java.io.tmpdir"), "compiladores2-tcc-2026");
        Path raiz = destino.resolve("tcc");
        Path exe = raiz.resolve(esWindows() ? "tcc.exe" : "bin/tcc");

        if (!Files.exists(exe)) {
            descomprimirDesdeClasspath(recursoZipParaSistema(), destino);
            if (!esWindows() && Files.exists(exe)) exe.toFile().setExecutable(true);
        }
        dirTccCache = raiz;
        return raiz;
    }

    private static String recursoZipParaSistema() {
        String os = System.getProperty("os.name", "").toLowerCase();
        String arch = System.getProperty("os.arch", "").toLowerCase();
        String bits = arch.contains("64") ? "x64" : "x86";
        if (os.contains("win")) return "/eu/mihosoft/vtcc/tccdist/windows/" + bits + "/tcc.zip";
        if (os.contains("mac") || os.contains("darwin")) return "/eu/mihosoft/vtcc/tccdist/osx/tcc.zip";
        if (arch.contains("aarch64") || arch.contains("arm64")) return "/eu/mihosoft/vtcc/tccdist/linux/arm64/tcc.zip";
        return "/eu/mihosoft/vtcc/tccdist/linux/" + bits + "/tcc.zip";
    }

    private static void descomprimirDesdeClasspath(String recurso, Path destino) throws IOException {
        Path normDest = destino.toAbsolutePath().normalize();
        try (InputStream is = ExtractorTinyCC.class.getResourceAsStream(recurso)) {
            if (is == null) throw new IOException("TinyCC embebido no encontrado: " + recurso);
            try (ZipInputStream zis = new ZipInputStream(is)) {
                for (ZipEntry e = zis.getNextEntry(); e != null; e = zis.getNextEntry()) {
                    Path salida = normDest.resolve(e.getName()).normalize();
                    if (!salida.startsWith(normDest)) continue;
                    if (e.isDirectory()) Files.createDirectories(salida);
                    else {
                        Files.createDirectories(salida.getParent());
                        Files.copy(zis, salida, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        }
    }

    static boolean esWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
