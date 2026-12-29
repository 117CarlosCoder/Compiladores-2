// Libreria de calculos hidraulicos (sin seccion %estructuras)
%funciones

// Recursividad doble: evalua manejo de stack y temporales en C3D
definir flujoCascada(entero nivel) -> entero:
    si(nivel <= 1) entonces
        retornar 1
    sino (nivel == 2) entonces
        entero pasoFaltante = 2
    contrario
        retornar flujoCascada(nivel - 1) + flujoCascada(nivel - 2)

// Evalua factor con elegir, operadores logicos, negacion e imprimir
definir calcularFactorHidraulico(entero modo, bool compuertaAbierta) -> entero:
    entero factor = 1
    elegir(modo):
        caso 1:
            factor = 2
            romper
        caso 2:
            factor = 4
            romper
        caso 3:
            factor = 6
            romper
        siempre:
            factor = 1
            romper
    si(compuertaAbierta == verdadero && !(modo == 0)) entonces
        factor++
    sino (compuertaAbierta == falso || modo == 0) entonces
        factor--
    contrario
        factor = factor + 0
    imprimir("Calculo hidraulico completado")
    retornar factor

definir calcularFactorHidraulico(entero modo, bool compuertaAbierta) -> entero:
    retornar 0

// Matriz 2D no cuadrada (2x3) y ciclos para, mientras, hacer-mientras
definir analizarTurbulencia(entero escala) -> entero:
    entero grilla[2][3]
    grilla[0][0] = 1 * escala
    grilla[0][1] = 2 * escala
    grilla[0][2] = 3 * escala
    grilla[1][0] = 4 * escala
    grilla[1][1] = 5 * escala
    grilla[1][2] = 6 * escala

    entero sumaPares = 0
    para(entero i = 0; i < 2; i++):
        para(entero j = 0; j < 3; j++):
            entero celda = grilla[i][j]
            si(celda % 2 != 0) entonces
                continuar
            sumaPares = sumaPares + celda
    sumaPares = sumaPares + j

    entero paso = 0
    mientras(paso < 4) hacer
        paso++
        si(paso == 2) entonces
            continuar
        sumaPares = sumaPares + paso

    entero pulso = 0
    hacer:
        pulso++
        si(pulso == 3) entonces
            romper
    mientras(pulso < 6)

    continuar
    retornar sumaPares + pulso
