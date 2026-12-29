package com.compiladores.semantico.analizador;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.ProyectoAST;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.semantico.tabla.TablaSimbolos;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.servicio.modelo.ErrorCompilacion;

import java.util.List;
import java.util.Map;

import static com.compiladores.semantico.analizador.VerificadorTipos.*;

public class AnalizadorSemantico {

    private ContextoSemantico ctx;
    private EvaluadorExpresiones evaluador;

    public String analizar(ProyectoAST proyecto, TablaSimbolos tabla, List<ErrorCompilacion> errores) {
        if (proyecto == null || tabla == null) return "";

        this.ctx = new ContextoSemantico(tabla, errores);
        this.evaluador = new EvaluadorExpresiones(ctx);

        ctx.getTraza().escribirTablaEnTraza(tabla);
        ctx.getTraza().abrirSeccionEnTraza("INICIO ANÁLISIS SEMÁNTICO (Pasada 2)");
        for (Map.Entry<String, Programa> importado : proyecto.getProgramasImportados().entrySet()) {
            analizarPrograma(importado.getValue(), importado.getKey());
        }
        if (proyecto.getPrincipal() != null) {
            analizarPrograma(proyecto.getPrincipal(), proyecto.getArchivoPrincipal());
        }
        ctx.getTraza().cerrarSeccionEnTraza();
        ctx.getTraza().escribirPasoEnTraza("FIN ANÁLISIS SEMÁNTICO (" + (errores != null ? errores.size() : 0) + " error(es))");
        return ctx.getTraza().obtenerTextoTraza();
    }

    private void analizarPrograma(Programa programa, String nombreArchivo) {
        ctx.setArchivoActual(nombreArchivo);
        ctx.setAmbitoActual(ctx.getTabla().getAmbitoGlobal());
        ctx.getTraza().abrirSeccionEnTraza("Archivo: " + nombreArchivo + " [ámbito GLOBAL]");
        validarPaqueteArchivo(programa, nombreArchivo);
        analizarLista(programa.getGlobales());

        if (!programa.getAmbito().isEmpty()) {
            ctx.enAmbito(programa, () -> analizarLista(programa.getAmbito()));
        }
        ctx.getTraza().cerrarSeccionEnTraza();
    }

    private void validarPaqueteArchivo(Programa programa, String nombreArchivo) {
        String paqueteDeclarado = programa.getPaquete();
        if (paqueteDeclarado == null || paqueteDeclarado.isBlank() || nombreArchivo == null) return;

        String normalizado = nombreArchivo.replace('\\', '/');
        int ultimaBarra = normalizado.lastIndexOf('/');
        if (ultimaBarra <= 0) return;

        String paqueteCarpeta = normalizado.substring(0, ultimaBarra).replace('/', '.');
        if (!paqueteDeclarado.equals(paqueteCarpeta)) {
            ctx.error(programa, "El paquete declarado '" + paqueteDeclarado
                    + "' no coincide con la carpeta del archivo ('" + paqueteCarpeta + "')");
        }
    }

    private void analizarInstruccion(Instruccion inst) {
        if (inst == null) return;
        ctx.getTraza().abrirSeccionEnTraza(inst.getClass().getSimpleName() + " (L" + inst.getLinea() + ")");
        try {
            switch (inst) {
                case DeclaracionVariable dv   -> ValidadorDeclaraciones.validarVariable(dv, evaluador, ctx);
                case DeclaracionArreglo da    -> ValidadorDeclaraciones.validarArreglo(da, evaluador, ctx);
                case Asignacion asig          -> ValidadorDeclaraciones.validarAsignacion(asig, evaluador, ctx);
                case IncrementoDecremento inc -> ValidadorDeclaraciones.validarIncremento(inc, evaluador, ctx);
                case CondicionalSi si         -> validarSi(si);
                case CondicionalSwitch sw     -> validarSwitch(sw);
                case CicloMientras cm         -> validarMientras(cm);
                case CicloHacer ch            -> validarHacer(ch);
                case CicloPara cp             -> validarPara(cp);
                case ControlCiclo cc          -> validarControlCiclo(cc);
                case Retorno ret              -> validarRetorno(ret);
                case LlamadaSuper sup         -> ValidadorPOO.validarLlamadaSuper(sup, evaluador, ctx);
                case Impresion imp            -> imp.getExpresiones().forEach(this::evaluar);
                case Lectura lec              -> evaluar(lec.getDestino());
                case InstruccionExpresion ie  -> evaluar(ie.getExpresion());
                case DeclaracionEstructura de -> ValidadorDeclaraciones.validarEstructura(de, evaluador, ctx);
                case DeclaracionClase dc      -> validarClase(dc);
                case Funcion fn               -> validarFuncion(fn);
                case Bloque b                 -> validarBloque(b);
                default -> { }
            }
        } finally {
            ctx.getTraza().cerrarSeccionEnTraza();
        }
    }

    private void validarSi(CondicionalSi si) {
        validarCondicionBooleana(si.getCondicion(), "si");
        validarBloque(si.getEntonces());
        for (CondicionalSi rama : si.getSinoSi()) {
            validarCondicionBooleana(rama.getCondicion(), "sino si");
            validarBloque(rama.getEntonces());
        }
        validarBloque(si.getSino());
    }

    private void validarSwitch(CondicionalSwitch sw) {
        Tipo tipoExpr = evaluar(sw.getExpresion());
        ctx.enSwitch(() -> ctx.enAmbito(sw, () -> {
            for (CasoSwitch caso : sw.getCasos()) {
                Tipo tipoCaso = evaluar(caso.getValor());
                if (tipoExpr != null && tipoCaso != null && !sonAsignables(tipoExpr, tipoCaso, ctx.getJerarquia())) {
                    ctx.error(caso, "Caso incompatible en switch: esperado " + tipoExpr + ", obtenido " + tipoCaso);
                }
                ctx.enAmbito(caso, () -> analizarLista(caso.getInstrucciones()));
            }
            validarBloque(sw.getDefecto());
        }));
    }

    private void validarMientras(CicloMientras cm) {
        validarCondicionBooleana(cm.getCondicion(), cm.getEtiqueta());
        ctx.enCiclo(() -> validarBloque(cm.getAmbito()));
    }

    private void validarHacer(CicloHacer ch) {
        ctx.enCiclo(() -> validarBloque(ch.getAmbito()));
        validarCondicionBooleana(ch.getCondicion(), ch.getEtiqueta());
    }

    private void validarPara(CicloPara cp) {
        ctx.enCiclo(() -> ctx.enAmbito(cp, () -> {
            analizarInstruccion(cp.getInicio());
            if (cp.getCondicion() != null) {
                validarCondicionBooleana(cp.getCondicion(), cp.getEtiqueta());
            }
            analizarInstruccion(cp.getPaso());
            analizarInstruccionesDe(cp.getAmbito());
        }));
    }

    private void validarControlCiclo(ControlCiclo cc) {
        if ("ROMPER".equals(cc.getTipo()) && !ctx.puedeRomper()) {
            ctx.error(cc, "Sentencia de ruptura (interrumpe/break) fuera de un ciclo o switch");
        } else if ("CONTINUAR".equals(cc.getTipo()) && !ctx.enCiclo()) {
            ctx.error(cc, "Sentencia de continuación (perge/continue) fuera de un ciclo");
        }
    }

    private void validarRetorno(Retorno ret) {
        Tipo esperado = ctx.getTipoRetornoEsperado();
        if (esperado == null) {
            ctx.error(ret, "Sentencia de retorno fuera de una función o método");
            return;
        }
        if (ret.getValor() == null) {
            if (!esperado.equals(VACIO)) {
                ctx.error(ret, "La función debe retornar un valor de tipo " + esperado);
            }
            return;
        }
        Tipo tipoRet = evaluar(ret.getValor());
        if (esperado.equals(VACIO)) {
            ctx.error(ret, "Una función de tipo VACIO no puede retornar un valor");
        } else if (tipoRet != null && !sonAsignables(esperado, tipoRet, ctx.getJerarquia())) {
            ctx.error(ret, "Tipo de retorno incompatible: se esperaba " + esperado + " y se obtuvo " + tipoRet);
        }
    }

    private void validarClase(DeclaracionClase dc) {
        boolean herenciaValida = ValidadorPOO.validarHerencia(dc, ctx);
        if (herenciaValida) {
            ValidadorPOO.validarConstructoresHerencia(dc, ctx);
        }
        ctx.enClase(dc.getNombre(), () -> ctx.enAmbito(dc, () -> {
            analizarLista(dc.getAtributos());
            for (Constructor cons : dc.getConstructores()) {
                ctx.enSubrutina(VACIO, true, () -> ctx.enAmbito(cons, () -> analizarInstruccionesDe(cons.getAmbito())));
            }
            for (Funcion metodo : dc.getMetodos()) {
                ValidadorPOO.validarOverride(metodo, dc, herenciaValida, ctx);
                validarFuncion(metodo);
            }
        }));
    }

    private void validarFuncion(Funcion fn) {
        Tipo retorno = Tipo.desdeTexto(fn.getTipoRetorno());
        Tipo tipoEsperado = (retorno != null) ? retorno : VACIO;
        ctx.enSubrutina(tipoEsperado, false, () -> ctx.enAmbito(fn, () -> {
            analizarInstruccionesDe(fn.getAmbito());
            if (!VACIO.equals(tipoEsperado) && !garantizaRetorno(fn.getAmbito())) {
                Instruccion nodoError = buscarRamaSinRetorno(fn.getAmbito(), fn);
                ctx.error(nodoError, "La función o método '" + fn.getNombre()
                        + "' debe retornar un valor de tipo " + tipoEsperado + " en todos los caminos de ejecución");
            }
        }));
    }

    private Instruccion buscarRamaSinRetorno(Bloque bloque, Instruccion porDefecto) {
        if (bloque == null || bloque.getInstrucciones().isEmpty()) return porDefecto;
        Instruccion ultima = bloque.getInstrucciones().getLast();
        if (ultima instanceof CondicionalSi si && si.getSino() != null) {
            if (!garantizaRetorno(si.getEntonces())) {
                return buscarRamaSinRetorno(si.getEntonces(), si);
            }
            for (CondicionalSi rama : si.getSinoSi()) {
                if (!garantizaRetorno(rama.getEntonces())) {
                    return buscarRamaSinRetorno(rama.getEntonces(), rama);
                }
            }
            if (!garantizaRetorno(si.getSino())) {
                return buscarRamaSinRetorno(si.getSino(), si.getSino());
            }
        }
        return porDefecto;
    }

    private boolean garantizaRetorno(Instruccion inst) {
        if (inst == null) return false;
        if (inst instanceof Retorno) return true;
        if (inst instanceof Bloque b) {
            for (Instruccion sub : b.getInstrucciones()) {
                if (garantizaRetorno(sub)) return true;
            }
            return false;
        }
        if (inst instanceof CondicionalSi si) {
            if (si.getSino() == null) return false;
            if (!garantizaRetorno(si.getEntonces())) return false;
            for (CondicionalSi rama : si.getSinoSi()) {
                if (!garantizaRetorno(rama.getEntonces())) return false;
            }
            return garantizaRetorno(si.getSino());
        }
        if (inst instanceof CondicionalSwitch sw) {
            if (sw.getDefecto() == null || !garantizaRetorno(sw.getDefecto())) return false;
            boolean siguienteRetorna = true;
            List<CasoSwitch> casos = sw.getCasos();
            for (int i = casos.size() - 1; i >= 0; i--) {
                List<Instruccion> insts = casos.get(i).getInstrucciones();
                boolean retornaCaso = false;
                boolean tieneBreak = false;
                for (Instruccion sub : insts) {
                    if (garantizaRetorno(sub)) { retornaCaso = true; break; }
                    if (sub instanceof ControlCiclo cc && "ROMPER".equals(cc.getTipo())) { tieneBreak = true; break; }
                }
                if (!retornaCaso && (tieneBreak || !siguienteRetorna)) return false;
                siguienteRetorna = true;
            }
            return true;
        }
        return false;
    }

    private void validarCondicionBooleana(Expresion condicion, String estructura) {
        Tipo tipo = evaluar(condicion);
        if (tipo != null && !esBooleano(tipo)) {
            ctx.error(condicion, "La condición de '" + estructura + "' debe ser BOOLEANO, se obtuvo " + tipo);
        }
    }

    private void validarBloque(Bloque bloque) {
        if (bloque != null) {
            ctx.enAmbito(bloque, () -> analizarLista(bloque.getInstrucciones()));
        }
    }

    private void analizarInstruccionesDe(Bloque bloque) {
        if (bloque != null) {
            analizarLista(bloque.getInstrucciones());
        }
    }

    private void analizarLista(List<Instruccion> instrucciones) {
        if (instrucciones == null) return;
        boolean flujoTerminado = false;
        boolean inalcanzableReportado = false;
        for (Instruccion inst : instrucciones) {
            if (flujoTerminado && !inalcanzableReportado && inst != null) {
                ctx.error(inst, "Código inalcanzable después de sentencia de retorno o salto");
                inalcanzableReportado = true;
            }
            analizarInstruccion(inst);
            if (terminaFlujo(inst)) {
                flujoTerminado = true;
            }
        }
    }

    private boolean terminaFlujo(Instruccion inst) {
        if (inst instanceof Retorno) return true;
        if (inst instanceof ControlCiclo cc) {
            return ("ROMPER".equals(cc.getTipo()) && ctx.puedeRomper())
                    || ("CONTINUAR".equals(cc.getTipo()) && ctx.enCiclo());
        }
        return garantizaRetorno(inst);
    }

    private Tipo evaluar(Expresion expr) {
        return evaluador.evaluar(expr);
    }
}
