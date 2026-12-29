package com.compiladores.c3d.base;

import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public class ContextoC3D {

    private final TablaSimbolos tabla;
    private final Map<String, PilaFuncion> pilas;
    private final List<String> clasesConHerencia;
    private final Map<String, Map<Integer, String>> overridesPorMetodo;

    private final StringBuilder codigoC3D = new StringBuilder();
    private final Map<Integer, String> mapaTemporalesSimbolicos = new HashMap<>();
    private final Map<String, List<Integer>> retornosEtiquetasInternas = new LinkedHashMap<>();

    private int siguienteTemporal = 1;
    private int siguienteEtiqueta;
    private int siguienteIdRetorno = 1;

    public ContextoC3D(TablaSimbolos tabla, AnalizadorPilaC3D.AnalisisPrograma analisis) {
        this.tabla = tabla;
        this.pilas = analisis.pilas();
        this.clasesConHerencia = analisis.clasesConHerencia();
        this.overridesPorMetodo = analisis.overridesPorMetodo();
        this.siguienteEtiqueta = analisis.maxEtiquetaExistente() + 1;
    }

    public boolean esClaseConHerencia(String nombreClase) {
        return nombreClase != null && clasesConHerencia.contains(nombreClase);
    }

    public String nuevoTemp() {
        return "t" + (siguienteTemporal++);
    }

    public String nuevaEtiqueta() {
        return "L" + (siguienteEtiqueta++);
    }

    public int nuevoIdRetorno() {
        return siguienteIdRetorno++;
    }

    public int getTotalTemporales() {
        return siguienteTemporal - 1;
    }

    public void reiniciarTemporalesFuncion() {
        mapaTemporalesSimbolicos.clear();
    }

    public String obtenerTempC3DDeSimbolico(int numSimbolico) {
        return mapaTemporalesSimbolicos.computeIfAbsent(numSimbolico, k -> nuevoTemp());
    }

    public void registrarRetornoEtiquetaInterna(String nombreEtiqueta, int idRet) {
        retornosEtiquetasInternas.computeIfAbsent(nombreEtiqueta, k -> new ArrayList<>()).add(idRet);
    }

    public void emitir(String instruccion) {
        codigoC3D.append("    ").append(instruccion).append("\n");
    }

    public void emitirEtiqueta(String etiqueta) {
        codigoC3D.append(etiqueta).append(":\n");
    }

    public void emitirComentario(String comentario) {
        codigoC3D.append("    // ").append(comentario).append("\n");
    }

    public void emitirLineaVacia() {
        codigoC3D.append("\n");
    }

    public String leerStack(int offset) {
        String tDir = nuevoTemp();
        String tVal = nuevoTemp();
        emitir(tDir + " = P + " + offset + ";");
        emitir(tVal + " = stack[(int)" + tDir + "];");
        return tVal;
    }

    public void escribirStack(int offset, String valor) {
        String tDir = nuevoTemp();
        emitir(tDir + " = P + " + offset + ";");
        emitir("stack[(int)" + tDir + "] = " + valor + ";");
    }

    public void agregarAlHeap(String valor) {
        emitir("heap[(int)H] = " + valor + ";");
        emitir("H = H + 1;");
    }

    public void agregarAlHeap(int valor) {
        agregarAlHeap(String.valueOf(valor));
    }

    public String cargarOperando(Operando op, PilaFuncion pila) {
        if (op == null) return "0";
        return switch (op.getCategoria()) {
            case LITERAL -> cargarLiteral(op);
            case VARIABLE -> leerStack(pila.obtenerPosicionVariable(op.getSimbolo()));
            case TEMPORAL -> {
                Integer posVivo = pila.obtenerPosicionTemporalVivo(op.getNumeroTemporal());
                yield (posVivo != null) ? leerStack(posVivo) : obtenerTempC3DDeSimbolico(op.getNumeroTemporal());
            }
            case REFERENCIA -> "this".equals(op.getTexto()) ? leerStack(2) : "0";
            default -> "0";
        };
    }

    public String obtenerTempDestinoDirecto(Operando dest, PilaFuncion pila) {
        if (dest != null && dest.getCategoria() == Operando.Categoria.TEMPORAL
                && pila.obtenerPosicionTemporalVivo(dest.getNumeroTemporal()) == null) {
            return obtenerTempC3DDeSimbolico(dest.getNumeroTemporal());
        }
        return nuevoTemp();
    }

    public void guardarSiNoFueDirecto(Operando dest, String tempUsado, PilaFuncion pila) {
        if (dest == null) return;
        if (dest.getCategoria() == Operando.Categoria.TEMPORAL
                && pila.obtenerPosicionTemporalVivo(dest.getNumeroTemporal()) == null) {
            return;
        }
        guardarEnDestino(dest, tempUsado, pila);
    }

    public void guardarEnDestino(Operando dest, String valorExpr, PilaFuncion pila) {
        if (dest == null) return;
        switch (dest.getCategoria()) {
            case VARIABLE -> escribirStack(pila.obtenerPosicionVariable(dest.getSimbolo()), valorExpr);
            case TEMPORAL -> {
                Integer posVivo = pila.obtenerPosicionTemporalVivo(dest.getNumeroTemporal());
                if (posVivo != null) {
                    escribirStack(posVivo, valorExpr);
                } else {
                    String tDest = obtenerTempC3DDeSimbolico(dest.getNumeroTemporal());
                    if (!tDest.equals(valorExpr)) {
                        emitir(tDest + " = " + valorExpr + ";");
                    }
                }
            }
            default -> {
            }
        }
    }

    public String emitirProtocoloLlamada(int tamPila, int idRet, List<String> args, Runnable alSaltar, boolean tieneRetorno) {
        String tBase = nuevoTemp();
        emitir(tBase + " = P + " + tamPila + ";");
        String tId = nuevoTemp();
        emitir(tId + " = " + tBase + " + 1;");
        emitir("stack[(int)" + tId + "] = " + idRet + ";");
        for (int i = 0; i < args.size(); i++) {
            String tArg = nuevoTemp();
            emitir(tArg + " = " + tBase + " + " + (2 + i) + ";");
            emitir("stack[(int)" + tArg + "] = " + args.get(i) + ";");
        }
        emitir("P = P + " + tamPila + ";");
        alSaltar.run();
        emitirEtiqueta("R" + idRet);

        String tRet = null;
        if (tieneRetorno) {
            tRet = nuevoTemp();
            emitir(tRet + " = stack[(int)P];");
        }
        emitir("P = P - " + tamPila + ";");
        return tRet;
    }

    public String llamarEtiquetaInterna(String nombreEtiqueta, List<String> args, boolean tieneRetorno, PilaFuncion pilaActual) {
        int idRet = nuevoIdRetorno();
        registrarRetornoEtiquetaInterna(nombreEtiqueta, idRet);
        return emitirProtocoloLlamada(
                pilaActual.getTamanioSeguro(), idRet, args,
                () -> emitir("goto " + nombreEtiqueta + ";"),
                tieneRetorno
        );
    }

    public void emitirTablaRetorno(List<Integer> idsRetorno) {
        emitirTablaRetornoEn(codigoC3D, idsRetorno);
    }

    public void emitirTablaRetornoEn(StringBuilder destino, List<Integer> idsRetorno) {
        String tDir = nuevoTemp();
        String tId = nuevoTemp();
        destino.append("    ").append(tDir).append(" = P + 1;\n");
        destino.append("    ").append(tId).append(" = stack[(int)").append(tDir).append("];\n");
        for (int id : idsRetorno) {
            destino.append("    if (").append(tId).append(" == ").append(id).append(") goto R").append(id).append(";\n");
        }
        destino.append("    goto FIN;\n");
    }

    public static boolean esTipoCadena(Operando op) {
        return op != null && op.getTipo() != null
                && op.getTipo().getDimensiones() == 0
                && op.getTipo().getBase() == TipoBase.CADENA;
    }

    public boolean esTipoEntero(Operando op) {
        return op != null && op.getTipo() != null
                && op.getTipo().getDimensiones() == 0
                && op.getTipo().getBase() == TipoBase.ENTERO;
    }

    public boolean esTipoReferencia(Tipo tipo) {
        if (tipo == null) return false;
        if (tipo.getDimensiones() > 0) return true;
        return tipo.getBase() == TipoBase.CLASE
                || tipo.getBase() == TipoBase.ESTRUCTURA
                || tipo.getBase() == TipoBase.CADENA;
    }

    private String cargarLiteral(Operando op) {
        Tipo t = op.getTipo();
        Object val = op.getValor();
        if (val == null || (t != null && t.getBase() == TipoBase.NULO)) {
            return "-1";
        }
        if (t != null && t.getBase() == TipoBase.BOOLEANO) {
            return Boolean.TRUE.equals(val) ? "1" : "0";
        }
        if (t != null && t.getBase() == TipoBase.CARACTER) {
            char ch = (val instanceof Character c) ? c : String.valueOf(val).charAt(0);
            return String.valueOf((int) ch);
        }
        if (t != null && t.getBase() == TipoBase.CADENA) {
            return emitirCadenaEnHeap(String.valueOf(val));
        }
        if (val instanceof Number n) {
            if (val instanceof Integer || val instanceof Long) {
                return String.valueOf(n.intValue());
            }
            return String.valueOf(n.doubleValue());
        }
        return String.valueOf(val);
    }

    private String emitirCadenaEnHeap(String texto) {
        String procesado = decodificarEscapes(texto);
        String tBase = nuevoTemp();
        emitir(tBase + " = H;");
        for (int i = 0; i < procesado.length(); i++) {
            agregarAlHeap(procesado.charAt(i));
        }
        agregarAlHeap(-1);
        return tBase;
    }

    private static String decodificarEscapes(String texto) {
        if (texto == null || texto.indexOf('\\') < 0) return texto != null ? texto : "";
        StringBuilder sb = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '\\' && i + 1 < texto.length()) {
                char sig = texto.charAt(++i);
                switch (sig) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case 'r' -> sb.append('\r');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default -> {
                        sb.append('\\');
                        sb.append(sig);
                    }
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
