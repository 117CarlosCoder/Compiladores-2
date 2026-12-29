package com.compiladores;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CommonToken;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.TokenFactory;
import org.antlr.v4.runtime.TokenSource;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Queue;

public class YIndentTokenSource implements TokenSource {

    private static final int ESPACIOS_POR_TAB = 4;

    private final yLexer lexer;
    private final Deque<Integer> pilaSangria = new ArrayDeque<>();
    private final Queue<Token> colaTokens = new ArrayDeque<>();

    private int nivelParentesis = 0;
    private boolean alInicio = true;
    private boolean lineaTieneTokens = false;
    private boolean eofProcesado = false;

    public YIndentTokenSource(yLexer lexer) {
        this.lexer = lexer;
        this.pilaSangria.push(0);
    }

    @Override
    public Token nextToken() {
        if (!colaTokens.isEmpty()) {
            return colaTokens.poll();
        }

        while (true) {
            Token t = siguienteTokenVisible();

            // 1. Fin de archivo: cerrar línea actual y vaciar todos los bloques abiertos
            if (t.getType() == Token.EOF) {
                if (!eofProcesado) {
                    eofProcesado = true;
                    cerrarAlFinal(t);
                    return colaTokens.poll();
                }
                return t;
            }

            // 2. Salto de línea: calcular nueva sangría y emitir NUEVA_LINEA / INDENT / DEDENT
            if (t.getType() == yLexer.NUEVA_LINEA) {
                if (nivelParentesis > 0 || alInicio) {
                    continue;
                }

                // Saltar saltos de línea consecutivos (ej. líneas con solo comentarios)
                Token ultimoSalto = t;
                Token siguiente = siguienteTokenVisible();
                while (siguiente.getType() == yLexer.NUEVA_LINEA) {
                    ultimoSalto = siguiente;
                    siguiente = siguienteTokenVisible();
                }

                if (siguiente.getType() == Token.EOF) {
                    eofProcesado = true;
                    cerrarAlFinal(siguiente);
                    return colaTokens.poll();
                }

                // Emitir fin de la línea anterior
                if (lineaTieneTokens) {
                    colaTokens.add(crearToken(yLexer.NUEVA_LINEA, "\\n", ultimoSalto));
                }

                // Comparar nueva sangría con el tope de la pila
                int nuevaSangria = calcularSangria(ultimoSalto.getText());
                int sangriaActual = pilaSangria.peek();

                if (nuevaSangria > sangriaActual) {
                    pilaSangria.push(nuevaSangria);
                    colaTokens.add(crearToken(yParser.INDENT, "<INDENT>", siguiente));
                } else {
                    while (nuevaSangria < pilaSangria.peek()) {
                        pilaSangria.pop();
                        colaTokens.add(crearToken(yParser.DEDENT, "<DEDENT>", siguiente));
                    }
                }

                actualizarParentesis(siguiente);
                lineaTieneTokens = true;
                alInicio = false;
                colaTokens.add(siguiente);
                return colaTokens.poll();
            }

            // 3. Token normal
            actualizarParentesis(t);
            alInicio = false;
            lineaTieneTokens = true;
            return t;
        }
    }

    private Token siguienteTokenVisible() {
        Token t = lexer.nextToken();
        while (t.getChannel() != Token.DEFAULT_CHANNEL) {
            t = lexer.nextToken();
        }
        return t;
    }

    private void cerrarAlFinal(Token eof) {
        if (lineaTieneTokens) {
            colaTokens.add(crearToken(yLexer.NUEVA_LINEA, "\\n", eof));
            lineaTieneTokens = false;
        }
        while (pilaSangria.peek() > 0) {
            pilaSangria.pop();
            colaTokens.add(crearToken(yParser.DEDENT, "<DEDENT>", eof));
        }
        colaTokens.add(eof);
    }

    private int calcularSangria(String textoSalto) {
        int ultimoNl = textoSalto.lastIndexOf('\n');
        String espacios = (ultimoNl >= 0) ? textoSalto.substring(ultimoNl + 1) : textoSalto;
        int nivel = 0;
        for (int i = 0; i < espacios.length(); i++) {
            char c = espacios.charAt(i);
            if (c == '\t') {
                nivel += ESPACIOS_POR_TAB;
            } else if (c == ' ') {
                nivel += 1;
            }
        }
        return nivel;
    }

    private void actualizarParentesis(Token t) {
        int tipo = t.getType();
        if (tipo == yLexer.PAR_IZQ || tipo == yLexer.CORCHETE_IZQ) {
            nivelParentesis++;
        } else if (tipo == yLexer.PAR_DER || tipo == yLexer.CORCHETE_DER) {
            if (nivelParentesis > 0) {
                nivelParentesis--;
            }
        }
    }

    private Token crearToken(int tipo, String texto, Token referencia) {
        CommonToken tok = new CommonToken(tipo, texto);
        tok.setLine(referencia.getLine());
        tok.setCharPositionInLine(referencia.getCharPositionInLine());
        return tok;
    }

    @Override
    public int getLine() {
        return lexer.getLine();
    }

    @Override
    public int getCharPositionInLine() {
        return lexer.getCharPositionInLine();
    }

    @Override
    public CharStream getInputStream() {
        return lexer.getInputStream();
    }

    @Override
    public String getSourceName() {
        return lexer.getSourceName();
    }

    @Override
    public void setTokenFactory(TokenFactory<?> factory) {
        lexer.setTokenFactory(factory);
    }

    @Override
    public TokenFactory<?> getTokenFactory() {
        return lexer.getTokenFactory();
    }
}
