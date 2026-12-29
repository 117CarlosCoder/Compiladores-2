// Libreria matematica pura (sin seccion %estructuras)
%funciones

// Funcion recursiva: calcula base elevado a exponente
definir potenciaSenal(entero base, entero exponente) -> entero:
    si(exponente <= 0) entonces
        retornar 1
    contrario
        entero temporal = base * potenciaSenal(base, exponente - 1)

// Evalua factor usando elegir, operadores logicos y negacion
definir calcularFactor(entero modo, bool alertaActiva) -> entero:
    entero factor = 1
    elegir(modo):
        caso 1:
            factor = 2
            romper
        caso 2:
            factor = 4
            romper
        siempre:
            factor = 1
            romper
    si(alertaActiva == verdadero && !(modo == 0)) entonces
        factor++
    retornar factor

definir calcularFactor(entero modo, bool alertaActiva) -> entero:
    retornar 0

// Usa matriz 2D, ciclos para, mientras y hacer-mientras con continuar y romper
definir evaluarMatriz(entero escala) -> entero:
    entero matriz[2][2]
    matriz[0][0] = 2 * escala
    matriz[0][1] = 3 * escala
    matriz[1][0] = 4 * escala
    matriz[1][1] = 5 * escala

    entero suma = 0
    para(entero i = 0; i < 2; i++):
        para(entero j = 0; j < 2; j++):
            entero celda = matriz[i][j]
            si(celda % 2 != 0) entonces
                continuar
            suma = suma + celda
    suma = suma + i

    entero ajuste = 0
    mientras(ajuste < 3) hacer
        ajuste++
        si(ajuste == 2) entonces
            continuar
        suma = suma + ajuste

    entero intentos = 0
    hacer:
        intentos++
        si(intentos == 2) entonces
            romper
    mientras(intentos < 5)

    continuar
    retornar suma + intentos
