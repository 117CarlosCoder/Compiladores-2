package com.compiladores.servicio;

import com.compiladores.YIndentTokenSource;
import com.compiladores.ast.ProyectoAST;
import com.compiladores.ast.instrucciones.Programa;
import com.compiladores.piglatinLexer;
import com.compiladores.piglatinParser;
import com.compiladores.servicio.modelo.ErrorCompilacion;
import com.compiladores.visitor.ConstructorAstPigLatin;
import com.compiladores.visitor.ConstructorAstY;
import com.compiladores.visitor.ConstructorAstZetariano;
import com.compiladores.yLexer;
import com.compiladores.yParser;
import com.compiladores.zetarianoLexer;
import com.compiladores.zetarianoParser;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CargadorProyecto {

    public record ResultadoCarga(ProyectoAST proyecto, int totalTokens, Map<String, ParseTree> arbolesSintacticos) {
    }

    public ResultadoCarga cargar(String codigo, Lenguaje lenguaje, String nombreArchivo, File carpetaArchivo, File carpetaRaiz, List<ErrorCompilacion> errores) {
        int[] totalTokens = {0};
        Map<String, ParseTree> arboles = new LinkedHashMap<>();

        Programa principal = parsearArchivo(codigo, lenguaje, nombreArchivo, arboles, errores, totalTokens);
        if (principal == null || !errores.isEmpty()) {
            return new ResultadoCarga(null, totalTokens[0], arboles);
        }

        File raizEfectiva = deducirRaizProyecto(principal, carpetaArchivo, carpetaRaiz);
        Map<String, Programa> programasImportados = new LinkedHashMap<>();
        Set<Path> archivosProcesados = new HashSet<>();

        if (carpetaArchivo != null && nombreArchivo != null) {
            File principalReal = new File(carpetaArchivo, new File(nombreArchivo).getName());
            if (principalReal.exists()) {
                archivosProcesados.add(normalizar(principalReal));
            }
        }

        cargarImportsRecursivo(principal, nombreArchivo, carpetaArchivo, raizEfectiva,
                programasImportados, arboles, archivosProcesados, errores, totalTokens);

        return new ResultadoCarga(new ProyectoAST(nombreArchivo, principal, programasImportados), totalTokens[0], arboles);
    }

    private void cargarImportsRecursivo(Programa origen, String nombreOrigen, File carpetaArchivo, File carpetaRaiz,
                                        Map<String, Programa> programasImportados, Map<String, ParseTree> arboles,
                                        Set<Path> procesados, List<ErrorCompilacion> errores, int[] totalTokens) {
        for (String rutaImport : origen.getImports()) {
            if (rutaImport.endsWith(".*")) {
                cargarImportComodin(rutaImport, nombreOrigen, carpetaArchivo, carpetaRaiz,
                        programasImportados, arboles, procesados, errores, totalTokens);
                continue;
            }

            String rutaRelativa = convertirARutaRelativa(rutaImport);
            if (rutaRelativa == null) {
                errorImport(errores, nombreOrigen, "Ruta de import inválida: " + rutaImport);
                continue;
            }

            File archivoImport = resolverArchivoImport(rutaRelativa, carpetaArchivo, carpetaRaiz);
            if (archivoImport == null) {
                errorImport(errores, nombreOrigen, "No se encontró el archivo importado: " + rutaImport);
                continue;
            }
            cargarArchivoImportado(archivoImport, rutaRelativa, rutaImport, nombreOrigen,
                    carpetaArchivo, carpetaRaiz, programasImportados, arboles, procesados, errores, totalTokens);
        }
    }

    private void cargarImportComodin(String rutaImport, String nombreOrigen, File carpetaArchivo, File carpetaRaiz,
                                     Map<String, Programa> programasImportados, Map<String, ParseTree> arboles,
                                     Set<Path> procesados, List<ErrorCompilacion> errores, int[] totalTokens) {
        String paquete = rutaImport.substring(0, rutaImport.length() - 2);
        String carpetaRelativa = paquete.replace('.', '/');
        File directorio = resolverDirectorioImport(carpetaRelativa, carpetaArchivo, carpetaRaiz);
        if (directorio == null) {
            errorImport(errores, nombreOrigen, "No se encontró el paquete importado: " + rutaImport);
            return;
        }

        File[] archivos = directorio.listFiles((dir, name) -> name.endsWith(".z") || name.endsWith(".y"));
        if (archivos == null) return;
        Arrays.sort(archivos, Comparator.comparing(File::getName));

        for (File f : archivos) {
            String rutaRel = carpetaRelativa + "/" + f.getName();
            cargarArchivoImportado(f, rutaRel, rutaImport, nombreOrigen,
                    carpetaArchivo, carpetaRaiz, programasImportados, arboles, procesados, errores, totalTokens);
        }
    }

    private void cargarArchivoImportado(File archivoImport, String rutaRelativa, String rutaImportOriginal,
                                        String nombreOrigen, File carpetaArchivo, File carpetaRaiz,
                                        Map<String, Programa> programasImportados, Map<String, ParseTree> arboles,
                                        Set<Path> procesados, List<ErrorCompilacion> errores, int[] totalTokens) {
        if (!procesados.add(normalizar(archivoImport))) return;

        Lenguaje langImport = Lenguaje.desdeExtension(archivoImport.getName());
        if (langImport == null) {
            errorImport(errores, nombreOrigen, "Extensión no soportada en import: " + rutaImportOriginal);
            return;
        }

        try {
            String codigoImport = Files.readString(archivoImport.toPath(), StandardCharsets.UTF_8);
            Programa importado = parsearArchivo(codigoImport, langImport, rutaRelativa, arboles, errores, totalTokens);
            if (importado != null) {
                programasImportados.put(rutaRelativa, importado);
                if (!importado.getImports().isEmpty()) {
                    cargarImportsRecursivo(importado, rutaRelativa, archivoImport.getParentFile(), carpetaRaiz,
                            programasImportados, arboles, procesados, errores, totalTokens);
                }
            }
        } catch (IOException ex) {
            errorImport(errores, nombreOrigen, "Error al leer " + rutaImportOriginal + ": " + ex.getMessage());
        }
    }

    private void errorImport(List<ErrorCompilacion> errores, String archivo, String mensaje) {
        errores.add(new ErrorCompilacion(ErrorCompilacion.TIPO_IMPORT, archivo, 0, 0, mensaje));
    }

    private Programa parsearArchivo(String codigo, Lenguaje lenguaje, String nombreArchivo,
                                    Map<String, ParseTree> arboles, List<ErrorCompilacion> errores, int[] totalTokens) {
        if (lenguaje == null) {
            errores.add(new ErrorCompilacion(ErrorCompilacion.TIPO_SISTEMA, nombreArchivo, 0, 0, "Lenguaje no especificado."));
            return null;
        }

        int erroresAntes = errores.size();
        BaseErrorListener registradorErrores = crearRegistradorErrores(nombreArchivo, errores);
        CharStream input = CharStreams.fromString(codigo);
        CommonTokenStream tokens = crearTokenStream(lenguaje, input, registradorErrores);

        Programa ast = switch (lenguaje) {
            case PIG_LATIN -> {
                var arbol = configurarErrores(new piglatinParser(tokens), registradorErrores).programa();
                if (errores.size() == erroresAntes) {
                    arboles.put(nombreArchivo, arbol);
                    yield (Programa) new ConstructorAstPigLatin().visit(arbol);
                }
                yield null;
            }
            case ZETARIANO -> {
                var arbol = configurarErrores(new zetarianoParser(tokens), registradorErrores).programa();
                if (errores.size() == erroresAntes) {
                    arboles.put(nombreArchivo, arbol);
                    yield (Programa) new ConstructorAstZetariano().visit(arbol);
                }
                yield null;
            }
            case Y -> {
                var arbol = configurarErrores(new yParser(tokens), registradorErrores).programa();
                if (errores.size() == erroresAntes) {
                    arboles.put(nombreArchivo, arbol);
                    yield (Programa) new ConstructorAstY().visit(arbol);
                }
                yield null;
            }
        };

        totalTokens[0] += Math.max(0, tokens.size() - 1);
        return ast;
    }

    private CommonTokenStream crearTokenStream(Lenguaje lenguaje, CharStream input, BaseErrorListener registradorErrores) {
        TokenSource fuente = switch (lenguaje) {
            case PIG_LATIN -> configurarErrores(new piglatinLexer(input), registradorErrores);
            case ZETARIANO -> configurarErrores(new zetarianoLexer(input), registradorErrores);
            case Y -> new YIndentTokenSource(configurarErrores(new yLexer(input), registradorErrores));
        };
        return new CommonTokenStream(fuente);
    }

    private BaseErrorListener crearRegistradorErrores(String nombreArchivo, List<ErrorCompilacion> errores) {
        return new BaseErrorListener() {
            @Override
            public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line, int charPositionInLine, String msg, RecognitionException e) {
                String tipo = (recognizer instanceof Lexer) ? ErrorCompilacion.TIPO_LEXICO : ErrorCompilacion.TIPO_SINTACTICO;
                errores.add(new ErrorCompilacion(tipo, nombreArchivo, line, charPositionInLine, msg));
            }
        };
    }

    private String convertirARutaRelativa(String rutaImport) {
        if (rutaImport == null || rutaImport.isBlank()) return null;
        if (rutaImport.endsWith(".z") || rutaImport.endsWith(".y") || rutaImport.endsWith(".pig")) {
            int ultimoPunto = rutaImport.lastIndexOf('.');
            if (ultimoPunto <= 0) return null;
            return rutaImport.substring(0, ultimoPunto).replace('.', '/') + rutaImport.substring(ultimoPunto);
        }
        // Import estilo Java en Zetariano sin extensión (ej. modelos.Nodo -> modelos/Nodo.z)
        return rutaImport.replace('.', '/') + ".z";
    }

    private File deducirRaizProyecto(Programa principal, File carpetaArchivo, File carpetaRaiz) {
        if (carpetaRaiz != null) return carpetaRaiz;
        if (carpetaArchivo == null) return null;
        if (principal.getPaquete() != null && !principal.getPaquete().isBlank()) {
            File actual = carpetaArchivo;
            int niveles = principal.getPaquete().split("\\.").length;
            for (int i = 0; i < niveles && actual.getParentFile() != null; i++) {
                actual = actual.getParentFile();
            }
            return actual;
        }
        return carpetaArchivo;
    }

    private List<File> basesDeBusqueda(File carpetaArchivo, File carpetaRaiz) {
        List<File> bases = new ArrayList<>();
        if (carpetaArchivo != null) bases.add(carpetaArchivo);
        if (carpetaRaiz != null) bases.add(carpetaRaiz);
        if (carpetaArchivo != null && carpetaArchivo.getParentFile() != null) {
            bases.add(carpetaArchivo.getParentFile());
        }
        return bases;
    }

    private File resolverArchivoImport(String rutaRelativa, File carpetaArchivo, File carpetaRaiz) {
        for (File dir : basesDeBusqueda(carpetaArchivo, carpetaRaiz)) {
            File candidato = new File(dir, rutaRelativa);
            if (candidato.exists() && candidato.isFile()) return candidato;
        }
        File local = new File(rutaRelativa);
        return (local.exists() && local.isFile()) ? local : null;
    }

    private File resolverDirectorioImport(String carpetaRelativa, File carpetaArchivo, File carpetaRaiz) {
        for (File dir : basesDeBusqueda(carpetaArchivo, carpetaRaiz)) {
            File candidato = new File(dir, carpetaRelativa);
            if (candidato.exists() && candidato.isDirectory()) return candidato;
        }
        File local = new File(carpetaRelativa);
        return (local.exists() && local.isDirectory()) ? local : null;
    }

    private Path normalizar(File f) {
        try {
            return f.toPath().toAbsolutePath().normalize();
        } catch (Exception e) {
            return f.getAbsoluteFile().toPath();
        }
    }

    private <T extends Recognizer<?, ?>> T configurarErrores(T recognizer, BaseErrorListener registradorErrores) {
        recognizer.removeErrorListeners();
        recognizer.addErrorListener(registradorErrores);
        return recognizer;
    }
}
