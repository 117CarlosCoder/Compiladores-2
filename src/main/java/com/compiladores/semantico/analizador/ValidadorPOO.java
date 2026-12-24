package com.compiladores.semantico.analizador;

import com.compiladores.ast.Expresion;
import com.compiladores.ast.Instruccion;
import com.compiladores.ast.NodoAST;
import com.compiladores.ast.instrucciones.*;
import com.compiladores.semantico.constructor.FabricaSimbolos;
import com.compiladores.semantico.tabla.Ambito;
import com.compiladores.semantico.tabla.CategoriaSimbolo;
import com.compiladores.semantico.tabla.Simbolo;
import com.compiladores.semantico.tipos.JerarquiaTipos;
import com.compiladores.semantico.tipos.Tipo;

import java.util.ArrayList;
import java.util.List;

import static com.compiladores.semantico.analizador.VerificadorTipos.esCompuesto;
import static com.compiladores.semantico.analizador.VerificadorTipos.sonAsignables;

public final class ValidadorPOO {

    private ValidadorPOO() {
    }

    public static boolean validarHerencia(DeclaracionClase dc, ContextoSemantico ctx) {
        String padre = dc.getNombrePadre();
        if (padre == null || padre.isBlank()) return false;

        JerarquiaTipos jerarquia = ctx.getJerarquia();
        if (jerarquia.obtenerAmbito(padre) == null) {
            ctx.error(dc, "Clase padre no declarada: '" + padre + "'");
            return false;
        }
        if (dc.getNombre().equals(padre) || jerarquia.esSubclaseDe(padre, dc.getNombre())) {
            ctx.error(dc, "Ciclo de herencia detectado en la clase '" + dc.getNombre() + "'");
            return false;
        }
        return true;
    }

    public static void validarConstructoresHerencia(DeclaracionClase dc, ContextoSemantico ctx) {
        String padre = dc.getNombrePadre();
        Ambito ambPadre = ctx.getJerarquia().obtenerAmbito(padre);
        if (ambPadre == null) return;

        boolean padreTieneVacio = tieneConstructorVacio(ambPadre, padre);

        if (dc.getConstructores().isEmpty()) {
            if (!padreTieneVacio) {
                ctx.error(dc, "La clase '" + dc.getNombre() + "' debe declarar un constructor con 'super(...)' porque '"
                        + padre + "' no tiene constructor sin argumentos");
            }
            return;
        }

        for (Constructor cons : dc.getConstructores()) {
            List<LlamadaSuper> llamadas = new ArrayList<>();
            recolectarLlamadasSuper(cons.getAmbito(), llamadas);

            if (llamadas.isEmpty()) {
                if (!padreTieneVacio) {
                    ctx.error(cons, "El constructor de '" + dc.getNombre() + "' debe invocar 'super(...)' porque '"
                            + padre + "' no tiene constructor sin argumentos");
                }
                continue;
            }

            List<Instruccion> insts = cons.getAmbito() != null ? cons.getAmbito().getInstrucciones() : List.of();
            LlamadaSuper primera = llamadas.getFirst();
            if (insts.isEmpty() || insts.getFirst() != primera) {
                ctx.error(primera, "La llamada 'super(...)' debe ser la primera instrucción del constructor");
            }
            for (int i = 1; i < llamadas.size(); i++) {
                ctx.error(llamadas.get(i), "Solo se permite una llamada a 'super(...)' por constructor");
            }
        }
    }

    public static void validarOverride(Funcion metodo, DeclaracionClase dc, boolean herenciaValida, ContextoSemantico ctx) {
        String padre = dc.getNombrePadre();
        if (padre == null || padre.isBlank()) {
            if (metodo.isOverride()) {
                ctx.error(metodo, "@Override inválido: la clase '" + dc.getNombre() + "' no extiende ninguna superclase");
            }
            return;
        }
        if (!herenciaValida) return;

        List<Tipo> tiposParams = FabricaSimbolos.extraerTipos(metodo.getParametros());
        Tipo retornoHijo = Tipo.desdeTexto(metodo.getTipoRetorno());

        Simbolo metodoPadre = ctx.getJerarquia().buscarMetodos(padre, metodo.getNombre()).stream()
                .filter(s -> esAccesibleParaSubclase(s, dc.getNombre(), ctx.getJerarquia()))
                .filter(s -> s.getTiposParametros().equals(tiposParams))
                .findFirst()
                .orElse(null);

        if (metodoPadre == null) {
            if (metodo.isOverride()) {
                ctx.error(metodo, "@Override inválido: no existe un método compatible '" + metodo.getNombre()
                        + "' en la superclase '" + padre + "'");
            }
            return;
        }

        if (!metodo.isOverride()) {
            ctx.error(metodo, "El método '" + metodo.getNombre() + "' sobrescribe un método de '" + padre + "' y debe llevar @Override");
        }
        if (!retornoCompatible(metodoPadre.getTipo(), retornoHijo, ctx.getJerarquia())) {
            ctx.error(metodo, "@Override inválido: tipo de retorno " + retornoHijo
                    + " incompatible con " + metodoPadre.getTipo() + " en '" + padre + "'");
        }
        if (nivelVisibilidad(metodo.getVisibilidad()) < nivelVisibilidad(metodoPadre.getVisibilidad())) {
            ctx.error(metodo, "@Override inválido en '" + metodo.getNombre()
                    + "': no se puede reducir la visibilidad de " + normalizarVisibilidad(metodoPadre.getVisibilidad())
                    + " a " + normalizarVisibilidad(metodo.getVisibilidad()));
        }
    }

    public static void validarLlamadaSuper(LlamadaSuper sup, EvaluadorExpresiones eval, ContextoSemantico ctx) {
        if (!ctx.isEnConstructor()) {
            ctx.error(sup, "La llamada 'super(...)' solo es válida dentro de un constructor");
            return;
        }
        String claseActual = ctx.getClaseActual();
        String padre = (claseActual != null) ? ctx.getJerarquia().obtenerPadre(claseActual) : null;
        if (padre == null) {
            ctx.error(sup, "'super(...)' inválido: la clase '" + claseActual + "' no tiene superclase");
            return;
        }

        List<Tipo> tiposArgs = new ArrayList<>();
        for (Expresion arg : sup.getArgumentos()) {
            tiposArgs.add(eval.evaluar(arg));
        }

        Ambito ambPadre = ctx.getJerarquia().obtenerAmbito(padre);
        if (ambPadre == null) return;

        List<Simbolo> constructores = ambPadre.buscarPorNombreEnActual(padre).stream()
                .filter(s -> s.getCategoria() == CategoriaSimbolo.CONSTRUCTOR)
                .toList();

        if (constructores.isEmpty()) {
            if (!tiposArgs.isEmpty()) {
                ctx.error(sup, "La superclase '" + padre + "' no tiene constructor con " + tiposArgs.size() + " argumento(s)");
            }
            return;
        }

        if (tiposArgs.contains(null)) return;

        Simbolo elegido = constructores.stream()
                .filter(c -> c.getTiposParametros().equals(tiposArgs))
                .findFirst()
                .orElseGet(() -> constructores.stream()
                        .filter(c -> coincideFirma(c.getTiposParametros(), tiposArgs, ctx.getJerarquia()))
                        .findFirst()
                        .orElse(null));
        if (elegido == null) {
            ctx.error(sup, "Ningún constructor de la superclase '" + padre + "' coincide con los argumentos " + tiposArgs);
        } else {
            ctx.getTabla().asociarSimbolo(sup, elegido);
        }
    }

    public static void validarVisibilidad(Simbolo simbolo, NodoAST nodo, ContextoSemantico ctx) {
        if (simbolo == null || simbolo.getCategoria() == CategoriaSimbolo.CAMPO) return;

        String claseActual = ctx.getClaseActual();
        String claseDuena = extraerClaseDuena(simbolo.getAmbito());
        if (claseDuena == null || claseDuena.equals(claseActual)) return;

        String vis = normalizarVisibilidad(simbolo.getVisibilidad());
        if ("public".equals(vis)) return;

        if ("protected".equals(vis)) {
            if (claseActual != null && (ctx.getJerarquia().esSubclaseDe(claseActual, claseDuena)
                    || ctx.getJerarquia().mismoPaquete(claseActual, claseDuena))) {
                return;
            }
            ctx.error(nodo, "Acceso denegado: '" + simbolo.getNombre() + "' es protected en '" + claseDuena + "'");
            return;
        }

        if ("default".equals(vis)) {
            if (claseActual != null && ctx.getJerarquia().mismoPaquete(claseActual, claseDuena)) {
                return;
            }
            ctx.error(nodo, "Acceso denegado: '" + simbolo.getNombre() + "' es default (package-private) en '" + claseDuena + "'");
            return;
        }

        ctx.error(nodo, "Acceso denegado: '" + simbolo.getNombre() + "' es private en '" + claseDuena + "'");
    }

    private static boolean esAccesibleParaSubclase(Simbolo simbolo, String claseHija, JerarquiaTipos jerarquia) {
        String vis = normalizarVisibilidad(simbolo.getVisibilidad());
        if ("public".equals(vis) || "protected".equals(vis)) return true;
        if ("default".equals(vis)) {
            String claseDuena = extraerClaseDuena(simbolo.getAmbito());
            return jerarquia.mismoPaquete(claseHija, claseDuena);
        }
        return false;
    }

    private static boolean tieneConstructorVacio(Ambito ambPadre, String padre) {
        List<Simbolo> constructores = ambPadre.buscarPorNombreEnActual(padre).stream()
                .filter(s -> s.getCategoria() == CategoriaSimbolo.CONSTRUCTOR)
                .toList();
        return constructores.isEmpty() || constructores.stream().anyMatch(c -> c.getTiposParametros().isEmpty());
    }

    private static void recolectarLlamadasSuper(Instruccion inst, List<LlamadaSuper> destino) {
        if (inst == null) return;
        switch (inst) {
            case LlamadaSuper sup -> destino.add(sup);
            case Bloque b -> {
                for (Instruccion hija : b.getInstrucciones()) recolectarLlamadasSuper(hija, destino);
            }
            case CondicionalSi si -> {
                recolectarLlamadasSuper(si.getEntonces(), destino);
                for (CondicionalSi rama : si.getSinoSi()) recolectarLlamadasSuper(rama.getEntonces(), destino);
                recolectarLlamadasSuper(si.getSino(), destino);
            }
            case CondicionalSwitch sw -> {
                for (CasoSwitch c : sw.getCasos()) {
                    for (Instruccion hija : c.getInstrucciones()) recolectarLlamadasSuper(hija, destino);
                }
                recolectarLlamadasSuper(sw.getDefecto(), destino);
            }
            case CicloMientras cm -> recolectarLlamadasSuper(cm.getAmbito(), destino);
            case CicloHacer ch -> recolectarLlamadasSuper(ch.getAmbito(), destino);
            case CicloPara cp -> recolectarLlamadasSuper(cp.getAmbito(), destino);
            default -> { }
        }
    }

    private static boolean retornoCompatible(Tipo padre, Tipo hijo, JerarquiaTipos jerarquia) {
        if (padre == null || hijo == null) return true;
        if (padre.equals(hijo)) return true;
        return esCompuesto(padre) && esCompuesto(hijo)
                && jerarquia.esSubclaseDe(hijo.getNombreTipo(), padre.getNombreTipo());
    }

    private static int nivelVisibilidad(String vis) {
        return switch (normalizarVisibilidad(vis)) {
            case "public" -> 2;
            case "protected" -> 1;
            default -> 0;
        };
    }

    private static String extraerClaseDuena(String ambito) {
        if (ambito != null && ambito.startsWith("class:")) {
            return ambito.substring("class:".length());
        }
        return null;
    }

    private static String normalizarVisibilidad(String vis) {
        if (vis == null || vis.isBlank()) return "default";
        return switch (vis.toLowerCase()) {
            case "public", "publico" -> "public";
            case "protected", "protegido" -> "protected";
            case "private", "privado" -> "private";
            default -> "default";
        };
    }

    private static boolean coincideFirma(List<Tipo> params, List<Tipo> args, JerarquiaTipos jerarquia) {
        if (params.size() != args.size()) return false;
        for (int i = 0; i < params.size(); i++) {
            if (!sonAsignables(params.get(i), args.get(i), jerarquia)) return false;
        }
        return true;
    }
}
