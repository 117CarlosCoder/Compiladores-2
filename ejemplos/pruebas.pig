VARIABLES>

esto d : Punto;
esto a : numerus 15;
esto b : numerus 5;
esto suma : numerus 0;
esto mensaje : textum "El resultado de la operacion es: ";
esto activo : booleanus verum;
series valores[3] : numerus {10, 20, 30};


MAIOR>
>> "=== PROYECTO 01: CALCULOS BASICOS ===";
esto factor : numerus 2;
suma = a + b * factor;
>> mensaje;
>> suma;

si (suma > 20) {
    esto aviso : textum "La suma supera el limite de 20";
    >> aviso;
} aliter {
    esto avisoMenor : textum "La suma es menor o igual a 20";
    >> avisoMenor;
}
finis;

dum (a > 10) {
    esto paso : numerus 2;
    >> a;
    a = a - paso;
}
finis;

per (esto i : numerus 0; i < 3; i++) {
    esto doble : numerus valores[i] * 2;
    >> doble;
}
finis;

valores[0] = suma;
>> valores[0];
FINIS;
