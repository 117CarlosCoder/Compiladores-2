package com.compiladores.visitor;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.NodoAST;
import com.compiladores.ast.expresiones.*;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.yBaseVisitor;
import com.compiladores.yParser;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ConstructorAstY extends yBaseVisitor<NodoAST> {

    @Override
    protected NodoAST aggregateResult(NodoAST aggregate, NodoAST nextResult) {
        return nextResult != null ? nextResult : aggregate;
    }

    @Override
    public NodoAST visitPrograma(yParser.ProgramaContext ctx) {
        List<Instruccion> globales = new ArrayList<>();

        if (ctx.seccionEstructuras() != null) {
            for (yParser.DeclaracionEstructuraContext est : ctx.seccionEstructuras().declaracionEstructura()) {
                globales.add((Instruccion) visit(est));
            }
        }
        if (ctx.seccionFunciones() != null) {
            for (yParser.DeclaracionFuncionContext fun : ctx.seccionFunciones().declaracionFuncion()) {
                globales.add((Instruccion) visit(fun));
            }
        }

        Token start = ctx.getStart();
        return new Programa("Y?", Collections.emptyList(), globales, Collections.emptyList(), start.getLine(), start.getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclaracionEstructura(yParser.DeclaracionEstructuraContext ctx) {
        String nombre = ctx.ID().getText();
        List<Instruccion> campos = new ArrayList<>();
        for (yParser.CampoEstructuraContext campo : ctx.bloqueCampos().campoEstructura()) {
            campos.add((Instruccion) visit(campo));
        }
        return new DeclaracionEstructura(nombre, campos, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCampoEstructura(yParser.CampoEstructuraContext ctx) {
        String tipo = ctx.tipo().getText();
        String nombre = ctx.ID().getText();
        if (!ctx.expresion().isEmpty()) {
            List<Expresion> dimensiones = new ArrayList<>();
            for (yParser.ExpresionContext dimCtx : ctx.expresion()) {
                dimensiones.add((Expresion) visit(dimCtx));
            }
            return new DeclaracionArreglo(null, tipo, nombre, dimensiones, null, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
        }
        return new DeclaracionVariable(null, tipo, nombre, null, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclaracionFuncion(yParser.DeclaracionFuncionContext ctx) {
        String nombre = ctx.ID().getText();
        String tipoRetorno = ctx.tipo() != null ? ctx.tipo().getText() : "void";
        List<Parametro> parametros = extraerParametros(ctx.parametros());
        Bloque ambito = (Bloque) visit(ctx.bloque());
        return new Funcion(null, false, tipoRetorno, nombre, parametros, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitBloque(yParser.BloqueContext ctx) {
        List<Instruccion> instrucciones = new ArrayList<>();
        for (yParser.InstruccionContext inst : ctx.instruccion()) {
            instrucciones.add((Instruccion) visit(inst));
        }
        return new Bloque(instrucciones, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitInstAcceso(yParser.InstAccesoContext ctx) {
        Expresion expr = (Expresion) visit(ctx.acceso());
        return new InstruccionExpresion(expr, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Declaraciones

    @Override
    public NodoAST visitDeclaracionVariable(yParser.DeclaracionVariableContext ctx) {
        String tipo = ctx.tipo().getText();
        String nombre = ctx.ID().getText();
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        return new DeclaracionVariable(null, tipo, nombre, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclaracionArreglo(yParser.DeclaracionArregloContext ctx) {
        String tipo = ctx.tipo().getText();
        String nombre = ctx.ID().getText();
        List<Expresion> dimensiones = new ArrayList<>();
        for (yParser.ExpresionContext dimCtx : ctx.expresion()) {
            dimensiones.add((Expresion) visit(dimCtx));
        }
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        return new DeclaracionArreglo(null, tipo, nombre, dimensiones, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitListaValores(yParser.ListaValoresContext ctx) {
        List<Expresion> elementos = new ArrayList<>();
        for (yParser.ElementoListaContext el : ctx.elementoLista()) {
            elementos.add((Expresion) visit(el));
        }
        return new ListaValores(elementos, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Instrucciones de Control y E/S

    @Override
    public NodoAST visitAsignacion(yParser.AsignacionContext ctx) {
        Expresion destino = (Expresion) visit(ctx.acceso());
        Expresion valor = (Expresion) visit(ctx.valorInicial());
        return new Asignacion(destino, "=", valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitImpresion(yParser.ImpresionContext ctx) {
        List<Expresion> expresiones = new ArrayList<>();
        for (yParser.ExpresionContext e : ctx.expresion()) {
            expresiones.add((Expresion) visit(e));
        }
        return new Impresion(expresiones, true, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLectura(yParser.LecturaContext ctx) {
        return new Lectura(null, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCondicionalSi(yParser.CondicionalSiContext ctx) {
        Expresion condPrincipal = (Expresion) visit(ctx.expresion(0));
        Bloque bloquePrincipal = (Bloque) visit(ctx.bloque(0));

        List<CondicionalSi> sinoSi = new ArrayList<>();
        int numExpresiones = ctx.expresion().size();
        for (int i = 1; i < numExpresiones; i++) {
            Expresion cond = (Expresion) visit(ctx.expresion(i));
            Bloque b = (Bloque) visit(ctx.bloque(i));
            String etiquetaRama = ctx.SINO(i - 1).getText();
            sinoSi.add(new CondicionalSi(etiquetaRama, null, cond, b, Collections.emptyList(), null, b.getLinea(), b.getColumna()));
        }

        String etiquetaSino = null;
        Bloque sino = null;
        if (ctx.CONTRARIO() != null) {
            etiquetaSino = ctx.CONTRARIO().getText();
            sino = (Bloque) visit(ctx.bloque(ctx.bloque().size() - 1));
        }

        return new CondicionalSi(ctx.getStart().getText(), etiquetaSino, condPrincipal, bloquePrincipal, sinoSi, sino, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCondicionalElegir(yParser.CondicionalElegirContext ctx) {
        Expresion expr = (Expresion) visit(ctx.expresion());
        List<CasoSwitch> casos = new ArrayList<>();
        for (yParser.CasoElegirContext c : ctx.casoElegir()) {
            casos.add((CasoSwitch) visit(c));
        }
        String etiquetaDefecto = null;
        Bloque defecto = null;
        if (ctx.siempreElegir() != null) {
            etiquetaDefecto = ctx.siempreElegir().getStart().getText();
            if (ctx.siempreElegir().bloque() != null) {
                defecto = (Bloque) visit(ctx.siempreElegir().bloque());
            } else {
                List<Instruccion> insts = new ArrayList<>();
                for (yParser.InstruccionContext i : ctx.siempreElegir().instruccion()) {
                    insts.add((Instruccion) visit(i));
                }
                defecto = new Bloque(insts, ctx.siempreElegir().getStart().getLine(), ctx.siempreElegir().getStart().getCharPositionInLine());
            }
        }
        return new CondicionalSwitch(ctx.getStart().getText(), etiquetaDefecto, expr, casos, defecto, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCasoElegir(yParser.CasoElegirContext ctx) {
        Expresion valor = (Expresion) visit(ctx.expresion());
        List<Instruccion> insts = new ArrayList<>();
        if (ctx.bloque() != null) {
            Bloque b = (Bloque) visit(ctx.bloque());
            insts.addAll(b.getInstrucciones());
        } else {
            for (yParser.InstruccionContext i : ctx.instruccion()) {
                insts.add((Instruccion) visit(i));
            }
        }
        return new CasoSwitch(ctx.getStart().getText(), valor, insts, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloMientras(yParser.CicloMientrasContext ctx) {
        Expresion cond = (Expresion) visit(ctx.expresion());
        Bloque ambito = (Bloque) visit(ctx.bloque());
        return new CicloMientras(ctx.getStart().getText(), cond, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloHacer(yParser.CicloHacerContext ctx) {
        Bloque ambito = (Bloque) visit(ctx.bloque());
        Expresion cond = (Expresion) visit(ctx.expresion());
        return new CicloHacer(ctx.getStart().getText(), ambito, cond, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloPara(yParser.CicloParaContext ctx) {
        Instruccion inicio = (Instruccion) visit(ctx.paraInicio());
        Expresion cond = (Expresion) visit(ctx.expresion());
        Instruccion paso = (Instruccion) visit(ctx.paraPaso());
        Bloque ambito = (Bloque) visit(ctx.bloque());
        return new CicloPara(ctx.getStart().getText(), inicio, cond, paso, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitParaInicioDeclaracion(yParser.ParaInicioDeclaracionContext ctx) {
        String tipo = ctx.tipo().getText();
        String nombre = ctx.ID().getText();
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        return new DeclaracionVariable(null, tipo, nombre, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitIncrementoDecremento(yParser.IncrementoDecrementoContext ctx) {
        Expresion destino = (Expresion) visit(ctx.acceso());
        return new IncrementoDecremento(destino, ctx.op.getText(), ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitControlRomper(yParser.ControlRomperContext ctx) {
        return new ControlCiclo("ROMPER", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitControlContinuar(yParser.ControlContinuarContext ctx) {
        return new ControlCiclo("CONTINUAR", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitRetorno(yParser.RetornoContext ctx) {
        Expresion valor = ctx.expresion() != null ? (Expresion) visit(ctx.expresion()) : null;
        return new Retorno(valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Accesos y Expresiones

    @Override
    public NodoAST visitAcceso(yParser.AccesoContext ctx) {
        Token tokId = ctx.ID().getSymbol();
        Expresion actual = new Identificador(tokId.getText(), tokId.getLine(), tokId.getCharPositionInLine());

        for (yParser.OperacionAccesoContext op : ctx.operacionAcceso()) {
            Token t = op.getStart();
            if (op instanceof yParser.AccesoAtributoContext atributo) {
                actual = new AccesoAtributo(actual, atributo.ID().getText(), t.getLine(), t.getCharPositionInLine());
            } else if (op instanceof yParser.AccesoIndiceContext indice) {
                actual = new AccesoIndice(actual, (Expresion) visit(indice.expresion()), t.getLine(), t.getCharPositionInLine());
            } else if (op instanceof yParser.AccesoLlamadaContext llamada) {
                actual = new Llamada(actual, extraerArgumentos(llamada.argumentos()), t.getLine(), t.getCharPositionInLine());
            }
        }
        return actual;
    }

    @Override
    public NodoAST visitExprLeer(yParser.ExprLeerContext ctx) {
        return new ExpresionLectura(ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitExprUnaria(yParser.ExprUnariaContext ctx) {
        return new OperacionUnaria(ctx.op.getText(), (Expresion) visit(ctx.expresion()), ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitExprMultiplicativa(yParser.ExprMultiplicativaContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprAditiva(yParser.ExprAditivaContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprRelacional(yParser.ExprRelacionalContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprIgualdad(yParser.ExprIgualdadContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprConjuncion(yParser.ExprConjuncionContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), "&&", ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprDisyuncion(yParser.ExprDisyuncionContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), "||", ctx.expresion(1), ctx.getStart());
    }

    // Literales

    @Override
    public NodoAST visitLitEntero(yParser.LitEnteroContext ctx) {
        return new Literal(Integer.parseInt(ctx.getText()), "ENTERO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitDecimal(yParser.LitDecimalContext ctx) {
        return new Literal(Double.parseDouble(ctx.getText()), "DECIMAL", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitCadena(yParser.LitCadenaContext ctx) {
        String textoConComillas = ctx.getText();
        String textoSinComillas = textoConComillas.substring(1, textoConComillas.length() - 1);
        return new Literal(textoSinComillas, "CADENA", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitCaracter(yParser.LitCaracterContext ctx) {
        char caracter = ctx.getText().charAt(1);
        return new Literal(caracter, "CARACTER", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitVerdadero(yParser.LitVerdaderoContext ctx) {
        return new Literal(true, "BOOLEANO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitFalso(yParser.LitFalsoContext ctx) {
        return new Literal(false, "BOOLEANO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    // Helpers

    private OperacionBinaria crearOperacionBinaria(yParser.ExpresionContext izqCtx, String op, yParser.ExpresionContext derCtx, Token start) {
        return new OperacionBinaria((Expresion) visit(izqCtx), op, (Expresion) visit(derCtx), start.getLine(), start.getCharPositionInLine());
    }

    private List<Expresion> extraerArgumentos(yParser.ArgumentosContext ctx) {
        List<Expresion> args = new ArrayList<>();
        if (ctx != null) {
            for (yParser.ExpresionContext e : ctx.expresion()) {
                args.add((Expresion) visit(e));
            }
        }
        return args;
    }

    private List<Parametro> extraerParametros(yParser.ParametrosContext ctx) {
        List<Parametro> params = new ArrayList<>();
        if (ctx != null) {
            for (yParser.ParametroContext p : ctx.parametro()) {
                if (p instanceof yParser.ParamNormalContext pn) {
                    params.add(new Parametro(pn.tipo().getText(), pn.ID().getText(), TipoParametro.VALOR, pn.getStart().getLine(), pn.getStart().getCharPositionInLine()));
                } else if (p instanceof yParser.ParamArregloContext pa) {
                    params.add(new Parametro(pa.tipo().getText(), pa.ID().getText(), TipoParametro.ARREGLO, pa.getStart().getLine(), pa.getStart().getCharPositionInLine()));
                } else if (p instanceof yParser.ParamEstructuraContext pe) {
                    params.add(new Parametro(pe.tipo().getText(), pe.ID().getText(), TipoParametro.ESTRUCTURA, pe.getStart().getLine(), pe.getStart().getCharPositionInLine()));
                }
            }
        }
        return params;
    }
}
