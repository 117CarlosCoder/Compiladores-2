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

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CargadorProyecto {

    public record ResultadoCarga(ProyectoAST proyecto, int totalTokens) {
    }

    public ResultadoCarga cargar(String codigo, Lenguaje lenguaje, String nombreArchivo, File carpetaArchivo, File carpetaRaiz, List<ErrorCompilacion> errores) {
        int[] totalTokens = {0};

        Programa principal = parsearArchivo(codigo, lenguaje, nombreArchivo, errores, totalTokens);
        if (principal == null || !errores.isEmpty()) {
            return new ResultadoCarga(null, totalTokens[0]);
        }

        Map<String, Programa> programasImportados = cargarImports(principal, nombreArchivo, carpetaArchivo, carpetaRaiz, errores, totalTokens);
        return new ResultadoCarga(new ProyectoAST(nombreArchivo, principal, programasImportados), totalTokens[0]);
    }

    private Map<String, Programa> cargarImports(Programa principal, String nombreArchivo, File carpetaArchivo, File carpetaRaiz, List<ErrorCompilacion> errores, int[] totalTokens) {
        Map<String, Programa> programasImportados = new LinkedHashMap<>();
        Set<String> procesados = new HashSet<>();

        for (String rutaImport : principal.getImports()) {
            String rutaRelativa = convertirARutaRelativa(rutaImport);
            if (rutaRelativa == null) {
                errorImport(errores, nombreArchivo, "Ruta de import inválida: " + rutaImport);
            } else if (procesados.add(rutaRelativa)) {
                Programa importado = cargarUnImport(rutaImport, rutaRelativa, nombreArchivo, carpetaArchivo, carpetaRaiz, errores, totalTokens);
                if (importado != null) {
                    programasImportados.put(rutaRelativa, importado);
                }
            }
        }
        return programasImportados;
    }

    private Programa cargarUnImport(String rutaImport, String rutaRelativa, String nombreArchivo, File carpetaArchivo, File carpetaRaiz, List<ErrorCompilacion> errores, int[] totalTokens) {
        File archivoImport = resolverArchivoImport(rutaRelativa, carpetaArchivo, carpetaRaiz);
        if (archivoImport == null) {
            errorImport(errores, nombreArchivo, "No se encontró el archivo importado: " + rutaImport);
            return null;
        }

        Lenguaje langImport = Lenguaje.desdeExtension(archivoImport.getName());
        if (langImport == null) {
            errorImport(errores, nombreArchivo, "Extensión no soportada en import: " + rutaImport);
            return null;
        }

        try {
            String codigoImport = Files.readString(archivoImport.toPath(), StandardCharsets.UTF_8);
            return parsearArchivo(codigoImport, langImport, rutaRelativa, errores, totalTokens);
        } catch (IOException ex) {
            errorImport(errores, nombreArchivo, "Error al leer " + rutaImport + ": " + ex.getMessage());
            return null;
        }
    }

    private void errorImport(List<ErrorCompilacion> errores, String archivo, String mensaje) {
        errores.add(new ErrorCompilacion(ErrorCompilacion.TIPO_IMPORT, archivo, 0, 0, mensaje));
    }

    private Programa parsearArchivo(String codigo, Lenguaje lenguaje, String nombreArchivo, List<ErrorCompilacion> errores, int[] totalTokens) {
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
                yield (errores.size() == erroresAntes) ? (Programa) new ConstructorAstPigLatin().visit(arbol) : null;
            }
            case ZETARIANO -> {
                var arbol = configurarErrores(new zetarianoParser(tokens), registradorErrores).programa();
                yield (errores.size() == erroresAntes) ? (Programa) new ConstructorAstZetariano().visit(arbol) : null;
            }
            case Y -> {
                var arbol = configurarErrores(new yParser(tokens), registradorErrores).programa();
                yield (errores.size() == erroresAntes) ? (Programa) new ConstructorAstY().visit(arbol) : null;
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
        int ultimoPunto = rutaImport.lastIndexOf('.');
        if (ultimoPunto <= 0) return null;
        return rutaImport.substring(0, ultimoPunto).replace('.', '/') + rutaImport.substring(ultimoPunto);
    }

    private File resolverArchivoImport(String rutaRelativa, File carpetaArchivo, File carpetaRaiz) {
        for (File dir : new File[]{carpetaArchivo, carpetaRaiz}) {
            if (dir != null) {
                File candidato = new File(dir, rutaRelativa);
                if (candidato.exists() && candidato.isFile()) return candidato;
            }
        }
        File local = new File(rutaRelativa);
        return (local.exists() && local.isFile()) ? local : null;
    }

    private <T extends Recognizer<?, ?>> T configurarErrores(T recognizer, BaseErrorListener registradorErrores) {
        recognizer.removeErrorListeners();
        recognizer.addErrorListener(registradorErrores);
        return recognizer;
    }
}
