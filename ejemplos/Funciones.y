%estructuras
estructura Direccion:
    cadena calle
    entero numero

estructura Persona:
    cadena nombre
    entero edad
    Direccion domicilio
    entero calificaciones[3]

%funciones
definir calcularPoder(entero fuerza) -> entero:
    entero bono = 10
    entero resultado = fuerza * 2 + bono
    si (resultado > 20) entonces
        entero extra = 5
        resultado = resultado + extra
    retornar resultado

definir sumarArreglo([] entero datos, entero tamano) -> entero:
    entero total = 0
    para (entero i = 0; i < tamano; i++):
        entero actual = datos[i]
        total = total + actual
    retornar total

definir actualizarEdad({} Persona p, entero nuevaEdad):
    p.edad = nuevaEdad
