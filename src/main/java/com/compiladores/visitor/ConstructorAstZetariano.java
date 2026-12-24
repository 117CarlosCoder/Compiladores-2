package com.compiladores.visitor;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.NodoAST;
import com.compiladores.ast.expresiones.*;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.zetarianoBaseVisitor;
import com.compiladores.zetarianoParser;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class ConstructorAstZetariano extends zetarianoBaseVisitor<NodoAST> {

    @Override
    protected NodoAST aggregateResult(NodoAST aggregate, NodoAST nextResult) {
        return nextResult != null ? nextResult : aggregate;
    }

    @Override
    public NodoAST visitPrograma(zetarianoParser.ProgramaContext ctx) {
        String paquete = null;
        if (ctx.declaracionPaquete() != null) {
            paquete = ctx.declaracionPaquete().ID().stream()
                    .map(TerminalNode::getText)
                    .collect(Collectors.joining("."));
        }
        List<String> imports = new ArrayList<>();
        for (zetarianoParser.DeclaracionImportContext impCtx : ctx.declaracionImport()) {
            String texto = impCtx.getText();
            // Quita prefijo "import" y ";" final
            if (texto.startsWith("import")) texto = texto.substring("import".length());
            if (texto.endsWith(";")) texto = texto.substring(0, texto.length() - 1);
            imports.add(texto);
        }
        List<Instruccion> clases = new ArrayList<>();
        for (zetarianoParser.DeclaracionClaseContext claseCtx : ctx.declaracionClase()) {
            clases.add((Instruccion) visit(claseCtx));
        }
        Token start = ctx.getStart();
        return new Programa("Zetariano", paquete, imports, clases, Collections.emptyList(), start.getLine(), start.getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclaracionClase(zetarianoParser.DeclaracionClaseContext ctx) {
        String visibilidad = ctx.modificador() != null ? ctx.modificador().getText() : "public";
        String nombre = ctx.ID(0).getText();
        String nombrePadre = ctx.ID().size() > 1 ? ctx.ID(1).getText() : null;

        List<Instruccion> atributos = new ArrayList<>();
        List<Constructor> constructores = new ArrayList<>();
        List<Funcion> metodos = new ArrayList<>();

        for (zetarianoParser.ElementoClaseContext elem : ctx.elementoClase()) {
            NodoAST nodo = visit(elem);
            if (nodo instanceof DeclaracionVariable || nodo instanceof DeclaracionArreglo) {
                atributos.add((Instruccion) nodo);
            } else if (nodo instanceof Constructor cons) {
                constructores.add(cons);
            } else if (nodo instanceof Funcion met) {
                metodos.add(met);
            }
        }

        return new DeclaracionClase(visibilidad, nombre, nombrePadre, atributos, constructores, metodos, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclaracionAtributo(zetarianoParser.DeclaracionAtributoContext ctx) {
        String visibilidad = ctx.modificador() != null ? ctx.modificador().getText() : "default";
        int dims = ctx.CORCHETE_IZQ().size();
        String tipo = ctx.tipo().getText() + "[]".repeat(dims);
        String nombre = ctx.ID().getText();
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        if (dims > 0) {
            return new DeclaracionArreglo(visibilidad, tipo, nombre, Collections.emptyList(), valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
        }
        return new DeclaracionVariable(visibilidad, tipo, nombre, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitConstructor(zetarianoParser.ConstructorContext ctx) {
        String visibilidad = ctx.modificador() != null ? ctx.modificador().getText() : "public";
        String nombre = ctx.ID().getText();
        List<Parametro> params = extraerParametros(ctx.parametros());
        Bloque ambito = (Bloque) visit(ctx.bloque());
        return new Constructor(visibilidad, nombre, params, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitMetodo(zetarianoParser.MetodoContext ctx) {
        boolean esOverride = !ctx.ARROBA_OVERRIDE().isEmpty();
        String visibilidad = ctx.modificador() != null ? ctx.modificador().getText() : "default";
        String tipoRetorno = ctx.tipoRetorno().getText();
        String nombre = ctx.ID().getText();
        List<Parametro> params = extraerParametros(ctx.parametros());
        Bloque ambito = (Bloque) visit(ctx.bloque());
        return new Funcion(visibilidad, esOverride, tipoRetorno, nombre, params, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitBloque(zetarianoParser.BloqueContext ctx) {
        List<Instruccion> instrucciones = new ArrayList<>();
        for (zetarianoParser.InstruccionContext inst : ctx.instruccion()) {
            instrucciones.add((Instruccion) visit(inst));
        }
        return new Bloque(instrucciones, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitInstAccesoEncadenado(zetarianoParser.InstAccesoEncadenadoContext ctx) {
        Expresion expr = (Expresion) visit(ctx.accesoEncadenado());
        return new InstruccionExpresion(expr, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Declaraciones

    @Override
    public NodoAST visitDeclaracionVariable(zetarianoParser.DeclaracionVariableContext ctx) {
        String tipo = ctx.tipo().getText();
        String nombre = ctx.ID().getText();
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        return new DeclaracionVariable(null, tipo, nombre, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclaracionArreglo(zetarianoParser.DeclaracionArregloContext ctx) {
        String tipo = ctx.tipo().getText() + "[]".repeat(ctx.CORCHETE_IZQ().size());
        String nombre = ctx.ID().getText();
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        return new DeclaracionArreglo(null, tipo, nombre, Collections.emptyList(), valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitListaValores(zetarianoParser.ListaValoresContext ctx) {
        List<Expresion> elementos = new ArrayList<>();
        for (zetarianoParser.ElementoListaContext el : ctx.elementoLista()) {
            elementos.add((Expresion) visit(el));
        }
        return new ListaValores(elementos, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Instrucciones de Control y E/S

    @Override
    public NodoAST visitAsignacion(zetarianoParser.AsignacionContext ctx) {
        Expresion destino = (Expresion) visit(ctx.accesoEncadenado());
        Expresion valor = (Expresion) visit(ctx.valorInicial());
        return new Asignacion(destino, ctx.op.getText(), valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitImpresion(zetarianoParser.ImpresionContext ctx) {
        boolean salto = ctx.IMPRIMIR_LINEA() != null;
        List<Expresion> expresiones = new ArrayList<>();
        if (ctx.expresion() != null) {
            expresiones.add((Expresion) visit(ctx.expresion()));
        }
        return new Impresion(expresiones, salto, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLectura(zetarianoParser.LecturaContext ctx) {
        return new Lectura(null, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCondicionalSi(zetarianoParser.CondicionalSiContext ctx) {
        Expresion cond = (Expresion) visit(ctx.expresion());
        Bloque entonces = comoBloque((Instruccion) visit(ctx.instruccion(0)));
        String etiquetaSino = ctx.SINO() != null ? ctx.SINO().getText() : null;
        Bloque sino = ctx.instruccion().size() > 1 ? comoBloque((Instruccion) visit(ctx.instruccion(1))) : null;
        return new CondicionalSi(ctx.getStart().getText(), etiquetaSino, cond, entonces, Collections.emptyList(), sino, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCondicionalSwitch(zetarianoParser.CondicionalSwitchContext ctx) {
        Expresion expr = (Expresion) visit(ctx.expresion());
        List<CasoSwitch> casos = new ArrayList<>();
        for (zetarianoParser.CasoSwitchContext c : ctx.casoSwitch()) {
            casos.add((CasoSwitch) visit(c));
        }
        String etiquetaDefecto = null;
        Bloque defecto = null;
        if (ctx.defectoSwitch() != null) {
            etiquetaDefecto = ctx.defectoSwitch().getStart().getText();
            List<Instruccion> instsDef = new ArrayList<>();
            for (zetarianoParser.InstruccionContext i : ctx.defectoSwitch().instruccion()) {
                instsDef.add((Instruccion) visit(i));
            }
            defecto = new Bloque(instsDef, ctx.defectoSwitch().getStart().getLine(), ctx.defectoSwitch().getStart().getCharPositionInLine());
        }
        return new CondicionalSwitch(ctx.getStart().getText(), etiquetaDefecto, expr, casos, defecto, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCasoSwitch(zetarianoParser.CasoSwitchContext ctx) {
        Expresion valor = (Expresion) visit(ctx.expresion());
        List<Instruccion> insts = new ArrayList<>();
        for (zetarianoParser.InstruccionContext i : ctx.instruccion()) {
            insts.add((Instruccion) visit(i));
        }
        return new CasoSwitch(ctx.getStart().getText(), valor, insts, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloMientras(zetarianoParser.CicloMientrasContext ctx) {
        Expresion cond = (Expresion) visit(ctx.expresion());
        Bloque ambito = comoBloque((Instruccion) visit(ctx.instruccion()));
        return new CicloMientras(ctx.getStart().getText(), cond, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloHacer(zetarianoParser.CicloHacerContext ctx) {
        Bloque ambito = (Bloque) visit(ctx.bloque());
        Expresion cond = (Expresion) visit(ctx.expresion());
        return new CicloHacer(ctx.getStart().getText(), ambito, cond, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloPara(zetarianoParser.CicloParaContext ctx) {
        Instruccion inicio = ctx.paraIncio() != null ? (Instruccion) visit(ctx.paraIncio()) : null;
        Expresion cond = ctx.expresion() != null ? (Expresion) visit(ctx.expresion()) : null;
        Instruccion paso = ctx.paraPaso() != null ? (Instruccion) visit(ctx.paraPaso()) : null;
        Bloque ambito = comoBloque((Instruccion) visit(ctx.instruccion()));
        return new CicloPara(ctx.getStart().getText(), inicio, cond, paso, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitParaInicioDeclaracion(zetarianoParser.ParaInicioDeclaracionContext ctx) {
        String tipo = ctx.tipo().getText();
        String nombre = ctx.ID().getText();
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        return new DeclaracionVariable(null, tipo, nombre, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitIncrementoDecremento(zetarianoParser.IncrementoDecrementoContext ctx) {
        Expresion destino = (Expresion) visit(ctx.accesoEncadenado());
        return new IncrementoDecremento(destino, ctx.op.getText(), ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitControlRomper(zetarianoParser.ControlRomperContext ctx) {
        return new ControlCiclo("ROMPER", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitControlContinuar(zetarianoParser.ControlContinuarContext ctx) {
        return new ControlCiclo("CONTINUAR", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitRetorno(zetarianoParser.RetornoContext ctx) {
        Expresion valor = ctx.expresion() != null ? (Expresion) visit(ctx.expresion()) : null;
        return new Retorno(valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLlamadaSuper(zetarianoParser.LlamadaSuperContext ctx) {
        return new LlamadaSuper(extraerArgumentos(ctx.argumentos()), ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Accesos y Expresiones

    @Override
    public NodoAST visitAccesoEncadenado(zetarianoParser.AccesoEncadenadoContext ctx) {
        Token base = ctx.ID() != null ? ctx.ID().getSymbol() : ctx.SUPER().getSymbol();
        Expresion actual = new Identificador(base.getText(), base.getLine(), base.getCharPositionInLine());

        for (zetarianoParser.OperacionAccesoContext op : ctx.operacionAcceso()) {
            Token t = op.getStart();
            if (op instanceof zetarianoParser.AccesoAtributoContext atributo) {
                actual = new AccesoAtributo(actual, atributo.ID().getText(), t.getLine(), t.getCharPositionInLine());
            } else if (op instanceof zetarianoParser.AccesoIndiceContext indice) {
                actual = new AccesoIndice(actual, (Expresion) visit(indice.expresion()), t.getLine(), t.getCharPositionInLine());
            } else if (op instanceof zetarianoParser.AccesoLlamadaContext llamada) {
                actual = new Llamada(actual, extraerArgumentos(llamada.argumentos()), t.getLine(), t.getCharPositionInLine());
            }
        }
        return actual;
    }

    @Override
    public NodoAST visitExprNuevoArreglo(zetarianoParser.ExprNuevoArregloContext ctx) {
        String tipoBase = ctx.tipo().getText();
        List<Expresion> dims = new ArrayList<>();
        for (zetarianoParser.ExpresionContext e : ctx.expresion()) {
            dims.add((Expresion) visit(e));
        }
        return new NuevoArreglo(tipoBase, dims, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitExprNuevo(zetarianoParser.ExprNuevoContext ctx) {
        return new NuevoObjeto(ctx.ID().getText(), extraerArgumentos(ctx.argumentos()), ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitExprLeer(zetarianoParser.ExprLeerContext ctx) {
        return new ExpresionLectura(ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitExprUnaria(zetarianoParser.ExprUnariaContext ctx) {
        return new OperacionUnaria(ctx.op.getText(), (Expresion) visit(ctx.expresion()), ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitExprMultiplicativa(zetarianoParser.ExprMultiplicativaContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprAditiva(zetarianoParser.ExprAditivaContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprRelacional(zetarianoParser.ExprRelacionalContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprIgualdad(zetarianoParser.ExprIgualdadContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprConjuncion(zetarianoParser.ExprConjuncionContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), "&&", ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprDisyuncion(zetarianoParser.ExprDisyuncionContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), "||", ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprTernaria(zetarianoParser.ExprTernariaContext ctx) {
        Expresion cond = (Expresion) visit(ctx.expresion(0));
        Expresion siV = (Expresion) visit(ctx.expresion(1));
        Expresion siF = (Expresion) visit(ctx.expresion(2));
        return new ExpresionTernaria(cond, siV, siF, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Literales

    @Override
    public NodoAST visitLitEntero(zetarianoParser.LitEnteroContext ctx) {
        return new Literal(Integer.parseInt(ctx.getText()), "ENTERO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitDecimal(zetarianoParser.LitDecimalContext ctx) {
        return new Literal(Double.parseDouble(ctx.getText()), "DECIMAL", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitCadena(zetarianoParser.LitCadenaContext ctx) {
        String textoConComillas = ctx.getText();
        String textoSinComillas = textoConComillas.substring(1, textoConComillas.length() - 1);
        return new Literal(textoSinComillas, "CADENA", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitCaracter(zetarianoParser.LitCaracterContext ctx) {
        char caracter = ctx.getText().charAt(1);
        return new Literal(caracter, "CARACTER", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLit_Booleano(zetarianoParser.Lit_BooleanoContext ctx) {
        return new Literal(Boolean.parseBoolean(ctx.getText()), "BOOLEANO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitNulo(zetarianoParser.LitNuloContext ctx) {
        return new Literal(null, "NULO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Helpers

    private Bloque comoBloque(Instruccion inst) {
        if (inst instanceof Bloque b) return b;
        return new Bloque(List.of(inst), inst.getLinea(), inst.getColumna());
    }

    private OperacionBinaria crearOperacionBinaria(zetarianoParser.ExpresionContext izqCtx, String op, zetarianoParser.ExpresionContext derCtx, Token start) {
        return new OperacionBinaria((Expresion) visit(izqCtx), op, (Expresion) visit(derCtx), start.getLine(), start.getCharPositionInLine());
    }

    private List<Expresion> extraerArgumentos(zetarianoParser.ArgumentosContext ctx) {
        List<Expresion> args = new ArrayList<>();
        if (ctx != null) {
            for (zetarianoParser.ExpresionContext e : ctx.expresion()) {
                args.add((Expresion) visit(e));
            }
        }
        return args;
    }

    private List<Parametro> extraerParametros(zetarianoParser.ParametrosContext ctx) {
        List<Parametro> params = new ArrayList<>();
        if (ctx != null) {
            for (zetarianoParser.ParametroContext p : ctx.parametro()) {
                int dims = p.CORCHETE_IZQ().size();
                String tipo = p.tipo().getText() + "[]".repeat(dims);
                TipoParametro tipoParametro = dims > 0 ? TipoParametro.ARREGLO : TipoParametro.VALOR;
                params.add(new Parametro(tipo, p.ID().getText(), tipoParametro, p.getStart().getLine(), p.getStart().getCharPositionInLine()));
            }
        }
        return params;
    }
}
