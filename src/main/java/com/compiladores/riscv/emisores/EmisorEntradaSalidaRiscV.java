package com.compiladores.riscv.emisores;

import com.compiladores.cuartetas.modelo.Cuarteta;
import com.compiladores.cuartetas.modelo.Operando;
import com.compiladores.riscv.base.ContextoRiscV;
import com.compiladores.riscv.base.MarcoRiscV;
import com.compiladores.riscv.base.MemoriaRiscV;
import com.compiladores.riscv.funciones.FuncionesCadenasRiscV;
import com.compiladores.semantico.tipos.Tipo;
import com.compiladores.semantico.tipos.TipoBase;

public final class EmisorEntradaSalidaRiscV {

    private final ContextoRiscV ctx;
    private final MemoriaRiscV mem;

    public EmisorEntradaSalidaRiscV(ContextoRiscV ctx) {
        this.ctx = ctx;
        this.mem = ctx.getMemoria();
    }

    public void emitirPrint(Cuarteta c, boolean conSalto, MarcoRiscV marco) {
        Operando op = c.arg1();
        if (op != null && !esCadenaVaciaLiteral(op)) {
            emitirValorPrint(op, marco);
        }
        if (conSalto) {
            ctx.emitir("li a0, 10");
            ctx.emitir("li a7, 11");
            ctx.emitir("ecall");
        }
    }

    private void emitirValorPrint(Operando op, MarcoRiscV marco) {
        Tipo tipo = op.getTipo();
        TipoBase base = (tipo != null && tipo.getDimensiones() == 0) ? tipo.getBase() : TipoBase.ENTERO;
        switch (base) {
            case DECIMAL -> {
                mem.cargarFlotante(op, marco, "fa0");
                ctx.emitir("li a7, 2");
                ctx.emitir("ecall");
            }
            case CARACTER -> {
                mem.cargarEntero(op, marco, "a0");
                ctx.emitir("li a7, 11");
                ctx.emitir("ecall");
            }
            case BOOLEANO -> {
                mem.cargarEntero(op, marco, "a0");
                ctx.llamarFuncionInterna(FuncionesCadenasRiscV.PRINT_BOOL);
            }
            case CADENA -> {
                mem.cargarEntero(op, marco, "a0");
                ctx.llamarFuncionInterna(FuncionesCadenasRiscV.PRINT_STR);
            }
            case NULO -> {
                ctx.emitir("li a0, 0");
                ctx.llamarFuncionInterna(FuncionesCadenasRiscV.PRINT_STR);
            }
            default -> {
                mem.cargarEntero(op, marco, "a0");
                ctx.emitir("li a7, 1");
                ctx.emitir("ecall");
            }
        }
    }

    public void emitirRead(Cuarteta c, MarcoRiscV marco) {
        Operando dest = c.resultado();
        if (dest == null) {
            ctx.llamarFuncionInterna(FuncionesCadenasRiscV.READ_STR);
            return;
        }
        Tipo tipo = dest.getTipo();
        if (tipo != null && tipo.getDimensiones() == 0) {
            switch (tipo.getBase()) {
                case CADENA -> {
                    ctx.llamarFuncionInterna(FuncionesCadenasRiscV.READ_STR);
                    mem.guardarCrudo(dest, "a0", marco);
                    return;
                }
                case CARACTER -> {
                    ctx.llamarFuncionInterna(FuncionesCadenasRiscV.READ_CHAR);
                    mem.guardarCrudo(dest, "a0", marco);
                    return;
                }
                case DECIMAL -> {
                    ctx.emitir("li a7, 6");
                    ctx.emitir("ecall");
                    mem.guardarOperandoFlotante(dest, "fa0", marco);
                    return;
                }
                default -> {
                }
            }
        }
        ctx.emitir("li a7, 5");
        ctx.emitir("ecall");
        mem.guardarOperandoEntero(dest, "a0", marco);
    }

    private static boolean esCadenaVaciaLiteral(Operando op) {
        return op.getCategoria() == Operando.Categoria.LITERAL
                && op.getTipo() != null
                && op.getTipo().getBase() == TipoBase.CADENA
                && "".equals(String.valueOf(op.getValor()));
    }
}
