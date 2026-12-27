package com.compiladores.graphviz;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.ProyectoAST;
import com.compiladores.ast.expresiones.*;
import com.compiladores.ast.instrucciones.*;

import java.util.List;
import java.util.Map;

public final class GeneradorDotAst {

    private static final String COLOR_PROYECTO = "#DBEAFE";
    private static final String COLOR_PROGRAMA = "#DCFCE7";
    private static final String COLOR_TIPO = "#FEF3C7";
    private static final String COLOR_SUBRUTINA = "#F3E8FF";
    private static final String COLOR_INSTRUCCION = "#F1F5F9";
    private static final String COLOR_OPERADOR = "#FFEDD5";
    private static final String COLOR_EXPRESION = "#E0F2FE";
    private static final String COLOR_HOJA = "#ECFDF5";

    private GeneradorDotAst() {
    }

    public static String generarProyecto(ProyectoAST proyecto) {
        if (proyecto == null) return "";
        EscritorDot dot = new EscritorDot("ProyectoAST");
        int raiz = dot.nodo("ProyectoAST\n" + proyecto.getArchivoPrincipal(), "folder", COLOR_PROYECTO);

        if (proyecto.getPrincipal() != null) {
            dot.arista(raiz, agregarPrograma(dot, proyecto.getPrincipal(), proyecto.getArchivoPrincipal()), "principal");
        }
        for (Map.Entry<String, Programa> imp : proyecto.getProgramasImportados().entrySet()) {
            dot.arista(raiz, agregarPrograma(dot, imp.getValue(), imp.getKey()), "import");
        }
        return dot.cerrar();
    }

    public static String generarPrograma(Programa programa, String nombreArchivo) {
        if (programa == null) return "";
        EscritorDot dot = new EscritorDot(nombreArchivo != null ? nombreArchivo : "Programa");
        agregarPrograma(dot, programa, nombreArchivo);
        return dot.cerrar();
    }

    private static int agregarPrograma(EscritorDot dot, Programa prog, String nombreArchivo) {
        String titulo = (nombreArchivo != null ? nombreArchivo : "Programa") + "\n[" + prog.getLenguaje() + "]";
        if (prog.getPaquete() != null && !prog.getPaquete().isBlank()) {
            titulo += "\npackage " + prog.getPaquete();
        }
        int idProg = dot.nodo(titulo, "component", COLOR_PROGRAMA);

        if (!prog.getGlobales().isEmpty()) {
            int idGlob = dot.nodoCaja("Globales (" + prog.getGlobales().size() + ")", COLOR_INSTRUCCION);
            dot.arista(idProg, idGlob);
            for (Instruccion inst : prog.getGlobales()) dot.arista(idGlob, agregarInstruccion(dot, inst));
        }
        if (!prog.getAmbito().isEmpty()) {
            int idMain = dot.nodoCaja("MAIOR (" + prog.getAmbito().size() + ")", COLOR_SUBRUTINA);
            dot.arista(idProg, idMain);
            for (Instruccion inst : prog.getAmbito()) dot.arista(idMain, agregarInstruccion(dot, inst));
        }
        return idProg;
    }

    private static int agregarInstruccion(EscritorDot dot, Instruccion inst) {
        if (inst == null) return -1;
        String loc = inst.getLinea() > 0 ? " (L" + inst.getLinea() + ")" : "";

        return switch (inst) {
            case DeclaracionClase dc -> {
                String lbl = "Clase " + dc.getNombre() + (dc.getNombrePadre() != null ? " extends " + dc.getNombrePadre() : "") + loc;
                int id = dot.nodoCaja(lbl, COLOR_TIPO);
                for (Instruccion attr : dc.getAtributos()) dot.arista(id, agregarInstruccion(dot, attr), "attr");
                for (Constructor c : dc.getConstructores()) dot.arista(id, agregarConstructor(dot, c));
                for (Funcion m : dc.getMetodos()) dot.arista(id, agregarInstruccion(dot, m));
                yield id;
            }
            case DeclaracionEstructura de -> {
                int id = dot.nodoCaja("Estructura " + de.getNombre() + loc, COLOR_TIPO);
                for (Instruccion campo : de.getCampos()) dot.arista(id, agregarInstruccion(dot, campo), "campo");
                yield id;
            }
            case Funcion fn -> {
                String lbl = (fn.isOverride() ? "@Override\n" : "") + fn.getNombre() + "(" + formatearParams(fn.getParametros()) + ") -> " + fn.getTipoRetorno() + loc;
                int id = dot.nodoCaja(lbl, COLOR_SUBRUTINA);
                dot.arista(id, agregarBloque(dot, fn.getAmbito(), "cuerpo"));
                yield id;
            }
            case DeclaracionVariable dv -> {
                int id = dot.nodoCaja("Var " + dv.getNombre() + " : " + dv.getTipo() + loc, COLOR_INSTRUCCION);
                if (dv.getValorInicial() != null) dot.arista(id, agregarExpresion(dot, dv.getValorInicial()), "=");
                yield id;
            }
            case DeclaracionArreglo da -> {
                int id = dot.nodoCaja("Arreglo " + da.getNombre() + " : " + da.getTipo() + loc, COLOR_INSTRUCCION);
                for (Expresion d : da.getDimensiones()) dot.arista(id, agregarExpresion(dot, d), "dim");
                if (da.getValorInicial() != null) dot.arista(id, agregarExpresion(dot, da.getValorInicial()), "=");
                yield id;
            }
            case Asignacion a -> {
                int id = dot.nodoOvalo("Asig " + a.getOperador() + loc, COLOR_OPERADOR);
                dot.arista(id, agregarExpresion(dot, a.getDestino()), "dest");
                dot.arista(id, agregarExpresion(dot, a.getValor()), "val");
                yield id;
            }
            case IncrementoDecremento inc -> {
                int id = dot.nodoOvalo(inc.getOperador() + loc, COLOR_OPERADOR);
                dot.arista(id, agregarExpresion(dot, inc.getDestino()));
                yield id;
            }
            case CondicionalSi si -> {
                int id = dot.nodoCaja("Si" + loc, COLOR_INSTRUCCION);
                dot.arista(id, agregarExpresion(dot, si.getCondicion()), "cond");
                dot.arista(id, agregarBloque(dot, si.getEntonces(), "entonces"));
                for (CondicionalSi rama : si.getSinoSi()) dot.arista(id, agregarInstruccion(dot, rama), "sino si");
                if (si.getSino() != null) dot.arista(id, agregarBloque(dot, si.getSino(), "sino"));
                yield id;
            }
            case CondicionalSwitch sw -> {
                int id = dot.nodoCaja("Switch" + loc, COLOR_INSTRUCCION);
                dot.arista(id, agregarExpresion(dot, sw.getExpresion()), "expr");
                for (CasoSwitch c : sw.getCasos()) {
                    int idCaso = dot.nodoCaja("Caso", COLOR_INSTRUCCION);
                    dot.arista(id, idCaso);
                    dot.arista(idCaso, agregarExpresion(dot, c.getValor()), "val");
                    for (Instruccion sub : c.getInstrucciones()) dot.arista(idCaso, agregarInstruccion(dot, sub));
                }
                if (sw.getDefecto() != null) dot.arista(id, agregarBloque(dot, sw.getDefecto(), "default"));
                yield id;
            }
            case CicloMientras cm -> {
                int id = dot.nodoCaja("Mientras" + loc, COLOR_INSTRUCCION);
                dot.arista(id, agregarExpresion(dot, cm.getCondicion()), "cond");
                dot.arista(id, agregarBloque(dot, cm.getAmbito(), "cuerpo"));
                yield id;
            }
            case CicloHacer ch -> {
                int id = dot.nodoCaja("Hacer-Mientras" + loc, COLOR_INSTRUCCION);
                dot.arista(id, agregarBloque(dot, ch.getAmbito(), "cuerpo"));
                dot.arista(id, agregarExpresion(dot, ch.getCondicion()), "cond");
                yield id;
            }
            case CicloPara cp -> {
                int id = dot.nodoCaja("Para" + loc, COLOR_INSTRUCCION);
                if (cp.getInicio() != null) dot.arista(id, agregarInstruccion(dot, cp.getInicio()), "inicio");
                if (cp.getCondicion() != null) dot.arista(id, agregarExpresion(dot, cp.getCondicion()), "cond");
                if (cp.getPaso() != null) dot.arista(id, agregarInstruccion(dot, cp.getPaso()), "paso");
                dot.arista(id, agregarBloque(dot, cp.getAmbito(), "cuerpo"));
                yield id;
            }
            case ControlCiclo cc -> dot.nodoCaja(cc.getTipo() + loc, COLOR_INSTRUCCION);
            case Retorno ret -> {
                int id = dot.nodoCaja("Retorno" + loc, COLOR_INSTRUCCION);
                if (ret.getValor() != null) dot.arista(id, agregarExpresion(dot, ret.getValor()));
                yield id;
            }
            case LlamadaSuper sup -> {
                int id = dot.nodoCaja("super(...)" + loc, COLOR_EXPRESION);
                for (Expresion arg : sup.getArgumentos()) dot.arista(id, agregarExpresion(dot, arg), "arg");
                yield id;
            }
            case Impresion imp -> {
                int id = dot.nodoCaja((imp.isSaltoLinea() ? "ImprimirLn" : "Imprimir") + loc, COLOR_INSTRUCCION);
                for (Expresion e : imp.getExpresiones()) dot.arista(id, agregarExpresion(dot, e));
                yield id;
            }
            case Lectura lec -> {
                int id = dot.nodoCaja("Leer" + loc, COLOR_INSTRUCCION);
                if (lec.getDestino() != null) dot.arista(id, agregarExpresion(dot, lec.getDestino()));
                yield id;
            }
            case InstruccionExpresion ie -> agregarExpresion(dot, ie.getExpresion());
            case Bloque b -> agregarBloque(dot, b, "Bloque");
            default -> dot.nodoCaja(inst.getClass().getSimpleName() + loc, COLOR_INSTRUCCION);
        };
    }

    private static int agregarConstructor(EscritorDot dot, Constructor c) {
        int id = dot.nodoCaja("Constructor " + c.getNombre() + "(" + formatearParams(c.getParametros()) + ")", COLOR_SUBRUTINA);
        dot.arista(id, agregarBloque(dot, c.getAmbito(), "cuerpo"));
        return id;
    }

    private static int agregarBloque(EscritorDot dot, Bloque bloque, String etiqueta) {
        if (bloque == null) return -1;
        int id = dot.nodoCaja(etiqueta + " (" + bloque.getInstrucciones().size() + ")", COLOR_INSTRUCCION);
        for (Instruccion inst : bloque.getInstrucciones()) dot.arista(id, agregarInstruccion(dot, inst));
        return id;
    }

    private static int agregarExpresion(EscritorDot dot, Expresion expr) {
        if (expr == null) return -1;
        return switch (expr) {
            case Literal lit -> dot.nodoCaja(lit.getTipoLiteral() + ": " + lit.getValor(), COLOR_HOJA);
            case Identificador id -> dot.nodoCaja("Id: " + id.getNombre(), COLOR_HOJA);
            case OperacionBinaria bin -> {
                int id = dot.nodoOvalo(bin.getOperador(), COLOR_OPERADOR);
                dot.arista(id, agregarExpresion(dot, bin.getIzquierda()));
                dot.arista(id, agregarExpresion(dot, bin.getDerecha()));
                yield id;
            }
            case OperacionUnaria un -> {
                int id = dot.nodoOvalo("Unario " + un.getOperador(), COLOR_OPERADOR);
                dot.arista(id, agregarExpresion(dot, un.getOperando()));
                yield id;
            }
            case ExpresionTernaria ter -> {
                int id = dot.nodoOvalo("? :", COLOR_OPERADOR);
                dot.arista(id, agregarExpresion(dot, ter.getCondicion()), "cond");
                dot.arista(id, agregarExpresion(dot, ter.getSiVerdadero()), "true");
                dot.arista(id, agregarExpresion(dot, ter.getSiFalso()), "false");
                yield id;
            }
            case Llamada ll -> {
                int id = dot.nodoCaja("Llamada", COLOR_EXPRESION);
                dot.arista(id, agregarExpresion(dot, ll.getFuncion()), "fn");
                for (Expresion arg : ll.getArgumentos()) dot.arista(id, agregarExpresion(dot, arg), "arg");
                yield id;
            }
            case NuevoObjeto n -> {
                int id = dot.nodoCaja("new " + n.getNombreClase(), COLOR_EXPRESION);
                for (Expresion arg : n.getArgumentos()) dot.arista(id, agregarExpresion(dot, arg), "arg");
                yield id;
            }
            case NuevoArreglo n -> {
                int id = dot.nodoCaja("new " + n.getTipoBase() + "[]", COLOR_EXPRESION);
                for (Expresion dim : n.getDimensiones()) dot.arista(id, agregarExpresion(dot, dim), "dim");
                yield id;
            }
            case AccesoAtributo acc -> {
                int id = dot.nodoCaja("." + acc.getAtributo(), COLOR_EXPRESION);
                dot.arista(id, agregarExpresion(dot, acc.getObjeto()), "obj");
                yield id;
            }
            case AccesoIndice acc -> {
                int id = dot.nodoCaja("[]", COLOR_EXPRESION);
                dot.arista(id, agregarExpresion(dot, acc.getArreglo()), "arr");
                dot.arista(id, agregarExpresion(dot, acc.getIndice()), "idx");
                yield id;
            }
            case ListaValores lista -> {
                int id = dot.nodoCaja("{...} (" + lista.getElementos().size() + ")", COLOR_EXPRESION);
                for (Expresion el : lista.getElementos()) dot.arista(id, agregarExpresion(dot, el));
                yield id;
            }
            case ExpresionLectura ignored -> dot.nodoCaja("leer()", COLOR_EXPRESION);
            default -> dot.nodoCaja(expr.getClass().getSimpleName(), COLOR_EXPRESION);
        };
    }

    private static String formatearParams(List<Parametro> params) {
        if (params == null || params.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < params.size(); i++) {
            if (i > 0) sb.append(", ");
            Parametro p = params.get(i);
            sb.append(p.getTipo()).append(" ").append(p.getNombre());
        }
        return sb.toString();
    }
}
