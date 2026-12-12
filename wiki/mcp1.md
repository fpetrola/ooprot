Especificación y prompt de construcción del MCP para desarrollo orientado a objetos

Resumen ejecutivo
El MCP propuesto guía a una LLM para que cree y modifique software mediante operaciones de diseño y refactoring, en vez de permitirle escribir código libremente en las partes gobernadas del sistema. Su conocimiento combina bibliografía de diseño OO, reglas estáticas sobre AST y tipos, ejemplos validados por expertos y convenciones explícitas del proyecto. El MCP puede detectar y bloquear patrones definidos por esas reglas, pero ninguna métrica ni catálogo demuestra por sí solo que un diseño sea "buen OOP". La escuela de diseño elegida, los ejemplos de referencia y las excepciones deben quedar documentados y validados por personas.

Propósito
El MCP es un canal controlado para que una LLM contribuya a un sistema de software sin poder modificar libremente todas sus clases y métodos. En lugar de recibir una instrucción como «escribí la funcionalidad», la LLM consulta el modelo, propone movimientos de diseño y refactoring, y aporta las decisiones que requieren juicio contextual. El MCP valida esas propuestas, ejecuta transformaciones seguras y devuelve diagnósticos accionables.
El objetivo no es maximizar la cantidad de clases, eliminar todos los if ni prohibir palabras clave de forma indiscriminada. El objetivo operativo es favorecer un diseño en que: las responsabilidades estén asignadas a objetos que puedan cumplirlas. Los objetos colaboren mediante mensajes dirigidos a receptores conocidos. Los conceptos y valores del dominio tengan representaciones apropiadas cuando aporten significado o comportamiento. El código se concentre reglas de negocio en procedimientos que manipulan datos ajenos. Las decisiones de diseño puedan revisarse, probarse y rastrearse. El MCP no debe presentar sus reglas como leyes universales de OOP. Son decisiones de diseño configurables que expresan una escuela y un contexto de proyecto determinados.

2. Modelo operativo y División de responsabilidades
   La LLM aporta contexto, propone nombres, responsabilidades, elige entre alternativas de diseño y escribe los ejemplos de comportamiento. El MCP aporta análisis y transformaciones reproducibles: interpreta el código, resuelve tipos, valida reglas configuradas, aplica cambios sobre el AST, ejecuta pruebas y registra los resultados.
   Responsabilidad LLM
   Comprender el requerimiento y proponer un modelo. Propone conceptos, responsabilidades y colaboraciones. Solicita supuestos explícitos y registra la propuesta. Elegir dónde asignar una responsabilidad. Propone receptor y justificación. Comprueba evidencias estructurales; marca la propuesta para revisión si no puede verificarla. Crear o modificar código. Propone cuerpos dentro del lenguaje permitido. Construye o transforma AST; valida el resultado completo. Refactorizar. Selecciona el movimiento y sus parámetros. Comprueba precondiciones, preservación de referencias y postcondiciones. Determinar si el modelo es semánticamente adecuado. Aporta hipótesis revisables. Aplica reglas definidas y puede solicitar evaluación humana.
   La separación no es absoluta: la LLM puede participar en un análisis semántico auxiliar, pero ese análisis no debe confundirse con una prueba determinista. Una evaluación generada por otro modelo puede servir como señal de revisión; no debe declarar una garantía formal de calidad.
   El protocolo como interfaz de trabajo
   El MCP debe exponer consultas, operaciones de modelado, movimientos de refactoring y validación. No debe ofrecer escritura arbitraria en los directorios gobernados. Una operación típica incluye: El agente consulta el modelo o los hallazgos disponibles. Propone una operación estructurada con argumentos tipados y una justificación breve. El MCP valida el esquema, las precondiciones y los permisos. El MCP transforma el AST en memoria. Valida el cambio, compila y ejecuta las pruebas configuradas. Si las validaciones pasan, escribe el cambio y registra la operación. Si no, lo revierte y devuelve evidencia y próximos pasos. Las operaciones deben ser pequeñas, atómicas y auditables. La herramienta debe permitir que el agente entienda por qué se rechazó una propuesta y qué movimiento concreto podría resolver el problema.

3. De dónde proviene el conocimiento de OOP
   El MCP no "aprende OOP" de una única fuente ni obtiene una definición neutral y universal. Su conocimiento se organiza en cuatro fuentes explícitas, con distinta autoridad y uso.
   Bibliografía y vocabulario conceptual: La literatura aporta patrones, principios, heurísticas y vocabulario para describir decisiones: Asignación de responsabilidades: las tarjetas CRC de Beck y Cunningham; GRASP de Craig Larman; los estereotipos de rol de Rebecca Wirfs-Brock y Alan McKean. Diseño basado en mensajes y objetos: Kent Beck, Smalltalk Best Practice Patterns e Implementation Patterns; Sandi Metz, Practical Object-Oriented Design; Freeman y Pryce, Growing Object-Oriented Software, Guided by Tests. Refactoring y code smells: Martin Fowler, Refactoring; Michael Feathers, Working Effectively with Legacy Code; Demeyer, Ducasse y Nierstrasz, Object-Oriented Reengineering Patterns. Métricas y detección de design smells: Chidamber y Kemerer, sobre métricas de diseño OO; Marinescu y Lanza sobre estrategias de detección y métricas combinadas. Modelado del dominio: Eric Evans, Domain-Driven Design. Aporta conceptos para distinguir modelo de dominio, valores, eventos, servicios de dominio y límites con sistemas externos. Estas referencias ofrecen conceptos y técnicas; no deben convertirse sin mediación en una lista universal de prohibiciones. Por ejemplo, "evitar el exceso de getters" puede ser una regla de una escuela o de un paquete, no un criterio aplicable automáticamente a todo el sistema. Ejemplos revisados por expertos: las katas, los sistemas de referencia y las soluciones comentadas permiten concretar el vocabulario en ejemplos. Son útiles ejercicios como Parrot, Números, TusLibros, Portfolio o Gilded Rose, además de modelos Smalltalk bien conocidos. Cada referencia debe registrar su procedencia, versión, licencia, escuela de diseño, pruebas disponibles y decisiones discutibles. Los ejemplos sirven para crear: Casos que la herramienta debe aceptar. Casos que debe rechazar. Variantes que eviten que la LLM reproduzca una solución memorizada. Material de revisión humana para comparar responsabilidades y colaboraciones. No se debe declarar que un ejemplo tiene un único modelo ideal si existen soluciones razonables. Evidencia empírica del equipo: El conocimiento local se obtiene observando cómo diseñan y refactorizan programadores con experiencia. Sesiones de pairing o resolución de katas. Discusiones de revisión de código. Historiales de refactorings y cambios de diseño. Casos de fallos, deuda y excepciones aprobadas. Criterios de convenciones internas del equipo. Ambas categorías deben poder auditarse y actualizarse. Convenciones de proyecto: Cada proyecto necesita un perfil explícito: lenguaje y versión, límites entre dominio y adaptadores, frameworks, patrones permitidos, excepciones de infraestructura, pruebas obligatorias y reglas de nomenclatura. Las reglas locales pueden ser más estrictas que la bibliografía, pero deben estar justificadas y tener ejemplos legítimos para reducir falsos positivos.

4. Detección, bloqueo y orientación: Análisis del código: Las reglas estructurales deben analizar AST y tipos resueltos, no depender de búsquedas de texto. Por ejemplo, detectar campos, parámetros, retornos y variables. List debe funcionar tanto con nombre calificado como con importación. El análisis puede considerar: Tipos y genéricos de propios y ajenos. Condicionales asociados a tipos, discriminadores o estados. Cohesión, complejidad y duplicación según métricas configuradas. Usos que sugieran una búsqueda por identidad para recuperar un receptor. Supresiones, cambios en reglas según métricas protegida. Las métricas —por ejemplo, complejidad ciclomática, LAA, ATFD, TCC, WMC o LCOM— son señales, no pruebas de calidad. Los umbrales deben calibrarse con el lenguaje, el código y ejemplos revisados por el equipo. Un hallazgo debe incluir evidencia del AST, no solo una puntuación. Bloqueo: Una regla puede bloquear una operación cuando exista una condición objetiva y acordada: un método que no compila, una dependencia arquitectónica prohibida, una modificación al archivo de reglas por el agente o una nueva construcción que viole una política explícita del paquete. Cuando la evidencia sea ambigua, el MCP debe registrar determinístico: incumplimiento verificable de una regla configurada. Señal de diseño: patrón que merece revisión, con posibles falsos positivos. Decisión de modelado: elección contextual que no puede resolverse solo desde el AST. Feedback: Cada rechazo debe indicar la operación, la regla, la ubicación, la evidencia, la razón, el refactoring candidato y las alternativas que no resolverían el problema. Por ejemplo: RECHAZADO: la sesión se recupera por identificador para enviarle agregar().

Evidencia: el método recibe un identificador, selecciona una SesionDeCarrito comparando ese identificador y luego envía agregar() al objeto seleccionado.

Regla: INTERNAL_LOOKUP_AS_COLLABORATION
Ámbito: paquete de dominio
Movimiento sugerido: conservar la referencia devuelta al crear la sesión y enviarle el mensaje directamente.

Nota: resolver un token externo en un adaptador puede ser legítimo. La regla se aplica a la colaboración interna del dominio configurado. El MCP no debe limitarse a decir «OOP incorrecto» ni a sugerir automáticamente crear otra clase. Debe explicar qué relación o responsabilidad concreta observó y qué evidencia requiere para aceptar el cambio.

5. Colaboración por referencias, no por búsquedas interna basada en IDs
   El perfil de diseño puede establecer que las colaboraciones internas se expresan mediante referencias a objetos y mensajes dirigidos a esas referencias. El protocolo debe permitir definir relaciones entre objetos y restringir la posibilidad de reemplazarlas por identificadores usados para recuperar al receptor. Por ejemplo, si una operación crea una sesión y el cliente necesita interactuar con ella, el contrato puede devolver una referencia a SesionDeCarrito. Después, el cliente envía los mensajes a esa sesión. El patrón de recibir un ID, buscar la sesión y enviarle el mensaje se marca como colaboración indirecta cuando infringe el perfil adoptado. Esto no significa que todos los identificadores sean anti-OOP. Identificadores externos pueden ser necesarios en API, persistencia, mensajería o integración. El MCP debe distinguirlos de las colaboraciones internas: su resolución se admite en un límite definido y no se propaga automáticamente al modelo de dominio. Encapsular un ID en una clase tampoco cambia por sí mismo el hecho de que se esté usando para buscar un receptor. La regla debe ser una decisión explícita del proyecto, no una afirmación universal acerca de todo diseño OO.

6. Límites, legacy y excepciones
   Límites del sistema: Los DTOs, formatos serializados, identificadores externos y conversiones pueden ser apropiados en adaptadores. El MCP debe identificar esos paquetes y aplicar perfiles distintos: el dominio prioriza el modelo y la colaboración; los adaptadores priorizan traducción, validación de entrada e integración. Los adaptadores no deben convertirse en una vía alternativa para alojar reglas de negocio. Código legacy: El sistema puede empezar con una línea base de smells y métricas por paquete. Una política incremental es no empeorar la línea base en archivos tocados y requerir que el cambio refactorice primero el código directamente afectado cuando sea necesario. La herramienta no debe exigir una reescritura completa del sistema como condición para cada cambio. Antes de un refactoring de legacy, pueden requerirse pruebas de caracterización. El MCP debe conservar las pruebas, detectar supresiones y cambios sospechosos, y ejecutar las verificaciones acordadas. No debe suponer que una cobertura alta demuestra que el comportamiento está completamente especificado. Excepciones: Las excepciones deben estar acotadas por ruta, regla, razón, aprobador y fecha o condición de revisión. No deben poder crearse mediante una operación general disponible para la LLM. Una excepción no debe desactivar el control de CI ni modificar la política central.

7. Seguridad y anti-tampering
   Un MCP no puede garantizar que sea el único canal de escritura si el agente también tiene acceso libre al filesystem o al shell. Para sostener esa garantía, el entorno debe restringir esas capacidades y la CI debe volver a verificar el resultado. Como mínimo: La LLM no puede modificar las reglas, sus umbrales, la línea base ni el servidor del MCP. Los cambios al código gobernado se validan en CI, aunque hayan pasado por hooks locales. Se detectan intentos de desactivar hooks, suprimir reglas o eliminar pruebas. El log registra operación, argumentos, resultado, métricas relevantes y regla que rechazó la operación. Los cambios no validados se revierten o no se escriben. La firma o identidad del servidor, los permisos de filesystem y el control de commits dependen de la plataforma elegida y deben especificarse para la implementación real; no basta con añadir un trailer de commit.

8. Pruebas y evaluación
   El MVP necesita dos familias de pruebas. Casos de rechazo: procedural concentrado en un servicio, clases contenedoras sin responsabilidad, colecciones crudas expuestas cuando el perfil lo prohíbe, despacho por tipo disfrazado, colaboración interna recuperada por ID, código generado que evita validaciones y alteraciones de reglas o pruebas. Casos legítimos: Value Objects con comportamiento, polimorfismo útil, colecciones de dominio con operaciones propias, referencias a colaboradores, factories, adaptadores que resuelven identificadores externos y refactorings que preservan comportamiento. La evaluación debe medir tanto cumplimiento como costo: Hallazgos aceptados por expertos y falsos positivos. Evasiones que pasan las reglas. Rechazos, reintentos y escalaciones por tarea. Cambios en complejidad, cohesión y smells, sin tomar métricas como objetivo único. Calidad de diseño revisada a ciegas por programadores con experiencia. Diferencia entre ejecuciones con MCP y sin MCP. Estabilidad frente a variantes de ejercicios y cambios de requerimientos. El conjunto de referencia debe incluir tareas que la LLM no pueda resolver solo reproduciendo una solución conocida. Las versiones disfrazadas o modificadas de katas ayudan, pero conviene añadir ejercicios internos sintéticos que no contengan información confidencial.

9. Limitaciones explícitas
   El MCP puede imponer una política y hacer difícil evadirla; no puede demostrar automáticamente que una responsabilidad pertenece al objeto correcto en todos los contextos. Métricas como LAA, ATFD o TCC no comprueban que el modelo represente bien el dominio. Un validador estricto puede promover microclases, abstracciones especulativas o un lenguaje incómodo. Un juez basado en LLM puede detectar señales semánticas, pero también equivocarse. Por eso, el sistema debe permitir tanto movimientos para agregar abstracciones como movimientos para simplificarlas -por ejemplo, inline class, collapse hierarchy o remove middle man-, y debe someter los ejemplos de referencia y las reglas de diseño a revisión humana periódica.

10. Prompt de construcción para un agente de código
    El bloque siguiente es una especificación inicial para construir el prototipo. Los valores entre corchetes deben completarse antes de ejecutarlo. Las reglas son propuestas configurables; no deben presentarse como una definición universal de OOP.

# Rol
Actuá como ingeniero senior de herramientas de desarrollo, análisis de AST y refactoring.
Vas a construir un servidor MCP que guía a una LLM para crear y modificar código en un proyecto mediante operaciones de diseño explícitas.

# Objetivo
Implementar un MCP para [lenguaje y versión], aplicado inicialmente a [paquete o directorio].
El MCP no debe exponer escritura arbitraria en el área gobernada. La LLM debe trabajar con consultas, operaciones de modelado y refactorings estructurales. El servidor valida el AST y los tipos resueltos, aplica transformaciones reproducibles y devuelve feedback accionable.

El objetivo es imponer el perfil OOP de este proyecto, no afirmar que exista una única definición universal de OOP. Documentá qué escuela de diseño y qué ejemplos validados por personas respaldan cada regla.

# Principios obligatorios
1. Separar decisiones de diseño de transformaciones mecánicas:
    - La LLM propone nombres, responsabilidades, mensajes y alternativas.
    - El MCP verifica evidencia disponible y ejecuta transformaciones seguras.
2. No aceptar texto libre que se copiaría directamente al código sin pasar por el parser, la validación de tipos y las reglas del cuerpo.
3. Analizar tipos resueltos y AST; no basar reglas importantes en búsquedas de texto.
4. Tratar métricas y smells como señal configurable, no como pruebas de buen diseño.
5. Permitir revisión humana cuando la semántica no pueda resolverse determinísticamente.
6. Permitir reglas diferentes para dominio, adaptadores, infraestructura y tests.
7. No introducir IDs de aplicación como sustitutos de referencias internas a objetos. Esta es una política del perfil del proyecto, no una afirmación universal.
8. Permitir la resolución de identificadores externos en adaptadores configurados.
9. Incluir movimientos inversos para eliminar abstracciones innecesarias.
10. No debilitar reglas para hacer pasar tests, sin documentar la decisión y añadir casos de aceptación y rechazo.

# Antes de implementar
Inspeccioná el repositorio y documentá:
- Lenguaje, build, estructura de paquetes y framework.
- Herramientas existentes de parseo, análisis y tests.
- Qué directorios deben gobernarse y cuáles son bordes.
- Riesgos de compatibilidad y restricciones del entorno.
  Proponé la arquitectura y las decisiones en DECISIONS.md. Si un requisito es ambiguo, preguntá o registrá una decisión explícita; no inventes una política silenciosamente.

# Arquitectura
Separar, como mínimo:
- protocol: operaciones MCP, esquemas y respuestas.
- parser: AST y resolución de símbolos.
- model: clases, mensajes, relaciones y límites.
- rules: reglas determinísticas por perfil.
- refactorings: transformaciones con precondiciones y postcondiciones.
- tests: compilación, tests y fixtures de aceptación/rechazo.
- audit: registro append-only.
- ci: verificación final independiente del hook local.
  Operá sobre una copia o árbol de trabajo temporal. Validá el cambio completo antes de escribirlo. Si falla una validación, no dejes cambios parciales.

# Operaciones iniciales
Implementá primero consultas:
- describeModel(scope)
- inspectClass(class)
- findSmells(scope)
- metrics(class)
- findCallers(message)
- findImplementations(role)
  Implementá después operaciones de alcance acotado:
- defineConcept(name, responsibility, stereotype)
- defineValueObject(name, fields, invariants estructuradas)
- establishRelationship(owner, target, role, multiplicity)
- defineMessage(receiver, selector, parameters, returnType, body AST)
- introduceRole(name, messages, implementations)
- moveMethod(source, method, target)
- extractClass(source, newName, selectedMembers, responsibility)
- replaceConditionalWithPolymorphism(class, method, discriminator)
- reifyCollection(name, elementType, domainMessages)
- simplifyAbstraction(classOrRole, rationale)
- validateSession()
- escalate(reason, evidence, proposedAlternatives)
  No implementes operaciones writeFile, rawCode, arbitraryPatch ni equivalentes para el área gobernada. Si el agente necesita una operación no soportada, debe escalarla; no debe usar un bypass.

# Referencias y colaboración
Representá explícitamente las relaciones entre objetos. Si un objeto devuelve una referencia a una sesión, el cliente puede enviar mensajes a esa sesión.
En el dominio configurado, detectá el patrón:
valor identificador recibido -> búsqueda del objeto -> mensaje enviado al objeto encontrado.
Si el perfil del proyecto lo prohíbe, rechazalo con evidencia y sugerí conservar o devolver la referencia al receptor.
No rechaces automáticamente todos los identificadores. Permití su resolución en límites externos configurados, como API o persistencia, y verificá que no se propaguen como sustituto de colaboraciones internas.

# Validación
Cada operación debe:
1. Validar esquema y permisos.
2. Analizar AST y resolver tipos.
3. Comprobar precondiciones específicas.
4. Transformar en memoria.
5. Validar todas las clases y relaciones afectadas.
6. Ejecutar compilación y los tests configurados.
7. Comprobar que no se debilitaron tests, reglas ni línea base.
8. Escribir y registrar solo si todas las comprobaciones obligatorias pasan.
   Cada regla debe declarar:
- Identificador y descripción.
- Ámbito.
- Severidad: error, advertencia o revisión humana.
- Evidencia exigida.
- Excepciones aprobadas.
- Casos positivos y negativos.
  No declares que un umbral métrico demuestra calidad OO. Calibrá los umbrales con fixtures y documentá falsos positivos conocidos.

# Cuerpos de métodos
No aceptes cuerpos como texto arbitrario sin validación. Preferí una representación AST o un subconjunto de sintaxis que:
- Permita envíos de mensajes y delegación a colaboradores.
- Detecte acceso repetido a datos ajenos y decisiones sobre discriminadores.
- Cuente toda la complejidad, incluidas lambdas, métodos privados y funciones auxiliares.
- Evite evasiones por ternarios, mapas de funciones, cadenas de getters o fragmentación en métodos triviales.
- Permita aritmética y algoritmos legítimos según el perfil y el estereotipo configurado, sin imponer una regla universal como "solo los Value Objects calculan".
  Si el validador no puede determinar si un cuerpo cumple la intención de diseño, debe producir una señal para revisión, no fingir certeza.

# Feedback
Cada rechazo devuelve JSON con:
- operation
- status
- rule
- location
- evidence
- reason
- suggestedMovement
- alternativesRejected
- humanReviewRequired
  Explicá la estructura o colaboración problemática. Evitá mensajes vagos como "no es OOP".
  No sugieras crear una clase adicional salvo que exista evidencia para una responsabilidad o concepto faltante.

# Legacy y límites
Implementá una línea base incremental. Permití trabajar sobre legacy de forma controlada: caracterización cuando corresponda, refactoring del área afectada y prohibición de empeorar las reglas acordadas. No exijas reescrituras completas.
Aplicá perfiles separados a dominio, adaptadores e infraestructura. Los DTOs y datos externos pueden existir en los bordes; la lógica de negocio debe residir según las responsabilidades del perfil de dominio.

# Anti-tampering
El agente que usa el MCP no debe poder modificar las reglas centrales, la baseline ni los scripts de verificación. Documentá las restricciones de filesystem y herramientas necesarias para que el servidor sea el único escritor del área gobernada.
Implementá una verificación independiente en CI. No confíes solo en hooks locales ni en trailers de commits como prueba de procedencia. La verificación debe analizar el diff y correr las reglas en el servidor.

# Pruebas requeridas
Construí fixtures que incluyan:
- Colaboración interna mediante referencias y por búsqueda basada en ID.
- Resolución legítima de identificadores en un adaptador.
- Colecciones de dominio y colecciones usadas solo como contenedores.
- Clases de datos legítimas en bordes y clases de dominio sin comportamiento.
- Polimorfismo legítimo, condicionales legítimos y variación disfrazada.
- Casos que impiden la inflación de clases y abstracciones especulativas.
- Código generado que debe pasar por las mismas reglas de validación.
- Casos ambiguos que deben escalar a revisión humana, no recibir un veredicto falso de certeza.
- Intentos de modificar reglas, borrar tests o introducir supresiones.
  Para cada regla, incluye al menos un caso de aceptación y uno de rechazo. Los ejemplos deben estar validados por desarrolladores con experiencia y documentar la escuela de diseño adoptada.

# Evaluación y entregables
Medí:
- Falsos positivos y falsos negativos en el corpus de fixtures.
- Evasiones detectadas y nuevas.
- Reintentos y escalaciones por tarea.
- Resultado de revisión humana a ciegas.
- Diferencia entre ejecuciones con MCP y sin MCP.
  Entregá:
- Servidor MCP y tests.
- README de instalación, configuración y límites.
- Catálogo de operaciones y reglas.
- Perfil de proyecto configurable.
- DECISIONS.md con decisiones y alternativas.
- Fixtures y reporte de evaluación.
- Verificador de CI.
- Lista de limitaciones y falsos positivos conocidos.
  Implementá en fases pequeñas. Al final de cada fase, informá qué reglas son determinísticas, cuáles son heurísticas, qué casos no puede resolver y qué decisiones requieren aprobación humana. No afirmes que el sistema garantiza "buen OOP"; describí exactamente qué políticas verifica.