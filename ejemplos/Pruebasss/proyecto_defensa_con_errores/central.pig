// Importaciones explicitas con extension .z y .y
import nucleo.Bateria.z;
import modelos.Nodo.z;
import servicios.ControladorRed.z;
import librerias.Matematicas.y;
import librerias.Telemetria.y;

VARIABILES>
esto potencia : numerus 0;
esto factor : numerus 0;
esto puntajeMatriz : numerus 0;
esto sumaLecturas : numerus 0;
esto promedioSector : decimalis 0.0;
esto indiceRiesgo : decimalis 0.0;
esto cargaPostAhorro : numerus 0;
esto cargaEstable : numerus 0;
esto energiaTotal : numerus 0;
esto nodosActivos : numerus 0;
esto historialAlpha : numerus 0;
esto cuenta : numerus 0;
esto pulsos : numerus 0;
esto claveSector : littera 'Z';
esto alertaRoja : bool verum;
esto redEstable : bool falsus;
esto titulo : textum "Central de Defensa";
esto reporteTexto : textum "";

series lecturasRed[4] : numerus {12, 18, 25, 15};
series etiquetas[2] : textum {"Sector-Norte", "Sector-Sur"};
series nodosRespaldo[2] : Nodo;

esto coordBase : Coordenada {10, 25};
esto reportePrincipal : ReporteSector {"Sector-7", coordBase, lecturasRed, 0.0};
esto reporteSecundario : ReporteSector {"Sector-9", {30, 45}, lecturasRed, 12.5};

esto bat1 : novus Bateria("BAT-01", 80);
esto bat2 : novus Bateria();
esto nodo1 : novus Nodo("N-Alpha", bat1);
esto nodo2 : novus Nodo("N-Beta", bat2);
esto nodo3 : novus Nodo();
esto controlador : novus ControladorRed("Red-Zetariana");

MAIOR>
// Concatenacion con inferencia de tipos (textum + littera)
reporteTexto = titulo + " [" + claveSector + "] - Activo";
>> reporteTexto;
titulo = titulo + 5;

// Pruebas de funciones en Matematicas.y (recursividad, elegir, matrices, ciclos)
potencia = potenciaSenal(2,4);
factor = calcularFactor(2, alertaRoja);
puntajeMatriz = evaluarMatriz(1);

// Pruebas de paso por referencia en Telemetria.y
sumaLecturas = normalizarLecturas(lecturasRed, 5);
promedioSector = calibrarReporte(reportePrincipal, lecturasRed);

// Inferencia de tipos numerus + decimalis -> decimalis
indiceRiesgo = puntajeMatriz + promedioSector;

// Operaciones con objetos en el heap (.z)
bat1.recargar(15);
cargaPostAhorro = bat1.aplicarModoAhorro(2);
cargaEstable = bat1.estabilizar(3);
bat2.recargar(10, 5);

nodosRespaldo[0] = nodo1;
nodosRespaldo[1] = nodo2;

controlador.registrarNodo(nodo1);
controlador.registrarNodo(nodo2);
controlador.registrarNodo(nodo3);
controlador.ejecutarDiagnostico();

energiaTotal = controlador.calcularEnergiaTotal();
nodosActivos = controlador.contarNodosActivos();
historialAlpha = nodosRespaldo[0].sumarHistorial();

// Condicional compuesto si / aliter (cond) / aliter
si (verum) {
    redEstable = verum;
} aliter (energiaTotal >= 100) {
    redEstable = falsus;
} aliter {
    redEstable = falsus;
}

// Ciclo per con perge
per (esto i : numerus 0; i < 4; i++) {
    si (lecturasRed[i] < 20) {
        perge;
    }
    >> "Lectura alta[" >> i >> "]: " >> lecturasRed[i];
}

// Ciclo dum con interrumpe
dum (cuenta < 5) {
    si (cuenta == 3) {
        interrumpe;
    }
    cuenta = cuenta + 1;
}

// Ciclo facere ... dum
facere {
    pulsos = pulsos + 1;
} dum (pulsos < 2);

// Impresion final de resultados deterministas
>> "Lectura fuera de rango: " >> lecturasRed[3];
>> "Potencia senal: " >> potencia;
>> "Factor calculo: " >> factor;
>> "Puntaje matriz: " >> puntajeMatriz;
>> "Suma lecturas (ref): " >> sumaLecturas;
>> "Promedio reporte (ref): " >> reportePrincipal.promedio;
>> "Altitud sector: " >> 5;
>> "Indice riesgo: " >> indiceRiesgo;
>> "Carga post ahorro: " >> cargaPostAhorro;
>> "Carga estable: " >> cargaEstable;
>> "Energia total red: " >> energiaTotal;
>> "Nodos activos: " >> nodosActivos;
>> "Historial Alpha: " >> historialAlpha;
>> "Red estable: " >> redEstable;
>> "Cuenta dum: " >> cuenta;
>> "Pulsos facere: " >> pulsos;
>> "Sector secundario latitud: " >> reporteSecundario.ubicacion.latitud;
>> "Etiqueta 0: " >> etiquetas[0];
FINIS;
