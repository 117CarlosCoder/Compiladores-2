grammar piglatin;

programa: importacion* seccionVariables? seccionMaior EOF;

importacion: IMPORT ruta PUNTO_Y_COMA;

ruta: ID (PUNTO ID)+;

seccionVariables: SEC_VARIABLES (declaracionVariable | declaracionArreglo)* ;

seccionMaior: SEC_MAIOR instruccion* FIN_PROGRAMA PUNTO_Y_COMA;

bloque: LLAVE_IZQ instruccion* LLAVE_DER;

instruccion: declaracionVariable                # InstDeclaracionVariable
           | declaracionArreglo                 # InstDeclaracionArreglo
           | asignacion PUNTO_Y_COMA            # InstAsignacion
           | impresion                          # InstImpresion
           | lectura                            # InstLectura
           | condicionalSi                      # InstCondicionalSi
           | cicloMientras                      # InstCicloMientras
           | cicloHacer                         # InstCicloHacer
           | cicloPara                          # InstCicloPara
           | controlCiclo                       # InstControlCiclo
           | accesoEncadenado PUNTO_Y_COMA      # InstAccesoEncadenado
           | incrementoDecremento PUNTO_Y_COMA? # InstIncrementoDecremento
           ;

declaracionVariable: ESTO ID DOS_PUNTOS tipo valorInicial? PUNTO_Y_COMA                                       # DeclVarNormal
                    | ESTO ID DOS_PUNTOS NUEVO ID PAR_IZQ argumentos? PAR_DER (DOS_PUNTOS tipo)? PUNTO_Y_COMA # DeclVarNuevo
                    | ESTO ID DOS_PUNTOS NULO DOS_PUNTOS tipo PUNTO_Y_COMA                                   # DeclVarNulo
                    ;

declaracionArreglo:
	ARREGLO ID (CORCHETE_IZQ expresion CORCHETE_DER)+ DOS_PUNTOS tipo listaValores? PUNTO_Y_COMA;

tipo:
    TIPO_ENTERO             #TipoEntero
    | TIPO_FLOTANTE         #TipoFlotante
    | TIPO_CARACTER         #TipoCaracter
    | TIPO_CADENA           #TipoCadena
    | TIPO_BOOL             #TipoBool
    | ID                    #TipoDeclarable
    ;

valorInicial:
	expresion		# ValorExpresion
	| listaValores	# ValorLista;

listaValores:
	LLAVE_IZQ elementoLista (COMA elementoLista)* LLAVE_DER;

elementoLista:
	expresion		# ElementoExpresion
	| listaValores	# ElementoAnidado;

asignacion: accesoEncadenado ASIGNACION valorInicial;

impresion: IMPRIMIR expresion (IMPRIMIR expresion)* PUNTO_Y_COMA;

lectura: ID? LEER PUNTO_Y_COMA?;

condicionalSi: SI PAR_IZQ expresion PAR_DER bloque ramaSinoSi* ramaSino? (FIN_BLOQUE PUNTO_Y_COMA)?;

ramaSinoSi: SINO PAR_IZQ expresion PAR_DER bloque;

ramaSino: SINO bloque;

cicloMientras: MIENTRAS PAR_IZQ expresion PAR_DER bloque (FIN_BLOQUE PUNTO_Y_COMA)?;

cicloHacer: HACER bloque MIENTRAS PAR_IZQ expresion PAR_DER PUNTO_Y_COMA;

cicloPara: PARA PAR_IZQ paraIncio PUNTO_Y_COMA expresion PUNTO_Y_COMA paraPaso PAR_DER bloque (FIN_BLOQUE PUNTO_Y_COMA)?;

paraIncio: ESTO ID DOS_PUNTOS tipo expresion    # ParaInicioDeclaracion
         | asignacion                           # ParaInicioAsignacion;

paraPaso: asignacion                            # ParaPasoAsignacion
        | incrementoDecremento                  # ParaPasoIncremento;

incrementoDecremento: accesoEncadenado op=(INCREMENTO | DECREMENTO);

controlCiclo: ROMPER PUNTO_Y_COMA?              # ControlRomper
            | CONTINUAR PUNTO_Y_COMA?           # ControlContinuar;

accesoEncadenado: ID operacionAcceso*;

operacionAcceso:PUNTO ID                              # AccesoAtributo
                | CORCHETE_IZQ expresion CORCHETE_DER # AccesoIndice
                | PAR_IZQ argumentos? PAR_DER         # AccesoLlamada;

argumentos: expresion (COMA expresion)*;

expresion
    : PAR_IZQ expresion PAR_DER                                                    # ExprParentesis
    | NUEVO ID PAR_IZQ argumentos? PAR_DER		                                   # ExprNuevo
    | op=(NEGACION | MENOS) expresion                                              # ExprUnaria
    | expresion op=(POR | ENTRE) expresion                                         # ExprMultiplicativa
    | expresion op=(MAS | MENOS) expresion                                         # ExprAditiva
    | expresion op=(MENOR_QUE | MAYOR_QUE | MENOR_IGUAL | MAYOR_IGUAL) expresion   # ExprRelacional
    | expresion op=(IGUAL_IGUAL | DIFERENTE) expresion                             # ExprIgualdad
    | expresion Y_LOGICO expresion                                                 # ExprConjuncion
    | expresion O_LOGICO expresion                                                 # ExprDisyuncion
    | accesoEncadenado                                                             # ExprAccesoEncadenado
    | literal                                                                      # ExprLiteral
    ;


literal : LIT_ENTERO         # LitEntero
        | LIT_DECIMAL        # LitDecimal
        | LIT_CADENA         # LitCadena
        | LIT_CARACTER       # LitCaracter
        | LIT_BOOLEANO       # LitBooleano
        | NULO               # LitNulo
        ;

SEC_VARIABLES   : 'VARIABILES>' | 'VARIABLES>';
SEC_MAIOR       : 'MAIOR>';

NUEVO       : 'novus';
IMPORT      : 'import';
ESTO        : 'esto';
ARREGLO     : 'series';
SI          : 'si';
SINO        : 'aliter';
MIENTRAS    : 'dum';
HACER       : 'facere';
PARA        : 'per';
NULO        : 'null';
ROMPER      : 'interrumpe' | 'interrumpir';
CONTINUAR   : 'perge';
FIN_PROGRAMA: 'FINIS';
FIN_BLOQUE  : 'finis';

TIPO_ENTERO     : 'numerus';
TIPO_FLOTANTE   : 'decimalis';
TIPO_CARACTER   : 'littera';
TIPO_CADENA     : 'textum';
TIPO_BOOL       : 'booleanus' | 'bool';

LIT_BOOLEANO    : 'verum' | 'falsus';

IMPRIMIR        : '>>';
LEER            : '<<';
INCREMENTO      : '++';
DECREMENTO      : '--';
IGUAL_IGUAL     : '==';
DIFERENTE       : '!=';
MENOR_IGUAL     : '<=';
MAYOR_IGUAL     : '>=';
Y_LOGICO        : '&&';
O_LOGICO        : '||';
NEGACION        : '!';
ASIGNACION      : '=';
MAS             : '+';
MENOS           : '-';
POR             : '*';
ENTRE           : '/';
MENOR_QUE       : '<';
MAYOR_QUE       : '>';

PAR_IZQ         : '(';
PAR_DER         : ')';
LLAVE_IZQ       : '{';
LLAVE_DER       : '}';
CORCHETE_IZQ    : '[';
CORCHETE_DER    : ']';
PUNTO_Y_COMA    : ';';
COMA            : ',';
PUNTO           : '.';
DOS_PUNTOS      : ':';

LIT_DECIMAL
    : [0-9]+ '.' [0-9]+
    ;

LIT_ENTERO
    : [0-9]+
    ;

LIT_CADENA
    : ('"' | '\u201C' | '\u201D') (~["\u201C\u201D\r\n\\] | '\\' .)* ('"' | '\u201C' | '\u201D')
    ;

LIT_CARACTER
    : '\'' (~['\r\n\\] | '\\' .) '\''
    ;

ID
    : [a-zA-Z_][a-zA-Z0-9_]*
    ;

COMENTARIO_LINEA
    : '//' ~[\r\n]* -> channel(HIDDEN)
    ;

COMENTARIO_BLOQUE
    : '/*' .*? '*/' -> channel(HIDDEN)
    ;

COMENTARIO_NUMERAL
    : '##' .*? '##' -> channel(HIDDEN)
    ;


ESPACIOS
    : [ \t\r\n]+ -> skip
    ;