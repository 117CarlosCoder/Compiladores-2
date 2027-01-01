package com.compiladores.riscv.ejecucion;

import com.compiladores.c3d.ejecucion.EjecutorC;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class EjecutorRiscV {

    private static final String RECURSO_RARS = "/herramientas/rars1_6.jar";
    private static Path rutaRarsCache;

    public record ResultadoEjecucionRiscV(boolean exito, int exitCode, String stdout, String stderr) {
    }

    public static final class ProcesoRiscV {
        @Getter
        private final Process proceso;
        private final Path archivoTemp;

        ProcesoRiscV(Process proceso, Path archivoTemp) {
            this.proceso = proceso;
            this.archivoTemp = archivoTemp;
        }

        public void escribirLineaStdin(String linea) throws IOException {
            OutputStream os = proceso.getOutputStream();
            os.write((linea + "\n").getBytes(StandardCharsets.UTF_8));
            os.flush();
        }

        public void detener() {
            if (proceso.isAlive()) {
                proceso.destroyForcibly();
            }
            limpiarTemporal();
        }

        public void limpiarTemporal() {
            try {
                if (archivoTemp != null) Files.deleteIfExists(archivoTemp);
            } catch (IOException ignored) {
            }
        }
    }

    private EjecutorRiscV() {
    }

    public static ResultadoEjecucionRiscV ejecutar(String codigoAsm, String stdinTexto, long timeoutMs) {
        if (codigoAsm == null || codigoAsm.isBlank()) {
            return new ResultadoEjecucionRiscV(false, -1, "", "No hay código RISC-V para ejecutar.");
        }

        ProcesoRiscV proc = null;
        try {
            proc = iniciarInteractivo(codigoAsm);
            Process p = proc.getProceso();

            if (stdinTexto != null && !stdinTexto.isEmpty()) {
                OutputStream os = p.getOutputStream();
                os.write(stdinTexto.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
            p.getOutputStream().close();

            StringBuilder out = new StringBuilder();
            StringBuilder err = new StringBuilder();
            Thread tOut = EjecutorC.leerFlujoAsync(p.getInputStream(), out);
            Thread tErr = EjecutorC.leerFlujoAsync(p.getErrorStream(), err);

            boolean termino = p.waitFor(Math.max(500, timeoutMs), TimeUnit.MILLISECONDS);
            if (!termino) {
                p.destroyForcibly();
                return new ResultadoEjecucionRiscV(false, -1, out.toString(),
                        err + "\nTiempo límite de ejecución excedido (" + timeoutMs + " ms).");
            }
            tOut.join(1000);
            tErr.join(1000);
            int code = p.exitValue();
            return new ResultadoEjecucionRiscV(code == 0, code, out.toString(), err.toString());
        } catch (Exception ex) {
            return new ResultadoEjecucionRiscV(false, -1, "", ex.getMessage());
        } finally {
            if (proc != null) proc.limpiarTemporal();
        }
    }

    public static ProcesoRiscV iniciarInteractivo(String codigoAsm) throws IOException {
        Path rarsJar = asegurarRarsExtraido();
        Path archivoAsm = Files.createTempFile("compilador_riscv_", ".s");
        Files.writeString(archivoAsm, codigoAsm, StandardCharsets.UTF_8);

        List<String> cmd = List.of(
                obtenerComandoJava(),
                "-jar", rarsJar.toString(),
                "nc", "sm", "ae1", "se2",
                archivoAsm.toString()
        );
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        return new ProcesoRiscV(p, archivoAsm);
    }

    private static synchronized Path asegurarRarsExtraido() throws IOException {
        if (rutaRarsCache != null && Files.exists(rutaRarsCache)) return rutaRarsCache;

        String env = System.getenv("RARS_JAR");
        if (env != null && !env.isBlank() && Files.exists(Path.of(env))) {
            rutaRarsCache = Path.of(env);
            return rutaRarsCache;
        }

        Path destino = Path.of(System.getProperty("java.io.tmpdir"), "compiladores2-rars-1.6", "rars1_6.jar");
        if (!Files.exists(destino)) {
            Files.createDirectories(destino.getParent());
            try (InputStream is = EjecutorRiscV.class.getResourceAsStream(RECURSO_RARS)) {
                if (is == null) {
                    throw new IOException("No se encontró rars1_6.jar embebido en " + RECURSO_RARS);
                }
                Files.copy(is, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        rutaRarsCache = destino;
        return destino;
    }

    private static String obtenerComandoJava() {
        String bin = System.getProperty("os.name", "").toLowerCase().contains("win") ? "java.exe" : "java";
        Path javaBin = Path.of(System.getProperty("java.home"), "bin", bin);
        return Files.exists(javaBin) ? javaBin.toString() : "java";
    }
}
