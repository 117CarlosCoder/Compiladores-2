package com.compiladores.c3d.ejecucion;

import lombok.Getter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;


public final class EjecutorC {

    public record ResultadoEjecucionC(boolean exito, int exitCode, String stdout, String stderr, String motorUsado) {
    }

    public static final class ProcesoC {
        @Getter
        private final Process proceso;
        @Getter
        private final String motorUsado;
        private final List<Path> temporales;

        ProcesoC(Process proceso, String motorUsado, List<Path> temporales) {
            this.proceso = proceso;
            this.motorUsado = motorUsado;
            this.temporales = temporales;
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
            limpiarTemporales();
        }

        public void limpiarTemporales() {
            for (Path p : temporales) {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static volatile String compiladorNativoCache;
    private static volatile boolean nativoVerificado = false;

    private EjecutorC() {
    }

    public static ResultadoEjecucionC ejecutar(String codigoC, String stdinTexto, long timeoutMs) {
        return ejecutarConMotor(codigoC, stdinTexto, timeoutMs, false);
    }

    public static ResultadoEjecucionC ejecutarSoloTccEmbebido(String codigoC, String stdinTexto, long timeoutMs) {
        return ejecutarConMotor(codigoC, stdinTexto, timeoutMs, true);
    }

    public static ProcesoC iniciarInteractivo(String codigoC) throws IOException, InterruptedException {
        return prepararProceso(codigoC, false);
    }

    private static ResultadoEjecucionC ejecutarConMotor(String codigoC, String stdinTexto, long timeoutMs, boolean forzarTcc) {
        if (codigoC == null || codigoC.isBlank()) {
            return new ResultadoEjecucionC(false, -1, "", "No hay código C para ejecutar.", "ninguno");
        }

        ProcesoC proc = null;
        try {
            proc = prepararProceso(codigoC, forzarTcc);
            Process p = proc.getProceso();

            if (stdinTexto != null && !stdinTexto.isEmpty()) {
                OutputStream os = p.getOutputStream();
                os.write(stdinTexto.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
            p.getOutputStream().close();

            StringBuilder out = new StringBuilder();
            StringBuilder err = new StringBuilder();
            Thread tOut = leerFlujoAsync(p.getInputStream(), out);
            Thread tErr = leerFlujoAsync(p.getErrorStream(), err);

            boolean termino = p.waitFor(Math.max(500, timeoutMs), TimeUnit.MILLISECONDS);
            if (!termino) {
                p.destroyForcibly();
                return new ResultadoEjecucionC(false, -1, out.toString(),
                        err + "\nTiempo límite de ejecución excedido (" + timeoutMs + " ms).", proc.getMotorUsado());
            }
            tOut.join(1000);
            tErr.join(1000);
            int code = p.exitValue();
            return new ResultadoEjecucionC(code == 0, code, out.toString(), err.toString(), proc.getMotorUsado());
        } catch (Exception ex) {
            return new ResultadoEjecucionC(false, -1, "", ex.getMessage(),
                    proc != null ? proc.getMotorUsado() : "ninguno");
        } finally {
            if (proc != null) proc.limpiarTemporales();
        }
    }

    private static ProcesoC prepararProceso(String codigoC, boolean forzarTcc) throws IOException, InterruptedException {
        String codigoEjecutable = codigoC.replaceFirst(
                "int main\\(\\)\\s*\\{",
                "int main() {\n    setbuf(stdout, NULL);");

        Path archivoC = Files.createTempFile("compilador_c3d_", ".c");
        Files.writeString(archivoC, codigoEjecutable, StandardCharsets.UTF_8);
        List<Path> temps = new ArrayList<>();
        temps.add(archivoC);

        String nativo = forzarTcc ? null : detectarCompiladorNativo();
        if (nativo != null) {
            String extBin = ExtractorTinyCC.esWindows() ? ".exe" : "";
            Path binario = Files.createTempFile("compilador_c3d_bin_", extBin);
            temps.add(binario);

            Process comp = new ProcessBuilder(nativo, "-O0", archivoC.toString(), "-o", binario.toString())
                    .redirectErrorStream(true)
                    .start();
            String salidaComp = new String(comp.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int rc = comp.waitFor();
            if (rc != 0) {
                for (Path p : temps) Files.deleteIfExists(p);
                throw new IOException("Error al compilar con " + nativo + ":\n" + salidaComp);
            }
            Process ejec = new ProcessBuilder(binario.toString()).redirectErrorStream(true).start();
            return new ProcesoC(ejec, nativo + " (nativo)", temps);
        }

        List<String> cmd = ExtractorTinyCC.construirComandoEjecucion(archivoC);
        Process ejec = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        return new ProcesoC(ejec, "TinyCC embebido (Maven)", temps);
    }

    private static String detectarCompiladorNativo() {
        if (nativoVerificado) return compiladorNativoCache;
        synchronized (EjecutorC.class) {
            if (nativoVerificado) return compiladorNativoCache;
            for (String candidato : List.of("gcc", "clang", "cc")) {
                if (comandoDisponible(candidato)) {
                    compiladorNativoCache = candidato;
                    break;
                }
            }
            nativoVerificado = true;
            return compiladorNativoCache;
        }
    }

    private static boolean comandoDisponible(String cmd) {
        try {
            Process p = new ProcessBuilder(cmd, "--version").start();
            return p.waitFor(2, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static Thread leerFlujoAsync(InputStream is, StringBuilder destino) {
        Thread t = new Thread(() -> {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                char[] buf = new char[1024];
                int n;
                while ((n = br.read(buf)) != -1) {
                    destino.append(buf, 0, n);
                }
            } catch (IOException ignored) {
            }
        });
        t.setDaemon(true);
        t.start();
        return t;
    }
}
