// Libreria de estructuras anidadas y paso por referencia
%estructuras
estructura Coordenada:
    entero latitud
    entero longitud

estructura ReporteSector:
    cadena sector
    Coordenada ubicacion
    entero lecturas[4]
    flotante promedio

estructura Diagnostico:
    entero id
    entero canales[limite]
    entero id

%funciones
// Modifica arreglo por referencia ([] entero)
definir normalizarLecturas([] entero datos, entero bono) -> entero:
    entero suma = 0
    para(entero i = 0; i < 4; i++):
        datos[i] = datos[i] + bono
        suma = suma + datos[i]
    retornar suma

// Modifica estructura por referencia ({} ReporteSector)
definir calibrarReporte({} ReporteSector rep, [] entero datos) -> flotante:
    Diagnostico aux
    aux.id = 1
    aux.canales[0] = 10
    aux.canales[1] = 20
    aux.canales[2] = 30

    entero total = 0
    para(entero i = 0; i < 4; i++):
        rep.lecturas[i] = datos[i]
        total = total + datos[i]

    flotante promedio = total / 4.0
    si(promedio < 0.0) entonces
        retornar "error_promedio"
    rep.promedio = promedio
    retornar promedio
    promedio = 0.0
