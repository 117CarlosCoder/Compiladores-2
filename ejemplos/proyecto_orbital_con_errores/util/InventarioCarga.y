// Libreria de estructuras anidadas y paso por referencia
%estructuras
estructura Dimension:
    entero ancho
    entero alto
    entero alto

estructura Manifiesto:
    cadena etiqueta
    Dimension dim
    entero pesos[4]
    flotante pesoPromedio

estructura ModuloAux:
    entero codigo
    entero bloques[maximo]

%funciones
// Modifica arreglo por referencia ([] entero)
definir ajustarPesos([] entero pesos, entero incremento) -> entero:
    entero total = 0
    para(entero i = 0; i < 4; i++):
        pesos[i] = pesos[i] + incremento
        total = total + pesos[i]
    retornar total

// Modifica estructura por referencia ({} Manifiesto) y lee arreglo por referencia
definir procesarManifiesto({} Manifiesto man, [] entero pesos) -> flotante:
    ModuloAux aux
    aux.codigo = 101
    aux.bloques[0] = 5
    aux.bloques[1] = 10
    aux.bloques[2] = 15

    entero suma = 0
    para(entero i = 0; i < 4; i++):
        man.pesos[i] = pesos[i]
        suma = suma + pesos[i]

    flotante promedio = suma / 4.0
    si(promedio < 0.0) entonces
        retornar verdadero
    man.pesoPromedio = promedio
    retornar promedio
    promedio = 0.0
