##
    Proyecto 2 - Prueba 4 (media): Figuras geometricas
    Polimorfismo con arreglo de Figura, 3 niveles de herencia,
    metodos de la superclase que llaman a metodos sobreescritos
    y funciones matematicas en Y?
##
import figuras.Figura.z;
import figuras.Circulo.z;
import figuras.Rectangulo.z;
import figuras.Triangulo.z;
import figuras.Cuadrado.z;
import lib.Geometria.y;

VARIABILES>
esto f0 : novus Circulo(2.0) : Figura ;
esto f1 : novus Rectangulo(5.0, 2.0) : Figura ;
esto f2 : novus Triangulo(6.0, 4.0, 5.0, 5.0) : Figura ;
esto f3 : novus Cuadrado(5.0) : Figura ;
esto f4 : novus Circulo(1.0) : Figura ;
series figuras[5] : Figura;
series areas[5] : decimalis {0.0, 0.0, 0.0, 0.0, 0.0};
esto mayor : decimalis 0.0;
esto indiceMax : numerus 0;

MAIOR>
>> "=== FIGURAS GEOMETRICAS ===" ;
figuras[0] = f0;
figuras[1] = f1;
figuras[2] = f2;
figuras[3] = f3;
figuras[4] = f4;

>> "--- Descripciones ---" ;
per (esto i : numerus 0; i < 5; i++) {
    figuras[i].describir();
    areas[i] = figuras[i].area();
}

>> "--- Estadisticas (funciones Y?) ---" ;
>> "Promedio de areas: " >> promedioAreas(areas, 5) ;
>> "Area maxima: " >> maximoArreglo(areas, 5) ;
>> "Figuras con area mayor a 11: " >> contarMayores(areas, 5, 11.0) ;

>> "--- Clasificacion por tamano ---" ;
per (esto i : numerus 0; i < 5; i++) {
    >> i >> ". " >> figuras[i].getNombre() >> " -> " >> clasificarTamano(areas[i]) ;
}

>> "--- La figura mas grande ---" ;
mayor = areas[0];
indiceMax = 0;
per (esto i : numerus 1; i < 5; i++) {
    si (areas[i] > mayor) {
        mayor = areas[i];
        indiceMax = i;
    } finis;
}
>> "Indice " >> indiceMax >> ": " >> figuras[indiceMax].getNombre() >> " con area " >> mayor ;

>> "--- Recorrido con perge e interrumpe ---" ;
per (esto j : numerus 0; j < 5; j++) {
    si (areas[j] < 5.0) {
        perge;
    } finis;
    >> j >> ": " >> figuras[j].getNombre() >> " area " >> areas[j] ;
    si (areas[j] > 20.0) {
        >> "Primera figura grande encontrada, se detiene el recorrido" ;
        interrumpe;
    } finis;
}

>> "--- Raiz cuadrada aproximada ---" ;
>> "Hipotenusa de 3 y 4: " >> hipotenusa(3.0, 4.0) ;
>> "Hipotenusa de 5 y 12: " >> hipotenusa(5.0, 12.0) ;
FINIS;
