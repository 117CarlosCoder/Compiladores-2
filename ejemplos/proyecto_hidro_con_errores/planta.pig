// Importaciones explicitas con extension .z y .y y punto y coma
import componentes.Turbina.z;
import componentes.Medidor.z;
import unidades.Compuerta.z;
import gestion.PlantaControl.z;
import calculos.Hidraulica.y;
import calculos.Registros.y;

VARIABILES>
// Variables de entrada por consola
esto operador : textum "";
esto nivelCascada : numerus 0;
esto modoOperacion : numerus 0;
esto deltaCaudal : numerus 0;
esto bonoCaudal : numerus 0;

// Variables de calculo y salida
esto cascada : numerus 0;
esto factorHid : numerus 0;
esto turbulencia : numerus 0;
esto caudalRefTotal : numerus 0;
esto promedioPresa : decimalis 0.0;
esto indiceEficiencia : decimalis 0.0;
esto caudalRegulado : numerus 0;
esto caudalEstable : numerus 0;
esto caudalPlanta : numerus 0;
esto abiertasCount : numerus 0;
esto presionesPlanta : numerus 0;
esto nivelNorte : numerus 0;
esto seguridadNorte : numerus 0;
esto ciclosDum : numerus 0;
esto ciclosFacere : numerus 0;
esto ciclosFacere : numerus 1;
esto escalaMatriz : numerus 1;
esto sectorLetra : littera 'H';
esto compuertaActiva : bool verum;
esto plantaEstable : bool falsus;
esto nombreCentral : textum "Hidro-Xela";
esto encabezado : textum "";

series caudales[4] : numerus {15, 21, 18, 26};
series canales[2] : textum {"Canal-Este", "Canal-Oeste"};
series respaldo[2] : Compuerta;

esto puntoBase : CoordenadaAgua {12, 8};
esto regPrincipal : RegistroPresa {"Presa-Norte", puntoBase, caudales, 0.0};
esto regSecundario : RegistroPresa {"Presa-Sur", {20, 15}, caudales, 9.5};

esto turb1 : novus Turbina("T-01", 60);
esto turb2 : novus Turbina();
esto med1 : novus Medidor("M-01", 10);
esto med2 : novus Medidor();
esto comp1 : novus Compuerta("Norte", turb1, med1);
esto comp2 : novus Compuerta("Sur", turb2, med2);
esto comp3 : novus Compuerta();
esto planta : novus PlantaControl("Central-Hidro-Xela");

MAIOR>
// Lectura de entradas (5 parametros de prueba)
>> "Ingrese operador:";
operador <<;
>> "Ingrese nivel cascada:";
nivelCascada <<;
>> "Ingrese modo operacion:";
modoOperacion <<;
>> "Ingrese delta caudal:";
deltaCaudal <<;
>> "Ingrese bono caudal:";
bonoCaudal <<;

// Concatenacion con inferencia de tipos (textum + littera + textum)
encabezado = nombreCentral + " [" + sectorLetra + "] - Operador: " + operador;
>> encabezado;
nombreCentral = nombreCentral * 3;

// Escala de matriz derivada de modoOperacion (evita escala 0)
si (modoOperacion > 0) {
    escalaMatriz = modoOperacion;
} aliter {
    escalaMatriz = 1;
}

// Pruebas de funciones en Hidraulica.y
cascada = flujoCascada("cinco");
factorHid = calcularFactorHidraulico(modoOperacion, compuertaActiva);
turbulencia = analizarTurbulencia(escalaMatriz);

// Pruebas de paso por referencia en Registros.y
caudalRefTotal = ajustarCaudales(caudales, bonoCaudal);
promedioPresa = actualizarRegistro(regPrincipal, caudales);

// Inferencia de tipos numerus + decimalis -> decimalis
indiceEficiencia = turbulencia + promedioPresa;

// Operaciones con objetos en el heap (.z) dependientes de las entradas
turb1.ajustarCaudal(deltaCaudal);
caudalRegulado = turb1.aplicarRegulador(modoOperacion);
caudalEstable = turb1.estabilizar(2);
turb2.ajustarCaudal(5, 3);

respaldo[0] = comp1;
respaldo[1] = comp2;

planta.agregarCompuerta(comp1);
planta.agregarCompuerta(comp2);
planta.agregarCompuerta(comp3);
planta.imprimirResumenPlanta();

caudalPlanta = planta.calcularCaudalTotal();
abiertasCount = planta.contarAbiertas();
presionesPlanta = planta.sumarPresionesPlanta();
nivelNorte = respaldo[0].calcularNivelAcumulado();
seguridadNorte = respaldo[0].evaluarSeguridad();

// Condicional compuesto si / aliter (cond) / aliter
si (caudalPlanta >= 180 && abiertasCount >= 2) {
    plantaEstable = verum;
} aliter (caudalPlanta >= 130) {
    plantaEstable = falsus;
} aliter {
    plantaEstable = falsus;
}

// Ciclo per con perge (muestra caudales modificados >= 25)
per (esto i : numerus 0; i < 4; i++) {
    si (caudales[i] < 25) {
        perge;
    }
    >> "Caudal alto[" >> i >> "]: " >> caudales[i];
}
interrumpe;

// Ciclo dum con interrumpe dependiente de nivelCascada
dum (ciclosDum) {
    si (ciclosDum == nivelCascada) {
        interrumpe;
    }
    ciclosDum = ciclosDum + 1;
}

// Ciclo facere ... dum
facere {
    ciclosFacere = ciclosFacere + 1;
} dum (ciclosFacere < 3);

// Salidas deterministas finales
>> "Caudal fuera de rango: " >> caudales[4];
>> "Flujo cascada: " >> cascada;
>> "Factor hidraulico: " >> factorHid;
>> "Turbulencia 2x3: " >> turbulencia;
>> "Caudal total (ref): " >> caudalRefTotal;
>> "Promedio presa (ref): " >> regPrincipal.promedio;
>> "Capacidad presa: " >> regPrincipal.capacidadMax;
>> "Indice eficiencia: " >> indiceEficiencia;
>> "Caudal regulado: " >> caudalRegulado;
>> "Caudal estable: " >> caudalEstable;
>> "Caudal total planta: " >> caudalPlanta;
>> "Compuertas abiertas: " >> abiertasCount;
>> "Presiones planta: " >> presionesPlanta;
>> "Nivel Norte: " >> nivelNorte;
>> "Seguridad Norte: " >> seguridadNorte;
>> "Planta estable: " >> plantaEstable;
>> "Ciclos dum: " >> ciclosDum;
>> "Ciclos facere: " >> ciclosFacere;
>> "Presa secundaria profundidad: " >> regSecundario.punto.profundidad;
>> "Canal 1: " >> canales[1];
FINIS;
