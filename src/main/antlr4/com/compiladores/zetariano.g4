grammar zetariano;

programa: declaracionPaquete? declaracionImport* declaracionClase+ EOF;

declaracionPaquete: PAQUETE ID (PUNTO ID)* PUNTO_Y_COMA;

declaracionImport: IMPORTAR ID (PUNTO (ID | POR))* PUNTO_Y_COMA;

declaracionClase: modificador? CLASE ID (EXTIENDE ID)? LLAVE_IZQ elementoClase* LLAVE_DER ;

modificador: PUBLICO        # ModPublico
           | PRIVADO        # ModPrivado
           | PROTEGIDO      # ModProtegido;

elementoClase: declaracionAtributo      #ElementoAtributo
             | constructor              #ElementoConstructor
             | metodo                   #ElementoMetodo;

declaracionAtributo: modificador? tipo (CORCHETE_IZQ CORCHETE_DER)* ID (ASIGNACION valorInicial)? PUNTO_Y_COMA;

constructor: modificador? ID PAR_IZQ parametros? PAR_DER bloque;

metodo: ARROBA_OVERRIDE? modificador? ARROBA_OVERRIDE? tipoRetorno ID PAR_IZQ parametros? PAR_DER bloque;

tipoRetorno: tipo (CORCHETE_IZQ CORCHETE_DER)* #RetornoTipo
           | VACIO                             #RetornoVacio
           ;

parametros: parametro (COMA parametro)*;

parametro: tipo (CORCHETE_IZQ CORCHETE_DER)* ID;

bloque: LLAVE_IZQ instruccion* LLAVE_DER;

instruccion: bloque                             # InstBloque
           | declaracionVariable                # InstDeclaracionVariable
           | declaracionArreglo                 # InstDeclaracionArreglo
           | asignacion PUNTO_Y_COMA            # InstAsignacion
           | impresion                          # InstImpresion
           | lectura                            # InstLectura
           | condicionalSi                      # InstCondicionalSi
           | condicionalSwitch                  # InstCondicionalSwitch
           | cicloMientras                      # InstCicloMientras
           | cicloHacer                         # InstCicloHacer
           | cicloPara                          # InstCicloPara
           | controlCiclo                       # InstControlCiclo
           | retorno                            # InstRetorno
           | llamadaSuper                       # InstLlamadaSuper
           | incrementoDecremento PUNTO_Y_COMA  # InstIncrementoDecremento
           | accesoEncadenado PUNTO_Y_COMA      # InstAccesoEncadenado
           ;

declaracionVariable: tipo ID (ASIGNACION valorInicial)? PUNTO_Y_COMA;

declaracionArreglo:
	tipo (CORCHETE_IZQ CORCHETE_DER)+ ID (ASIGNACION valorInicial)? PUNTO_Y_COMA;

tipo:
    TIPO_ENTERO             #TipoEntero
    | TIPO_DECIMAL          #TipoDecimal
    | TIPO_CARACTER         #TipoCaracter
    | TIPO_CADENA           #TipoCadena
    | TIPO_BOOL             #TipoBool
    | ID                    #TipoDeclarable
    ;

valorInicial:
	expresion		# ValorExpresion
	| listaValores	# ValorLista;

listaValores:
	LLAVE_IZQ (elementoLista (COMA elementoLista)*)? LLAVE_DER;

elementoLista:
	expresion		# ElementoExpresion
	| listaValores	# ElementoAnidado;

asignacion: accesoEncadenado op=(ASIGNACION | MAS_IGUAL | MENOS_IGUAL | POR_IGUAL) valorInicial;

impresion: (IMPRIMIR | IMPRIMIR_LINEA) PAR_IZQ expresion? PAR_DER PUNTO_Y_COMA;

lectura: LEER_LINEA PAR_IZQ PAR_DER PUNTO_Y_COMA;

condicionalSi: SI PAR_IZQ expresion PAR_DER instruccion (SINO instruccion)?;

condicionalSwitch: SWITCH PAR_IZQ expresion PAR_DER LLAVE_IZQ casoSwitch* defectoSwitch? LLAVE_DER;

casoSwitch: CASO expresion DOS_PUNTOS instruccion*;

defectoSwitch: DEFECTO DOS_PUNTOS instruccion*;

cicloMientras: MIENTRAS PAR_IZQ expresion PAR_DER instruccion;

cicloHacer: HACER bloque MIENTRAS PAR_IZQ expresion PAR_DER PUNTO_Y_COMA;

cicloPara: PARA PAR_IZQ paraIncio? PUNTO_Y_COMA expresion? PUNTO_Y_COMA paraPaso? PAR_DER instruccion;

paraIncio: tipo ID (ASIGNACION valorInicial)?   # ParaInicioDeclaracion
         | asignacion                           # ParaInicioAsignacion;

paraPaso: asignacion                            # ParaPasoAsignacion
        | incrementoDecremento                  # ParaPasoIncremento;

incrementoDecremento: accesoEncadenado op=(INCREMENTO | DECREMENTO);

controlCiclo: ROMPER PUNTO_Y_COMA               # ControlRomper
            | CONTINUAR PUNTO_Y_COMA            # ControlContinuar;

retorno: RETORNAR expresion? PUNTO_Y_COMA;

llamadaSuper: SUPER PAR_IZQ argumentos? PAR_DER PUNTO_Y_COMA;

accesoEncadenado: (ID | SUPER) operacionAcceso*;

operacionAcceso: PUNTO ID                              # AccesoAtributo
                | CORCHETE_IZQ expresion CORCHETE_DER  # AccesoIndice
                | PAR_IZQ argumentos? PAR_DER          # AccesoLlamada;

argumentos: expresion (COMA expresion)*;

expresion
    : PAR_IZQ expresion PAR_DER                                                    # ExprParentesis
    | NUEVO tipo (CORCHETE_IZQ expresion CORCHETE_DER)+                            # ExprNuevoArreglo
    | NUEVO ID PAR_IZQ argumentos? PAR_DER                                         # ExprNuevo
    | LEER_LINEA PAR_IZQ PAR_DER                                                   # ExprLeer
    | op=(NEGACION | MENOS) expresion                                              # ExprUnaria
    | expresion op=(POR | ENTRE | MODULO) expresion                                # ExprMultiplicativa
    | expresion op=(MAS | MENOS) expresion                                         # ExprAditiva
    | expresion op=(MENOR_QUE | MAYOR_QUE | MENOR_IGUAL | MAYOR_IGUAL) expresion   # ExprRelacional
    | expresion op=(IGUAL_IGUAL | DIFERENTE) expresion                             # ExprIgualdad
    | expresion Y_LOGICO expresion                                                 # ExprConjuncion
    | expresion O_LOGICO expresion                                                 # ExprDisyuncion
    | <assoc=right> expresion INTERROGACION expresion DOS_PUNTOS expresion         # ExprTernaria
    | accesoEncadenado                                                             # ExprAccesoEncadenado
    | literal                                                                      # ExprLiteral
    ;


literal : LIT_ENTERO         # LitEntero
        | LIT_DECIMAL        # LitDecimal
        | LIT_CADENA         # LitCadena
        | LIT_CARACTER       # LitCaracter
        | LIT_BOOLEANO       # Lit_Booleano
        | NULO               # LitNulo
        ;

PAQUETE         : 'package';
IMPORTAR        : 'import';
PUBLICO         : 'public';
PRIVADO         : 'private';
PROTEGIDO       : 'protected';
EXTIENDE        : 'extends';
SUPER           : 'super';
ARROBA_OVERRIDE : '@Override';
CLASE           : 'class';
VACIO           : 'void';
NUEVO       : 'new';
NULO        : 'null';
SI          : 'if';
SINO        : 'else';
SWITCH      : 'switch';
MIENTRAS    : 'while';
DEFECTO     : 'default';
HACER       : 'do';
PARA        : 'for';
CASO        : 'case';
ROMPER      : 'break';
CONTINUAR   : 'continue';
RETORNAR    : 'return';

TIPO_ENTERO     : 'int';
TIPO_DECIMAL    : 'double';
TIPO_CARACTER   : 'char';
TIPO_CADENA     : 'String';
TIPO_BOOL       : 'boolean' | 'bool';

LIT_BOOLEANO    : 'true' | 'false';

IMPRIMIR        : 'print';
IMPRIMIR_LINEA  : 'println';
LEER_LINEA      : 'readln';
INCREMENTO      : '++';
DECREMENTO      : '--';
MAS_IGUAL       : '+=';
MENOS_IGUAL     : '-=';
POR_IGUAL       : '*=';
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
INTERROGACION   : '?';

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


ESPACIOS
    : [ \t\r\n]+ -> skip
    ;