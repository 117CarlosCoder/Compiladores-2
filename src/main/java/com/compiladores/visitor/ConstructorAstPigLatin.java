package com.compiladores.visitor;

import com.compiladores.piglatinBaseVisitor;
import com.compiladores.piglatinParser;
import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.NodoAST;
import com.compiladores.ast.expresiones.*;
import com.compiladores.ast.instrucciones.*;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ParseTree;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ConstructorAstPigLatin extends piglatinBaseVisitor<NodoAST> {

    @Override
    public NodoAST visitPrograma(piglatinParser.ProgramaContext ctx) {
        List<String> imports = new ArrayList<>();
        for (piglatinParser.ImportacionContext imp : ctx.importacion()) {
            imports.add(imp.ruta().getText());
        }

        List<Instruccion> seccionVariables = new ArrayList<>();
        if (ctx.seccionVariables() != null) {
            for (ParseTree hijo : ctx.seccionVariables().children) {
                if (hijo instanceof piglatinParser.DeclaracionVariableContext || hijo instanceof piglatinParser.DeclaracionArregloContext) {
                    seccionVariables.add((Instruccion) visit(hijo));
                }
            }
        }

        List<Instruccion> seccionMaior = new ArrayList<>();
        for (piglatinParser.InstruccionContext inst : ctx.seccionMaior().instruccion()) {
            seccionMaior.add((Instruccion) visit(inst));
        }

        Token start = ctx.getStart();
        return new Programa("PigLatin", imports, seccionVariables, seccionMaior, start.getLine(), start.getCharPositionInLine());
    }

    @Override
    public NodoAST visitBloque(piglatinParser.BloqueContext ctx) {
        List<Instruccion> instrucciones = new ArrayList<>();
        for (piglatinParser.InstruccionContext inst : ctx.instruccion()) {
            instrucciones.add((Instruccion) visit(inst));
        }
        return new Bloque(instrucciones, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    //Instrucciones

    @Override
    public NodoAST visitInstDeclaracionVariable(piglatinParser.InstDeclaracionVariableContext ctx) {
        return visit(ctx.declaracionVariable());
    }

    @Override
    public NodoAST visitInstDeclaracionArreglo(piglatinParser.InstDeclaracionArregloContext ctx) {
        return visit(ctx.declaracionArreglo());
    }

    @Override
    public NodoAST visitInstAsignacion(piglatinParser.InstAsignacionContext ctx) {
        return visit(ctx.asignacion());
    }

    @Override
    public NodoAST visitInstImpresion(piglatinParser.InstImpresionContext ctx) {
        return visit(ctx.impresion());
    }

    @Override
    public NodoAST visitInstLectura(piglatinParser.InstLecturaContext ctx) {
        return visit(ctx.lectura());
    }

    @Override
    public NodoAST visitInstCondicionalSi(piglatinParser.InstCondicionalSiContext ctx) {
        return visit(ctx.condicionalSi());
    }

    @Override
    public NodoAST visitInstCicloMientras(piglatinParser.InstCicloMientrasContext ctx) {
        return visit(ctx.cicloMientras());
    }

    @Override
    public NodoAST visitInstCicloHacer(piglatinParser.InstCicloHacerContext ctx) {
        return visit(ctx.cicloHacer());
    }

    @Override
    public NodoAST visitInstCicloPara(piglatinParser.InstCicloParaContext ctx) {
        return visit(ctx.cicloPara());
    }

    @Override
    public NodoAST visitInstControlCiclo(piglatinParser.InstControlCicloContext ctx) {
        return visit(ctx.controlCiclo());
    }

    @Override
    public NodoAST visitInstAccesoEncadenado(piglatinParser.InstAccesoEncadenadoContext ctx) {
        Expresion expr = (Expresion) visit(ctx.accesoEncadenado());
        return new InstruccionExpresion(expr, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitInstIncrementoDecremento(piglatinParser.InstIncrementoDecrementoContext ctx) {
        return visit(ctx.incrementoDecremento());
    }

    //Declaraciones

    @Override
    public NodoAST visitDeclVarNormal(piglatinParser.DeclVarNormalContext ctx) {
        String nombre = ctx.ID().getText();
        String tipo = ctx.tipo().getText();
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        return new DeclaracionVariable(null, tipo, nombre, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclVarNuevo(piglatinParser.DeclVarNuevoContext ctx) {
        String nombre = ctx.ID(0).getText();
        String nombreClase = ctx.ID(1).getText();
        String tipo = ctx.tipo() != null ? ctx.tipo().getText() : nombreClase;
        List<Expresion> args = extraerArgumentos(ctx.argumentos());
        NuevoObjeto nuevo = new NuevoObjeto(nombreClase, args, ctx.NUEVO().getSymbol().getLine(), ctx.NUEVO().getSymbol().getCharPositionInLine());
        return new DeclaracionVariable(null, tipo, nombre, nuevo, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclVarNulo(piglatinParser.DeclVarNuloContext ctx) {
        String nombre = ctx.ID().getText();
        String tipo = ctx.tipo().getText();
        Literal nulo = new Literal(null, "NULO", ctx.NULO().getSymbol().getLine(), ctx.NULO().getSymbol().getCharPositionInLine());
        return new DeclaracionVariable(null, tipo, nombre, nulo, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitDeclaracionArreglo(piglatinParser.DeclaracionArregloContext ctx) {
        String nombre = ctx.ID().getText();
        String tipo = ctx.tipo().getText();
        List<Expresion> dimensiones = new ArrayList<>();
        for (piglatinParser.ExpresionContext dimCtx : ctx.expresion()) {
            dimensiones.add((Expresion) visit(dimCtx));
        }
        Expresion valor = ctx.listaValores() != null ? (Expresion) visit(ctx.listaValores()) : null;
        return new DeclaracionArreglo(null, tipo, nombre, dimensiones, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    //Valores y Listas

    @Override
    public NodoAST visitValorExpresion(piglatinParser.ValorExpresionContext ctx) {
        return visit(ctx.expresion());
    }

    @Override
    public NodoAST visitValorLista(piglatinParser.ValorListaContext ctx) {
        return visit(ctx.listaValores());
    }

    @Override
    public NodoAST visitListaValores(piglatinParser.ListaValoresContext ctx) {
        List<Expresion> elementos = new ArrayList<>();
        for (piglatinParser.ElementoListaContext el : ctx.elementoLista()) {
            elementos.add((Expresion) visit(el));
        }
        return new ListaValores(elementos, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitElementoExpresion(piglatinParser.ElementoExpresionContext ctx) {
        return visit(ctx.expresion());
    }

    @Override
    public NodoAST visitElementoAnidado(piglatinParser.ElementoAnidadoContext ctx) {
        return visit(ctx.listaValores());
    }

    //Sentencias de Control y E-S

    @Override
    public NodoAST visitAsignacion(piglatinParser.AsignacionContext ctx) {
        Expresion destino = (Expresion) visit(ctx.accesoEncadenado());
        Expresion valor = ctx.valorInicial() != null ? (Expresion) visit(ctx.valorInicial()) : null;
        return new Asignacion(destino, "=", valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitImpresion(piglatinParser.ImpresionContext ctx) {
        List<Expresion> expresiones = new ArrayList<>();
        for (piglatinParser.ExpresionContext e : ctx.expresion()) {
            expresiones.add((Expresion) visit(e));
        }
        return new Impresion(expresiones, true, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLectura(piglatinParser.LecturaContext ctx) {
        Expresion destino = null;
        if (ctx.ID() != null) {
            Token tok = ctx.ID().getSymbol();
            destino = new Identificador(tok.getText(), tok.getLine(), tok.getCharPositionInLine());
        }
        return new Lectura(destino, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCondicionalSi(piglatinParser.CondicionalSiContext ctx) {
        Expresion condicion = (Expresion) visit(ctx.expresion());
        Bloque entonces = (Bloque) visit(ctx.bloque());

        List<CondicionalSi> sinoSi = new ArrayList<>();
        for (piglatinParser.RamaSinoSiContext rama : ctx.ramaSinoSi()) {
            sinoSi.add((CondicionalSi) visit(rama));
        }

        String etiquetaSino = ctx.ramaSino() != null ? ctx.ramaSino().getStart().getText() : null;
        Bloque sino = ctx.ramaSino() != null ? (Bloque) visit(ctx.ramaSino().bloque()) : null;
        return new CondicionalSi(ctx.getStart().getText(), etiquetaSino, condicion, entonces, sinoSi, sino, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitRamaSinoSi(piglatinParser.RamaSinoSiContext ctx) {
        Expresion condicion = (Expresion) visit(ctx.expresion());
        Bloque entonces = (Bloque) visit(ctx.bloque());
        return new CondicionalSi(ctx.getStart().getText(), null, condicion, entonces, Collections.emptyList(), null, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloMientras(piglatinParser.CicloMientrasContext ctx) {
        Expresion cond = (Expresion) visit(ctx.expresion());
        Bloque ambito = (Bloque) visit(ctx.bloque());
        return new CicloMientras(ctx.getStart().getText(), cond, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloHacer(piglatinParser.CicloHacerContext ctx) {
        Bloque ambito = (Bloque) visit(ctx.bloque());
        Expresion cond = (Expresion) visit(ctx.expresion());
        return new CicloHacer(ctx.getStart().getText(), ambito, cond, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitCicloPara(piglatinParser.CicloParaContext ctx) {
        Instruccion inicio = (Instruccion) visit(ctx.paraIncio());
        Expresion cond = (Expresion) visit(ctx.expresion());
        Instruccion paso = (Instruccion) visit(ctx.paraPaso());
        Bloque ambito = (Bloque) visit(ctx.bloque());
        return new CicloPara(ctx.getStart().getText(), inicio, cond, paso, ambito, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitParaInicioDeclaracion(piglatinParser.ParaInicioDeclaracionContext ctx) {
        String nombre = ctx.ID().getText();
        String tipo = ctx.tipo().getText();
        Expresion valor = (Expresion) visit(ctx.expresion());
        return new DeclaracionVariable(null, tipo, nombre, valor, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitParaInicioAsignacion(piglatinParser.ParaInicioAsignacionContext ctx) {
        return visit(ctx.asignacion());
    }

    @Override
    public NodoAST visitParaPasoAsignacion(piglatinParser.ParaPasoAsignacionContext ctx) {
        return visit(ctx.asignacion());
    }

    @Override
    public NodoAST visitParaPasoIncremento(piglatinParser.ParaPasoIncrementoContext ctx) {
        return visit(ctx.incrementoDecremento());
    }

    @Override
    public NodoAST visitIncrementoDecremento(piglatinParser.IncrementoDecrementoContext ctx) {
        Expresion destino = (Expresion) visit(ctx.accesoEncadenado());
        return new IncrementoDecremento(destino, ctx.op.getText(), ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitControlRomper(piglatinParser.ControlRomperContext ctx) {
        return new ControlCiclo("ROMPER", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitControlContinuar(piglatinParser.ControlContinuarContext ctx) {
        return new ControlCiclo("CONTINUAR", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    //Accesos y Expresion

    @Override
    public NodoAST visitAccesoEncadenado(piglatinParser.AccesoEncadenadoContext ctx) {
        Token tokId = ctx.ID().getSymbol();
        Expresion actual = new Identificador(tokId.getText(), tokId.getLine(), tokId.getCharPositionInLine());

        for (piglatinParser.OperacionAccesoContext op : ctx.operacionAcceso()) {
            Token t = op.getStart();
            if (op instanceof piglatinParser.AccesoAtributoContext atributo) {
                actual = new AccesoAtributo(actual, atributo.ID().getText(), t.getLine(), t.getCharPositionInLine());
            } else if (op instanceof piglatinParser.AccesoIndiceContext indice) {
                Expresion exprIndice = (Expresion) visit(indice.expresion());
                actual = new AccesoIndice(actual, exprIndice, t.getLine(), t.getCharPositionInLine());
            } else if (op instanceof piglatinParser.AccesoLlamadaContext llamada) {
                List<Expresion> args = extraerArgumentos(llamada.argumentos());
                actual = new Llamada(actual, args, t.getLine(), t.getCharPositionInLine());
            }
        }
        return actual;
    }

    @Override
    public NodoAST visitExprParentesis(piglatinParser.ExprParentesisContext ctx) {
        return visit(ctx.expresion());
    }

    @Override
    public NodoAST visitExprNuevo(piglatinParser.ExprNuevoContext ctx) {
        String nombreClase = ctx.ID().getText();
        List<Expresion> args = extraerArgumentos(ctx.argumentos());
        return new NuevoObjeto(nombreClase, args, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitExprUnaria(piglatinParser.ExprUnariaContext ctx) {
        Expresion operando = (Expresion) visit(ctx.expresion());
        return new OperacionUnaria(ctx.op.getText(), operando, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitExprMultiplicativa(piglatinParser.ExprMultiplicativaContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprAditiva(piglatinParser.ExprAditivaContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprRelacional(piglatinParser.ExprRelacionalContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprIgualdad(piglatinParser.ExprIgualdadContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), ctx.op.getText(), ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprConjuncion(piglatinParser.ExprConjuncionContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), "&&", ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprDisyuncion(piglatinParser.ExprDisyuncionContext ctx) {
        return crearOperacionBinaria(ctx.expresion(0), "||", ctx.expresion(1), ctx.getStart());
    }

    @Override
    public NodoAST visitExprAccesoEncadenado(piglatinParser.ExprAccesoEncadenadoContext ctx) {
        return visit(ctx.accesoEncadenado());
    }

    @Override
    public NodoAST visitExprLiteral(piglatinParser.ExprLiteralContext ctx) {
        return visit(ctx.literal());
    }

    //Literales

    @Override
    public NodoAST visitLitEntero(piglatinParser.LitEnteroContext ctx) {
        return new Literal(Integer.parseInt(ctx.getText()), "ENTERO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitDecimal(piglatinParser.LitDecimalContext ctx) {
        return new Literal(Double.parseDouble(ctx.getText()), "DECIMAL", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitCadena(piglatinParser.LitCadenaContext ctx) {
        String textoConComillas = ctx.getText();
        String textoSinComillas = textoConComillas.substring(1, textoConComillas.length() - 1);
        return new Literal(textoSinComillas, "CADENA", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitCaracter(piglatinParser.LitCaracterContext ctx) {
        String textoConComillas = ctx.getText();
        char caracter = textoConComillas.charAt(1);
        return new Literal(caracter, "CARACTER", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitBooleano(piglatinParser.LitBooleanoContext ctx) {
        boolean valor = ctx.getText().equals("verum");
        return new Literal(valor, "BOOLEANO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    @Override
    public NodoAST visitLitNulo(piglatinParser.LitNuloContext ctx) {
        return new Literal(null, "NULO", ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
    }

    //Helpers

    private OperacionBinaria crearOperacionBinaria(piglatinParser.ExpresionContext izqCtx, String op, piglatinParser.ExpresionContext derCtx, Token start) {
        Expresion izq = (Expresion) visit(izqCtx);
        Expresion der = (Expresion) visit(derCtx);
        return new OperacionBinaria(izq, op, der, start.getLine(), start.getCharPositionInLine());
    }

    private List<Expresion> extraerArgumentos(piglatinParser.ArgumentosContext ctx) {
        List<Expresion> args = new ArrayList<>();
        if (ctx != null) {
            for (piglatinParser.ExpresionContext e : ctx.expresion()) {
                args.add((Expresion) visit(e));
            }
        }
        return args;
    }
}
