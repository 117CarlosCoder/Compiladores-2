##
    Proyecto 2 - Prueba 2 (media): Escuela
    Interaccion entre personas, encapsulamiento, herencia de 3 niveles,
    "this" como argumento y arreglos polimorficos
##
import personas.Persona.z;
import personas.Estudiante.z;
import personas.Profesor.z;
import personas.Director.z;
import lib.Escuela.y;

VARIABILES>
esto ana : novus Estudiante("Ana", 17, "2026001") : Estudiante ;
esto beto : novus Estudiante("Beto", 19, "2026002") : Estudiante ;
esto carla : novus Estudiante("Carla", 18, "2026003") : Estudiante ;
esto mario : novus Profesor("Mario", 40, "Compiladores") : Profesor ;
esto zeta : novus Director("Zeta", 55, "Direccion") : Director ;
esto invitado : novus Persona("Invitado", 30) : Persona ;
series gente[6] : Persona;
series grupo[3] : Estudiante;
esto reporte : Reporte {0, 0, 0.0};
esto promedio : decimalis 0.0;

MAIOR>
>> "=== ESCUELA ZETARIANA ===" ;
gente[0] = ana;
gente[1] = beto;
gente[2] = carla;
gente[3] = mario;
gente[4] = zeta;
gente[5] = invitado;
grupo[0] = ana;
grupo[1] = beto;
grupo[2] = carla;

>> "--- Presentaciones (polimorfismo) ---" ;
per (esto i : numerus 0; i < 6; i++) {
    gente[i].presentarse();
}

>> "--- Saludos ---" ;
ana.saludar(mario);
mario.saludar(beto);
zeta.saludar(carla);
zeta.saludar(mario);
>> "Visitas recibidas por Mario: " >> mario.getVisitas() ;
>> "Visitas recibidas por Ana: " >> ana.getVisitas() ;

>> "--- Validaciones ---" ;
beto.setEdad(-5);
>> "Edad de Beto tras setEdad(-5): " >> beto.getEdad() ;
si (ana.esMayor()) {
    >> "Ana es mayor de edad" ;
} aliter {
    >> "Ana es menor de edad" ;
} finis;
si (carla.esMayor()) {
    >> "Carla es mayor de edad" ;
} aliter {
    >> "Carla es menor de edad" ;
} finis;

>> "--- Evaluaciones ---" ;
mario.evaluar(ana, 90);
mario.evaluar(ana, 80);
mario.evaluar(ana, 100);
mario.evaluar(beto, 50);
mario.evaluar(beto, 60);
mario.evaluar(carla, 70);
mario.evaluar(carla, 61);
mario.evaluar(carla, 64);

>> "--- Reporte ---" ;
per (esto i : numerus 0; i < 3; i++) {
    promedio = grupo[i].promedio();
    >> grupo[i].getNombre() >> ": " >> promedio >> " -> " >> clasificar(promedio) ;
    registrarResultado(reporte, grupo[i].aprobado(), promedio);
}
imprimirReporte(reporte);
FINIS;
