// Libreria de calculos orbitales (sin seccion %estructuras)
%funciones

// Recursividad doble: obliga a preservar temporales en el stack
definir calcularSecuencia(entero n) -> entero:
    si(n <= 1) entonces
        retornar 1
    sino (n == 2) entonces
        entero paso = 2
    contrario
        retornar calcularSecuencia(n - 1) + calcularSecuencia(n - 2)

// Evalua multiplicador con elegir, operadores logicos y negacion
definir obtenerMultiplicador(entero fase, bool escudoActivo) -> entero:
    entero mult = 1
    elegir(fase):
        caso 1:
            mult = 2
            romper
        caso 2:
            mult = 3
            romper
        caso 3:
            mult = 5
            romper
        siempre:
            mult = 1
            romper
    si(escudoActivo == verdadero && !(fase == 0)) entonces
        mult++
    sino (escudoActivo == falso || fase == 0) entonces
        mult--
    contrario
        mult = mult + 0
    retornar mult

definir obtenerMultiplicador(entero fase, bool escudoActivo) -> entero:
    retornar 0

// Matriz 2D no cuadrada (2x3) para validar aplanamiento y ciclos variados
definir analizarGrilla(entero factor) -> entero:
    entero grilla[2][3]
    grilla[0][0] = 1 * factor
    grilla[0][1] = 2 * factor
    grilla[0][2] = 3 * factor
    grilla[1][0] = 4 * factor
    grilla[1][1] = 5 * factor
    grilla[1][2] = 6 * factor

    entero sumaPares = 0
    para(entero i = 0; i < 2; i++):
        para(entero j = 0; j < 3; j++):
            entero valor = grilla[i][j]
            si(valor % 2 != 0) entonces
                continuar
            sumaPares = sumaPares + valor
    sumaPares = sumaPares + j

    entero cicloM = 0
    mientras(cicloM < 4) hacer
        cicloM++
        si(cicloM == 3) entonces
            continuar
        sumaPares = sumaPares + cicloM

    entero pulso = 0
    hacer:
        pulso++
        si(pulso == 3) entonces
            romper
    mientras(pulso < 6)

    romper
    retornar sumaPares + pulso
