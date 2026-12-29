grammar y;

tokens { INDENT, DEDENT }

programa: seccionEstructuras? seccionFunciones? EOF;

seccionEstructuras: SEC_ESTRUCTURAS NUEVA_LINEA declaracionEstructura* ;

declaracionEstructura: ESTRUCTURA ID DOS_PUNTOS bloqueCampos;

bloqueCampos: NUEVA_LINEA INDENT campoEstructura+ DEDENT;

campoEstructura: tipo ID (CORCHETE_IZQ expresion CORCHETE_DER)* PUNTO_Y_COMA? NUEVA_LINEA;

seccionFunciones: SEC_FUNCIONES NUEVA_LINEA declaracionFuncion*;

declaracionFuncion: DEFINIR? ID PAR_IZQ parametros? PAR_DER (FLECHA tipo)? DOS_PUNTOS bloque;

parametros: parametro (COMA parametro)*;

parametro: tipo ID                               # ParamNormal
         | CORCHETE_IZQ CORCHETE_DER tipo ID     # ParamArreglo
         | LLAVE_IZQ LLAVE_DER tipo ID           # ParamEstructura
         ;

declaracionVariable: tipo ID (ASIGNACION valorInicial)? PUNTO_Y_COMA? NUEVA_LINEA;

declaracionArreglo: tipo ID (CORCHETE_IZQ expresion CORCHETE_DER)+ (ASIGNACION valorInicial)? PUNTO_Y_COMA? NUEVA_LINEA;

tipo:
    TIPO_ENTERO             #TipoEntero
    | TIPO_FLOTANTE         #TipoFlotante
    | TIPO_CARACTER         #TipoCaracter
    | TIPO_BOOL             #TipoBool
    | TIPO_CADENA           #TipoCadena
    | ID                    #TipoEstructura
    ;

valorInicial: expresion     # ValorExpresion
            | listaValores  # ValorLista
            ;

listaValores: LLAVE_IZQ (elementoLista (COMA elementoLista)*)? LLAVE_DER;

elementoLista: expresion    # ElementoExpresion
             | listaValores # ElementoAnidado
             ;

bloque: NUEVA_LINEA INDENT instruccion+ DEDENT;

instruccion: declaracionEstructura                      #InstDeclaracionEstructura
            | declaracionVariable                       #InstDeclaracionVariable
            | declaracionArreglo                        #InstDeclaracionArreglo
            | asignacion PUNTO_Y_COMA? NUEVA_LINEA      #InstAsignacion
            | impresion                                 #InstImpresion
            | lectura                                   #InstLectura
            | condicionalSi                             #InstCondicionalSi
            | condicionalElegir                         #InstCondicionalElegir
            | cicloMientras                             #InstCicloMientras
            | cicloHacer                                #InstCicloHacer
            | cicloPara                                 #InstCicloPara
            | controlCiclo                              #InstControlCiclo
            | retorno                                   #InstRetorno
            | incrementoDecremento PUNTO_Y_COMA? NUEVA_LINEA #InstIncrementoDecremento
            | acceso PUNTO_Y_COMA? NUEVA_LINEA          #InstAcceso
            ;

asignacion: acceso ASIGNACION valorInicial;

impresion: IMPRIMIR PAR_IZQ (expresion (COMA expresion)*)? PAR_DER PUNTO_Y_COMA? NUEVA_LINEA;

lectura: LEER PAR_IZQ PAR_DER PUNTO_Y_COMA? NUEVA_LINEA;

condicionalSi: SI PAR_IZQ expresion PAR_DER ENTONCES bloque
               (SINO PAR_IZQ expresion PAR_DER ENTONCES bloque)*
               (CONTRARIO bloque)?;

condicionalElegir: ELEGIR PAR_IZQ expresion PAR_DER
                   ( LLAVE_IZQ NUEVA_LINEA? INDENT? casoElegir* siempreElegir? DEDENT? LLAVE_DER NUEVA_LINEA?
                   | DOS_PUNTOS NUEVA_LINEA INDENT casoElegir* siempreElegir? DEDENT
                   );

casoElegir: CASO expresion DOS_PUNTOS (bloque | instruccion*);

siempreElegir: SIEMPRE DOS_PUNTOS (bloque | instruccion*);

cicloMientras: MIENTRAS PAR_IZQ expresion PAR_DER HACER bloque;

cicloHacer: HACER DOS_PUNTOS bloque MIENTRAS PAR_IZQ expresion PAR_DER NUEVA_LINEA;

cicloPara: PARA PAR_IZQ paraInicio PUNTO_Y_COMA expresion PUNTO_Y_COMA paraPaso PAR_DER DOS_PUNTOS bloque;

paraInicio: tipo ID (ASIGNACION valorInicial)?  # ParaInicioDeclaracion
          | asignacion                          # ParaInicioAsignacion
          ;

paraPaso: asignacion                            # ParaPasoAsignacion
        | incrementoDecremento                  # ParaPasoIncremento
        ;

incrementoDecremento: acceso op=(INCREMENTO | DECREMENTO);

controlCiclo: ROMPER PUNTO_Y_COMA? NUEVA_LINEA      # ControlRomper
            | CONTINUAR PUNTO_Y_COMA? NUEVA_LINEA   # ControlContinuar
            ;

retorno: RETORNAR expresion? PUNTO_Y_COMA? NUEVA_LINEA;

acceso: ID operacionAcceso*;

operacionAcceso: PUNTO ID                              # AccesoAtributo
               | CORCHETE_IZQ expresion CORCHETE_DER   # AccesoIndice
               | PAR_IZQ argumentos? PAR_DER           # AccesoLlamada
               ;

argumentos: expresion (COMA expresion)*;

expresion
    : PAR_IZQ expresion PAR_DER                                                    # ExprParentesis
    | op=(NEGACION | MENOS) expresion                                              # ExprUnaria
    | expresion op=(POR | ENTRE | MODULO) expresion                                # ExprMultiplicativa
    | expresion op=(MAS | MENOS) expresion                                         # ExprAditiva
    | expresion op=(MENOR_QUE | MAYOR_QUE | MENOR_IGUAL | MAYOR_IGUAL) expresion   # ExprRelacional
    | expresion op=(IGUAL_IGUAL | DIFERENTE) expresion                             # ExprIgualdad
    | expresion Y_LOGICO expresion                                                 # ExprConjuncion
    | expresion O_LOGICO expresion                                                 # ExprDisyuncion
    | LEER PAR_IZQ PAR_DER                                                         # ExprLeer
    | acceso                                                                       # ExprAcceso
    | literal                                                                      # ExprLiteral
    ;

literal : LIT_ENTERO         # LitEntero
        | LIT_DECIMAL        # LitDecimal
        | LIT_CADENA         # LitCadena
        | LIT_CARACTER       # LitCaracter
        | LIT_VERDADERO      # LitVerdadero
        | LIT_FALSO          # LitFalso
        ;


SEC_ESTRUCTURAS: '%estructuras';
SEC_FUNCIONES: '%funciones';

ESTRUCTURA : 'estructura';
SI          : 'si';
ENTONCES    : 'entonces';
SINO        : 'sino';
CONTRARIO   : 'contrario';
ELEGIR      : 'elegir';
CASO        : 'caso';
SIEMPRE     : 'siempre';
MIENTRAS    : 'mientras';
HACER       : 'hacer';
PARA        : 'para';
ROMPER      : 'romper';
CONTINUAR   : 'continuar';
RETORNAR    : 'retornar';
IMPRIMIR    : 'imprimir';
LEER        : 'leer';
DEFINIR     : 'definir';

TIPO_ENTERO     : 'entero';
TIPO_FLOTANTE   : 'flotante';
TIPO_CARACTER   : 'caracter';
TIPO_BOOL       : 'bool';
TIPO_CADENA     : 'cadena';

LIT_VERDADERO   : 'verdadero';
LIT_FALSO       : 'falso';

INCREMENTO      : '++';
DECREMENTO      : '--';
FLECHA          : '->';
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
MODULO          : '%';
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

NUEVA_LINEA
    : ('\r'? '\n' [ \t]*)+
    ;

ESPACIOS
    : [ \t]+ -> skip
    ;