##
    Proyecto 2 - Prueba 1 (sencilla): Zoologico
    Herencia simple, @Override y polimorfismo con tipo explicito
##
import animales.Animal.z;
import animales.Perro.z;
import animales.Gato.z;
import animales.Vaca.z;
import animales.Pato.z;
import animales.Cerdo.z;

VARIABILES>
esto perro : novus Perro("Firulais") : Animal ;
esto gato : novus Gato("Garfield") : Animal ;
esto vaca : novus Vaca("Lola") : Animal ;
esto pato : novus Pato("Donald") : Animal ;
esto cerdo : novus Cerdo("Porky") : Animal ;
esto generico : novus Animal() : Animal ;
esto fantasma : null : Animal ;
series zoo[5] : Animal;

MAIOR>
>> "=== ZOOLOGICO ZETARIANO ===" ;
zoo[0] = perro;
zoo[1] = gato;
zoo[2] = vaca;
zoo[3] = pato;
zoo[4] = cerdo;

per (esto i : numerus 0; i < 5; i++) {
    zoo[i].presentarse();
    zoo[i].hacerSonido();
}

>> "Animal generico:" ;
generico.hacerSonido();

si (fantasma == null) {
    >> "Hay un animal fantasma? No, es null" ;
} aliter {
    fantasma.hacerSonido();
} finis;

fantasma = novus Perro("Scooby");
si (fantasma == null) {
    >> "Sigue siendo null" ;
} aliter {
    fantasma.hacerSonido();
} finis;
FINIS;
