package com.compiladores.ui.servicio;

import com.compiladores.YIndentTokenSource;
import com.compiladores.ast.instrucciones.Programa;
import com.compiladores.piglatinLexer;
import com.compiladores.piglatinParser;
import com.compiladores.semantico.constructor.ConstructorTablaSimbolos;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.visitor.ConstructorAstPigLatin;
import com.compiladores.visitor.ConstructorAstY;
import com.compiladores.visitor.ConstructorAstZetariano;
import com.compiladores.yLexer;
import com.compiladores.yParser;
import com.compiladores.zetarianoLexer;
import com.compiladores.zetarianoParser;
import lombok.Getter;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class VerificadorLenguaje {

    @Getter
    public static class ResultadoVerificacion {
        private final boolean exito;
        private final String salidaConsola;
        private final List<String> errores;
        private final List<Simbolo> simbolos;
        private final String resumenEstado;

        public ResultadoVerificacion(boolean exito, String salidaConsola, List<String> errores,
                                     List<Simbolo> simbolos, String resumenEstado) {
            this.exito = exito;
            this.salidaConsola = salidaConsola;
            this.errores = errores;
            this.simbolos = simbolos;
            this.resumenEstado = resumenEstado;
        }
    }

    public ResultadoVerificacion verificar(String codigo, String lenguaje, String nombreArchivo) {
        List<String> errores = new ArrayList<>();
        StringBuilder consola = new StringBuilder();

        BaseErrorListener capturador = new BaseErrorListener() {
            @Override
            public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                                    int line, int charPositionInLine, String msg, RecognitionException e) {
                String tipo = (recognizer instanceof Lexer) ? "LÉXICO" : "SINTÁCTICO";
                errores.add(String.format("[%s %d:%d] %s", tipo, line, charPositionInLine, msg));
            }
        };

        consola.append("Iniciando verificación: ").append(nombreArchivo)
                .append(" (").append(lenguaje).append(")\n\n");

        CharStream input = CharStreams.fromString(codigo);
        CommonTokenStream tokens;
        Programa ast = null;

        switch (lenguaje) {
            case "Pig Latin (.pig)" -> {
                piglatinLexer lexer = new piglatinLexer(input);
                lexer.removeErrorListeners();
                lexer.addErrorListener(capturador);
                tokens = new CommonTokenStream(lexer);
                piglatinParser parser = new piglatinParser(tokens);
                parser.removeErrorListeners();
                parser.addErrorListener(capturador);
                ParseTree arbol = parser.programa();
                if (errores.isEmpty()) {
                    ast = (Programa) new ConstructorAstPigLatin().visit(arbol);
                }
            }
            case "Zetariano (.z)" -> {
                zetarianoLexer lexer = new zetarianoLexer(input);
                lexer.removeErrorListeners();
                lexer.addErrorListener(capturador);
                tokens = new CommonTokenStream(lexer);
                zetarianoParser parser = new zetarianoParser(tokens);
                parser.removeErrorListeners();
                parser.addErrorListener(capturador);
                ParseTree arbol = parser.programa();
                if (errores.isEmpty()) {
                    ast = (Programa) new ConstructorAstZetariano().visit(arbol);
                }
            }
            case "Y? (.y)" -> {
                yLexer lexer = new yLexer(input);
                lexer.removeErrorListeners();
                lexer.addErrorListener(capturador);
                tokens = new CommonTokenStream(new YIndentTokenSource(lexer));
                yParser parser = new yParser(tokens);
                parser.removeErrorListeners();
                parser.addErrorListener(capturador);
                ParseTree arbol = parser.programa();
                if (errores.isEmpty()) {
                    ast = (Programa) new ConstructorAstY().visit(arbol);
                }
            }
            default -> {
                errores.add("Lenguaje no soportado: " + lenguaje);
                return new ResultadoVerificacion(false, "Lenguaje no soportado.\n", errores,
                        Collections.emptyList(), "Error de lenguaje");
            }
        }

        int totalTokens = Math.max(0, tokens.size() - 1);
        if (errores.isEmpty()) {
            consola.append("[OK] Análisis léxico y sintáctico correcto (").append(totalTokens).append(" tokens)\n");
            List<Simbolo> simbolos = Collections.emptyList();
            if (ast != null) {
                consola.append("[OK] AST construido (").append(ast.getGlobales().size())
                        .append(" globales, ").append(ast.getAmbito().size()).append(" instrucciones)\n");
                TablaSimbolos tabla = new ConstructorTablaSimbolos().construir(ast, nombreArchivo);
                simbolos = tabla.getHistorial();
                consola.append("[OK] Tabla de símbolos construida (").append(simbolos.size()).append(" símbolo(s))\n");
            }
            consola.append("\n[FIN] Verificación finalizada sin errores.");
            return new ResultadoVerificacion(true, consola.toString(), errores, simbolos,
                    "Verificación exitosa — " + simbolos.size() + " símbolo(s)");
        } else {
            consola.append("[ERROR] Se detectaron ").append(errores.size()).append(" error(es):\n");
            for (String err : errores) {
                consola.append("  ").append(err).append("\n");
            }
            return new ResultadoVerificacion(false, consola.toString(), errores, Collections.emptyList(),
                    "Errores detectados (" + errores.size() + ")");
        }
    }
}
