// Importaciones explicitas con extension .z y .y
import equipo.Motor.z;
import equipo.Sensor.z;
import naves.Capsula.z;
import control.CentroVuelo.z;
import util.CalculosOrbitales.y;
import util.InventarioCarga.y;

VARIABILES>
esto secuencia : numerus 0;
esto multiplicador : numerus 0;
esto valorGrilla : numerus 0;
esto pesoTotal : numerus 0;
esto promedioCarga : decimalis 0.0;
esto indiceEstabilidad : decimalis 0.0;
esto empujeCrucero : numerus 0;
esto empujeFrio : numerus 0;
esto empujeFlota : numerus 0;
esto enOrbitaCount : numerus 0;
esto sensoresFlota : numerus 0;
esto reservaOrion : numerus 0;
esto diagOrion : numerus 0;
esto combustible : numerus 0;
esto impulsos : numerus 0;
esto impulsos : numerus 1;
esto codigoClase : littera 'K';
esto escudoActivo : bool verum;
esto misionLista : bool falsus;
esto codigoMision : textum "Kepler-9";
esto encabezado : textum "";

series pesosCarga[4] : numerus {14, 22, 18, 26};
series zonas[2] : textum {"Orbita-Baja", "Orbita-Alta"};
series flotaRespaldo[2] : Capsula;

esto dimBase : Dimension {4, 6};
esto manifiestoPrincipal : Manifiesto {"Modulo-A", dimBase, pesosCarga, 0.0};
esto manifiestoSecundario : Manifiesto {"Modulo-B", {2, 5}, pesosCarga, 10.5};

esto mot1 : novus Motor("M-01", 85);
esto mot2 : novus Motor();
esto sen1 : novus Sensor("S-01", 10);
esto sen2 : novus Sensor();
esto cap1 : novus Capsula("Orion", mot1, sen1);
esto cap2 : novus Capsula("Vega", mot2, sen2);
esto cap3 : novus Capsula();
esto centro : novus CentroVuelo("Estacion-Kepler-9");

MAIOR>
// Concatenacion con inferencia de tipos (textum + littera)
encabezado = codigoMision + " [" + codigoClase + "] - Despegue";
>> encabezado;
codigoMision = codigoMision / 2;

// Pruebas de funciones en CalculosOrbitales.y (recursividad doble, elegir, matriz 2x3)
secuencia = calcularSecuencia("seis");
multiplicador = obtenerMultiplicador(3, escudoActivo);
valorGrilla = analizarGrilla(2);

// Pruebas de paso por referencia en InventarioCarga.y
pesoTotal = ajustarPesos(pesosCarga, 4);
promedioCarga = procesarManifiesto(manifiestoPrincipal, pesosCarga);

// Inferencia de tipos numerus + decimalis -> decimalis
indiceEstabilidad = valorGrilla + promedioCarga;

// Operaciones con objetos en el heap (.z)
mot1.ajustarPotencia(20);
empujeCrucero = mot1.aplicarModoCrucero(2);
empujeFrio = mot1.enfriar(2);
mot2.ajustarPotencia(5, 3);

flotaRespaldo[0] = cap1;
flotaRespaldo[1] = cap2;

centro.registrarCapsula(cap1);
centro.registrarCapsula(cap2);
centro.registrarCapsula(cap3);
centro.reportarFlota();

empujeFlota = centro.calcularEmpujeTotal();
enOrbitaCount = centro.contarEnOrbita();
sensoresFlota = centro.sumarSensoresFlota();
reservaOrion = flotaRespaldo[0].calcularReservaTotal();
diagOrion = flotaRespaldo[0].verificarDiagnostico();

// Condicional compuesto si / aliter (cond) / aliter
si (empujeFlota >= 200 && enOrbitaCount >= 2) {
    misionLista = verum;
} aliter (empujeFlota >= 150) {
    misionLista = falsus;
} aliter {
    misionLista = falsus;
}

// Ciclo per con perge
per (esto i : numerus 0; i < 4; i++) {
    si (pesosCarga[i] < 24) {
        perge;
    }
    >> "Carga pesada[" >> i >> "]: " >> pesosCarga[i];
}
perge;

// Ciclo dum con interrumpe
dum (combustible) {
    si (combustible == 4) {
        interrumpe;
    }
    combustible = combustible + 1;
}

// Ciclo facere ... dum
facere {
    impulsos = impulsos + 1;
} dum (impulsos < 3);

// Impresion final de resultados deterministas
>> "Peso fuera de rango: " >> pesosCarga[4];
>> "Secuencia recursiva: " >> secuencia;
>> "Multiplicador: " >> multiplicador;
>> "Valor grilla 2x3: " >> valorGrilla;
>> "Peso total (ref): " >> pesoTotal;
>> "Promedio manifiesto (ref): " >> manifiestoPrincipal.pesoPromedio;
>> "Destino manifiesto: " >> manifiestoPrincipal.destino;
>> "Indice estabilidad: " >> indiceEstabilidad;
>> "Empuje crucero: " >> empujeCrucero;
>> "Empuje enfriado: " >> empujeFrio;
>> "Empuje total flota: " >> empujeFlota;
>> "Capsulas en orbita: " >> enOrbitaCount;
>> "Sensores flota: " >> sensoresFlota;
>> "Reserva Orion: " >> reservaOrion;
>> "Diagnostico Orion: " >> diagOrion;
>> "Mision lista: " >> misionLista;
>> "Combustible dum: " >> combustible;
>> "Impulsos facere: " >> impulsos;
>> "Dim secundario alto: " >> manifiestoSecundario.dim.alto;
>> "Zona 1: " >> zonas[1];
FINIS;
