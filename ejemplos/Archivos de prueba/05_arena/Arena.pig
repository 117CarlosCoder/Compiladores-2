##
    Proyecto 2 - Prueba 5 (compleja): Arena Zetariana
    Juego de combate por turnos entre heroes y cerdos.
    Herencia de hasta 4 niveles, polimorfismo, encapsulamiento,
    objetos nulos, arreglos de objetos y estadisticas en Y?
##
import arena.Personaje.z;
import arena.Guerrero.z;
import arena.Mago.z;
import arena.Arquero.z;
import arena.Monstruo.z;
import arena.CerdoMutante.z;
import arena.CerdoJefe.z;
import arena.Batalla.z;
import lib.Combate.y;

VARIABILES>
esto accion : numerus 0;
esto objetivo : numerus 0;
esto puntaje : numerus 0;
esto rendido : bool falsus;
esto h0 : novus Guerrero("Capitan Esparragos") : Personaje ;
esto h1 : novus Mago("Merlina") : Personaje ;
esto h2 : novus Arquero("Robina") : Personaje ;
esto e0 : novus CerdoMutante("Oinkzilla") : Personaje ;
esto e1 : novus CerdoJefe("Napoleon") : Personaje ;
esto batalla : novus Batalla() : Batalla ;
esto heroe : null : Personaje ;
esto enemigo : null : Personaje ;
series acciones[3] : numerus {0, 0, 0};
esto stats : Estadisticas {0, 0, acciones};

MAIOR>
>> "=== ARENA ZETARIANA ===" ;
batalla.agregarHeroe(h0);
batalla.agregarHeroe(h1);
batalla.agregarHeroe(h2);
batalla.agregarEnemigo(e0);
batalla.agregarEnemigo(e1);
>> "Los heroes enfrentan al imperio porcino!" ;

dum (batalla.terminada() == falsus) {
    stats.rondas = stats.rondas + 1;
    >> "" ;
    >> "--- RONDA " >> stats.rondas >> " ---" ;
    batalla.mostrarEstado();

    // turnos de los heroes
    per (esto i : numerus 0; i < 3; i++) {
        si (batalla.terminada()) {
            interrumpe;
        } finis;

        heroe = batalla.obtenerHeroe(i);
        si (heroe == null) {
            perge;
        } finis;
        si (heroe.estaVivo() == falsus) {
            perge;
        } finis;

        >> "Turno de " >> heroe.getNombre() ;
        >> "Accion (1 = atacar, 2 = habilidad, 0 = rendirse):" ;
        accion <<
        si (accion == 0) {
            batalla.rendirse();
            rendido = verum;
            interrumpe;
        } finis;

        >> "Objetivo (indice del enemigo):" ;
        objetivo <<
        enemigo = batalla.obtenerEnemigo(objetivo);
        si (enemigo == null) {
            >> "Objetivo invalido, pierdes el turno" ;
            registrarAccion(stats, i, falsus);
            perge;
        } finis;

        registrarAccion(stats, i, verum);
        si (accion == 2) {
            heroe.habilidadEspecial(enemigo);
        } aliter {
            heroe.atacar(enemigo);
        } finis;
    }

    // turno de los enemigos
    si (batalla.terminada() == falsus) {
        >> "** Turno del imperio porcino **" ;
        batalla.turnoEnemigos();
    } finis;
} finis;

>> "" ;
>> "=== FIN DE LA BATALLA ===" ;
batalla.mostrarEstado();
si (rendido == verum) {
    >> "Resultado: derrota por rendicion" ;
} aliter (batalla.enemigosVivos() == 0) {
    >> "Resultado: VICTORIA, el imperio porcino ha caido" ;
} aliter {
    >> "Resultado: DERROTA, los heroes han caido" ;
} finis;

puntaje = calcularPuntaje(stats.rondas, batalla.heroesVivos(), batalla.derrotados(), rendido);
>> "Puntaje: " >> puntaje ;
>> "Rango: " >> rango(puntaje) ;
imprimirEstadisticas(stats);
FINIS;
