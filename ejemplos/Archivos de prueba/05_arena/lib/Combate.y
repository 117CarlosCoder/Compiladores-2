// Combate.y
// Estadisticas y puntaje de la arena (lenguaje Y?)

%estructuras
estructura Estadisticas:
    entero rondas
    entero invalidas
    entero acciones[3]

%funciones

definir registrarAccion({} Estadisticas e, entero heroe, bool valida):
    e.acciones[heroe] = e.acciones[heroe] + 1
    si(valida == falso) entonces
        e.invalidas++

definir calcularPuntaje(entero rondas, entero heroesVivos, entero derrotados, bool rendido) -> entero:
    si(rendido == verdadero) entonces
        retornar 0
    entero p = 1000 - rondas * 50 + heroesVivos * 100 + derrotados * 200
    si(p < 0) entonces
        p = 0
    retornar p

definir rango(entero puntaje) -> cadena:
    entero nivel = puntaje / 500
    cadena r = "Recluta"
    elegir(nivel) :
        caso 0:
            r = "Recluta"
            romper
        caso 1:
            r = "Soldado"
            romper
        caso 2:
            r = "Capitan"
            romper
        siempre:
            r = "Leyenda de la Resistencia"
            romper
    retornar r

definir imprimirEstadisticas({} Estadisticas e):
    imprimir("===== ESTADISTICAS =====")
    imprimir("Rondas jugadas: " + e.rondas)
    imprimir("Acciones invalidas: " + e.invalidas)
    para(entero i = 0; i < 3; i++):
        imprimir("Acciones del heroe " + i + ": " + e.acciones[i])
