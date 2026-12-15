package com.compiladores.ast;

import com.compiladores.ast.instrucciones.Programa;
import lombok.Getter;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Getter
public class ProyectoAST extends NodoAST {

    private final String archivoPrincipal;
    private final Programa principal;
    private final Map<String, Programa> modulos;

    public ProyectoAST(String archivoPrincipal, Programa principal, Map<String, Programa> modulos) {
        super(principal != null ? principal.getLinea() : 1, principal != null ? principal.getColumna() : 0);
        this.archivoPrincipal = archivoPrincipal;
        this.principal = principal;
        this.modulos = modulos != null ? Collections.unmodifiableMap(new LinkedHashMap<>(modulos)) : Collections.emptyMap();
    }
}
