// Libreria de estructuras anidadas y paso por referencia
%estructuras
estructura CoordenadaAgua:
    entero altura
    entero profundidad
    entero altura

estructura RegistroPresa:
    cadena nombrePresa
    CoordenadaAgua punto
    entero caudales[4]
    flotante promedio

estructura BitacoraAux:
    entero id
    entero marcas[capacidad]

%funciones
// Modifica arreglo por referencia ([] entero)
definir ajustarCaudales([] entero datos, entero bono) -> entero:
	entero total = 0
    para(entero i = 0; i < 4; i++):
        datos[i] = datos[i] + bono
        total = total + datos[i]
    retornar total

// Modifica estructura por referencia ({} RegistroPresa)
definir actualizarRegistro({} RegistroPresa reg, [] entero datos) -> flotante:
    BitacoraAux aux
    aux.id = 7
    aux.marcas[0] = 2
    aux.marcas[1] = 4
    aux.marcas[2] = 6

    entero suma = 0
    para(entero i = 0; i < 4; i++):
        reg.caudales[i] = datos[i]
        suma = suma + datos[i]

    flotante prom = suma / 4.0
    si(prom < 0.0) entonces
        retornar falso
    reg.promedio = prom
    retornar prom
    prom = 0.0
