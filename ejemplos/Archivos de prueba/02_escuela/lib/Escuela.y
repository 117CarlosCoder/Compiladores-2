// Escuela.y
// Reporte academico (lenguaje Y?)

%estructuras
estructura Reporte:
    entero aprobados
    entero reprobados
    flotante sumaPromedios

%funciones

definir clasificar(flotante promedio) -> cadena:
    si(promedio > 89.9) entonces
        retornar "A"
    sino (promedio > 79.9) entonces
        retornar "B"
    sino (promedio > 60.9) entonces
        retornar "C"
    contrario
        retornar "F"

definir registrarResultado({} Reporte r, bool aprobo, flotante promedio):
    si(aprobo == verdadero) entonces
        r.aprobados++
    contrario
        r.reprobados++
    r.sumaPromedios = r.sumaPromedios + promedio

definir imprimirReporte({} Reporte r):
    entero total = r.aprobados + r.reprobados
    imprimir("===== REPORTE FINAL =====")
    imprimir("Aprobados: " + r.aprobados)
    imprimir("Reprobados: " + r.reprobados)
    si(total == 0) entonces
        imprimir("Sin estudiantes evaluados")
    contrario
        imprimir("Promedio general: " + r.sumaPromedios / total)
