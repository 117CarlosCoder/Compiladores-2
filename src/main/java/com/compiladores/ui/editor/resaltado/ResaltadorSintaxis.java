package com.compiladores.ui.editor.resaltado;

import com.compiladores.piglatinLexer;
import com.compiladores.servicio.Lenguaje;
import com.compiladores.ui.editor.resaltado.PaletaCodigo.CategoriaEstilo;
import com.compiladores.yLexer;
import com.compiladores.zetarianoLexer;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.Vocabulary;

import javax.swing.text.BadLocationException;
import javax.swing.text.StyledDocument;
import java.util.List;

public class ResaltadorSintaxis {

    public void resaltar(StyledDocument doc, Lenguaje lenguaje) {
        if (doc == null || doc.getLength() == 0) return;

        String texto;
        try {
            texto = doc.getText(0, doc.getLength());
        } catch (BadLocationException e) {
            return;
        }

        doc.setCharacterAttributes(0, texto.length(), PaletaCodigo.estilo(CategoriaEstilo.NORMAL), true);
        if (lenguaje == null) return;

        Lexer lexer = crearLexer(lenguaje, texto);
        lexer.removeErrorListeners();
        Vocabulary vocabulario = lexer.getVocabulary();
        List<? extends Token> tokens = lexer.getAllTokens();

        String nombreAnterior = null;
        int ultimoFin = -1;

        for (int i = 0; i < tokens.size(); i++) {
            Token tok = tokens.get(i);
            int inicio = tok.getStartIndex();
            int fin = tok.getStopIndex();
            if (inicio < 0 || fin < inicio || inicio >= texto.length()) continue;

            if (esComentarioBloqueSinCerrar(tok, tokens, i)) {
                doc.setCharacterAttributes(inicio, texto.length() - inicio, PaletaCodigo.estilo(CategoriaEstilo.COMENTARIO), true);
                return;
            }

            int largo = Math.min(fin - inicio + 1, texto.length() - inicio);
            ultimoFin = Math.max(ultimoFin, fin);

            String nombreActual = vocabulario.getSymbolicName(tok.getType());
            String nombreSiguiente = buscarNombreSiguienteVisible(tokens, i, vocabulario);
            CategoriaEstilo categoria = clasificarToken(nombreActual, tok.getText(), nombreAnterior, nombreSiguiente, lenguaje);

            if (categoria != CategoriaEstilo.NORMAL) {
                doc.setCharacterAttributes(inicio, largo, PaletaCodigo.estilo(categoria), true);
            }
            if (esVisible(tok, nombreActual)) {
                nombreAnterior = nombreActual;
            }
        }

        resaltarColaSinCerrar(doc, texto, lenguaje, ultimoFin + 1);
    }

    private Lexer crearLexer(Lenguaje lenguaje, String texto) {
        var entrada = CharStreams.fromString(texto);
        return switch (lenguaje) {
            case PIG_LATIN -> new piglatinLexer(entrada);
            case ZETARIANO -> new zetarianoLexer(entrada);
            case Y -> new yLexer(entrada);
        };
    }

    private CategoriaEstilo clasificarToken(String nombre, String texto, String anterior, String siguiente, Lenguaje lenguaje) {
        if (nombre == null || texto == null || texto.isEmpty()) return CategoriaEstilo.NORMAL;

        String clave = "FIN_PROGRAMA".equals(nombre) ? nombre : extraerPrefijo(nombre);
        return switch (clave) {
            case "COMENTARIO" -> CategoriaEstilo.COMENTARIO;
            case "LIT", "NULO" -> CategoriaEstilo.LITERAL;
            case "TIPO", "VACIO" -> CategoriaEstilo.TIPO;
            case "SUPER" -> CategoriaEstilo.REFERENCIA;
            case "ARROBA" -> CategoriaEstilo.FUNCION;
            case "IMPRIMIR", "LEER" -> esPalabra(texto) ? CategoriaEstilo.FUNCION : CategoriaEstilo.SECCION;
            case "SEC", "FIN_PROGRAMA", "FLECHA", "LLAVE", "CORCHETE" -> CategoriaEstilo.SECCION;
            case "ID" -> clasificarIdentificador(texto, anterior, siguiente, lenguaje);
            default -> esPalabra(texto) ? CategoriaEstilo.PALABRA_CLAVE : CategoriaEstilo.NORMAL;
        };
    }

    private CategoriaEstilo clasificarIdentificador(String texto, String anterior, String siguiente, Lenguaje lenguaje) {
        if ("this".equals(texto)) return CategoriaEstilo.REFERENCIA;
        if (esAntecesorDeTipo(anterior, lenguaje)) return CategoriaEstilo.TIPO;
        if ("PAR_IZQ".equals(siguiente)) return CategoriaEstilo.FUNCION;
        if ("ID".equals(siguiente) || pareceNombreDeTipo(texto)) return CategoriaEstilo.TIPO;
        return CategoriaEstilo.NORMAL;
    }

    private boolean esAntecesorDeTipo(String anterior, Lenguaje lenguaje) {
        if (anterior == null) return false;
        return switch (anterior) {
            case "NUEVO", "CLASE", "EXTIENDE", "ESTRUCTURA", "FLECHA" -> true;
            case "DOS_PUNTOS" -> lenguaje == Lenguaje.PIG_LATIN;
            default -> false;
        };
    }

    private String extraerPrefijo(String nombre) {
        int guion = nombre.indexOf('_');
        return (guion >= 0) ? nombre.substring(0, guion) : nombre;
    }

    private boolean esVisible(Token tok, String nombre) {
        return tok.getChannel() == Token.DEFAULT_CHANNEL && !"NUEVA_LINEA".equals(nombre);
    }

    private String buscarNombreSiguienteVisible(List<? extends Token> tokens, int indice, Vocabulary vocabulario) {
        for (int j = indice + 1; j < tokens.size(); j++) {
            Token candidato = tokens.get(j);
            String nombre = vocabulario.getSymbolicName(candidato.getType());
            if (esVisible(candidato, nombre)) return nombre;
        }
        return null;
    }

    private boolean esComentarioBloqueSinCerrar(Token tok, List<? extends Token> tokens, int indice) {
        if (!"/".equals(tok.getText()) || indice + 1 >= tokens.size()) return false;
        Token sig = tokens.get(indice + 1);
        return "*".equals(sig.getText()) && sig.getStartIndex() == tok.getStopIndex() + 1;
    }

    private boolean esPalabra(String texto) {
        return Character.isLetter(texto.charAt(0));
    }

    private boolean pareceNombreDeTipo(String texto) {
        if (texto.length() < 2 || !Character.isUpperCase(texto.charAt(0))) return false;
        for (int i = 1; i < texto.length(); i++) {
            if (Character.isLowerCase(texto.charAt(i))) return true;
        }
        return false;
    }

    private void resaltarColaSinCerrar(StyledDocument doc, String texto, Lenguaje lenguaje, int desde) {
        for (int pos = Math.max(0, desde); pos < texto.length(); pos++) {
            char c = texto.charAt(pos);
            boolean esBloque = c == '/' && pos + 1 < texto.length() && texto.charAt(pos + 1) == '*';
            boolean esNumeral = lenguaje == Lenguaje.PIG_LATIN && c == '#' && pos + 1 < texto.length() && texto.charAt(pos + 1) == '#';
            if (esBloque || esNumeral) {
                doc.setCharacterAttributes(pos, texto.length() - pos, PaletaCodigo.estilo(CategoriaEstilo.COMENTARIO), true);
                return;
            }
            if (c == '"' || c == '\'') {
                int finLinea = texto.indexOf('\n', pos);
                int limite = (finLinea >= 0) ? finLinea : texto.length();
                doc.setCharacterAttributes(pos, limite - pos, PaletaCodigo.estilo(CategoriaEstilo.LITERAL), true);
                pos = limite;
            }
        }
    }
}
