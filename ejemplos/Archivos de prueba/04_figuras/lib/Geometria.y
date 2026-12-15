// Geometria.y
// Calculos sobre arreglos de areas y raiz cuadrada aproximada (lenguaje Y?)

%funciones

// Metodo de Newton con 30 iteraciones
definir raizAprox(flotante n) -> flotante:
    si(n < 0.0001) entonces
        retornar 0.0
    flotante x = n
    para(entero i = 0; i < 30; i++):
        x = (x + n / x) / 2.0
    retornar x

definir hipotenusa(flotante a, flotante b) -> flotante:
    retornar raizAprox(a * a + b * b)

definir promedioAreas([] flotante datos, entero n) -> flotante:
    flotante suma = 0.0
    para(entero i = 0; i < n; i++):
        suma = suma + datos[i]
    retornar suma / n

definir maximoArreglo([] flotante datos, entero n) -> flotante:
    flotante m = datos[0]
    para(entero i = 1; i < n; i++):
        si(datos[i] > m) entonces
            m = datos[i]
    retornar m

definir contarMayores([] flotante datos, entero n, flotante umbral) -> entero:
    entero cuenta = 0
    para(entero i = 0; i < n; i++):
        si(datos[i] > umbral) entonces
            cuenta++
    retornar cuenta

definir clasificarTamano(flotante area) -> cadena:
    si(area > 20.0) entonces
        retornar "Grande"
    sino (area > 11.0) entonces
        retornar "Mediana"
    contrario
        retornar "Pequena"
