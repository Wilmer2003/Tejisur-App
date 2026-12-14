# Sprint 4 - Visibilidad operativa y financiera

Fuente revisada el 14/12/2026: [Plantilla Scrum V1.xlsm](https://drive.google.com/file/d/1oh4DMCHK26XY3rsPWv4H2hgWYPPQJ_69/view), hoja **Sprint Backlog 04**, filas 16-36.
El Word de historias confirma HU10, HU11 y HU12 como EP05. Las etiquetas EP04 de
esa hoja y la numeración de la hoja Historias de Usuario están desactualizadas.
No se han modificado los documentos compartidos.

| Historia | Alcance | Rama |
| --- | --- | --- |
| HU10 | Resumen de merma, costo, calidad y despachos | feature/sprint-4-hu10 |
| HU11 | Consulta de despachos con conformidad y su fecha | feature/sprint-4-hu11 |
| HU12 | Indicadores, metas SMART y fechas disponibles | feature/sprint-4-hu12 |

Se mantiene el checkout `Tejisur-App-sprint3`; no se ha creado otra carpeta de aplicación.
HU10 parte de origin/main, que ya contiene la integración del Sprint 3 (PR #6).

## HU10 - Diseño y datos

Una interfaz principal **Operaciones / Resumen operativo** contiene selectores de OT
y lote, detalle de merma por unidad, costo unitario y costo de merma, totales de
calidad y despachos de la orden. El costo se ingresa en un diálogo de esa interfaz.
Las cantidades de kg y metros no se suman entre sí.

Se observan los mismos LiveData de ProduccionViewModel, CalidadViewModel y
LogisticaViewModel que usan los módulos existentes. No se utiliza el repositorio
antiguo con códigos OT-001/LOT-001, ajenos a los registros actuales.

Reglas:
- Costo de merma = cantidad de merma por costo unitario de la OT/lote/unidad.
- Se utiliza BigDecimal y se redondea cada costo a dos decimales.
- Un costo ausente se informa como **Sin costo registrado** y queda fuera del
  subtotal conocido; no se convierte en cero. Un cero ingresado explícitamente sí es válido.
- Los despachos se filtran por OT; no por lote, porque la fuente no relaciona lotes
  con despachos. La pantalla explica ese alcance.
- Las cantidades de calidad son sumas de registros de inspección, no un conteo
  de prendas físicas únicas a través de sucesivas inspecciones.
- Producción y Calidad siguen siendo registros de ejemplo y de la sesión actual.
  Costos y despachos se conservan localmente por usuario. No existe integración ERP
  ni sincronización entre dispositivos; los costos ingresados son de referencia.

## HU10 - Prueba manual

1. Ejecutar app e iniciar sesión. Abrir **Gestión > Operaciones** en la barra superior.
2. Elegir OT-2026-001 y L-0102: la merma de dos etapas suma **5.6 kg**.
3. Registrar costo **25.50 S/ por kg**: costo de merma esperado **S/ 142.80**.
4. Cambiar al lote L-0101: comprobar **3.84 kg**, calidad **143 aprobadas,
   1 rechazada y 6 en reproceso**, total registrado 150. Sin costo hasta ingresarlo.
5. Seleccionar OT-2026-003: comprobar que la merma de L-0301 está en **metros**.
6. Registrar un nuevo consumo/merma/inspección en Producción y Calidad y volver a
   Operaciones: el resumen debe reflejar los registros de la sesión.
7. Emitir una conformidad en Logística y volver a Operaciones: debe cambiar el
   conteo y el detalle de despachos, reutilizando el registro del Sprint 3.
8. Cerrar y abrir la app: el costo ingresado permanece para el mismo usuario.

## Secuencia HU10

```mermaid
sequenceDiagram
    actor Directora as Directora de Operaciones y Finanzas
    participant UI as Resumen operativo
    participant VM as ViewModels compartidos
    participant Consulta as ConsultaOperativa
    participant Costos as AlmacenCostos
    Directora->>UI: Seleccionar OT y lote
    UI->>VM: Obtener merma, inspecciones y despachos actuales
    VM-->>UI: Registros de origen
    UI->>Costos: Cargar costos de referencia del usuario
    Costos-->>UI: Costos por OT, lote y unidad
    UI->>Consulta: Filtrar y consolidar
    Consulta-->>UI: Merma valorizada, calidad y estados de despacho
    UI-->>Directora: Mostrar resumen y costos faltantes
    opt Registrar costo unitario
        Directora->>UI: Ingresar valor y confirmar
        UI->>Consulta: Validar valor
        UI->>Costos: Guardar costo
        Costos-->>UI: Guardado confirmado
        UI->>Consulta: Recalcular costo de merma
        Consulta-->>UI: Nuevo subtotal
        UI-->>Directora: Actualizar resumen
    end
```

## Archivos de HU10

- visibilidad/model/ResumenOperativo.kt: agrupación, comparación y valorización.
- visibilidad/data/AlmacenCostos.kt: referencias de costo por usuario.
- visibilidad/ui/ResumenOperativoFragment.kt: pantalla única y observadores.
- res/values/strings_operativo.xml: etiquetas y estados sin datos.
- test/.../visibilidad/ConsultaOperativaTest.kt: costo, filtros, unidades y ausencia de datos.

Los archivos Kotlin se encuentran en `app/src/main/java/com/app_moviles/tejisurapp/`.

## HU11 - Finanzas

La rama HU11 parte de HU10; las historias quedan en commits separados y acumulados.
Una sola pantalla en **Gestión > Finanzas** consulta las conformidades actuales de
LogisticaViewModel. ConsultaFinanzas selecciona exclusivamente despachos con
conformidad, ordena por fecha descendente y conserva los identificadores y fechas originales.
No crea otra copia de los despachos ni exige un aviso para mostrarlos. Una validación
correcta sin conformidad no basta. FINANZAS entra directamente a esta consulta al iniciar sesión.

Prueba: emitir conformidad a OC-2026-001 en Logística, mantener OC-2026-002 con
discrepancias y OC-2026-003 pendiente. En Finanzas debe aparecer únicamente DES-001,
OC-2026-001 y la misma fecha de conformidad. Si no hay conformidades se muestra un
mensaje vacío explícito; un fallo de carga se distingue de una lista sin registros.

```mermaid
sequenceDiagram
    actor Finanzas
    participant UI as Despachos aptos
    participant VM as LogisticaViewModel
    participant Consulta as ConsultaFinanzas
    Finanzas->>UI: Abrir consulta
    UI->>VM: Observar despachos del usuario
    VM-->>UI: Estado actual de Logística
    UI->>Consulta: Filtrar conformidades y ordenar por fecha
    Consulta-->>UI: Despachos aptos con OC, OT y fecha
    UI-->>Finanzas: Mostrar lista o mensaje sin conformidades
```

## HU12 - Gerencia

La rama HU12 parte de HU11 y reúne las tres historias para probar la integración.
**Gestión > Gerencia** contiene una sola interfaz con porcentajes por lote y unidad,
totales de calidad, cuatro conteos de estado de despacho y fechas de validación y
conformidad. Reutiliza ConsultaOperativa para los totales de calidad y los registros
del Sprint 3 para estados y fechas. No genera datos de facturación inexistentes.

Fórmula: merma registrada / consumo registrado * 100, por OT/lote/unidad. Si no hay
consumo positivo en esa unidad, se muestra Sin datos. Un consumo sin merma registrada
produce 0 %, que no equivale a demostrar la ausencia de merma física no registrada.

Metas contrastadas con [Fase de análisis TEJISUR, sección 1.1.3 y anexo A.1](https://docs.google.com/document/d/18t5z3Y6T7lN1tiYIhKBVaZOHyV-G3MLd/edit):

| Meta del negocio | Qué se puede mostrar y qué falta |
| --- | --- |
| Discrepancia por merma NO registrada de 8 % a menos de 1.5 % por lote | Se calcula merma registrada. Falta conciliación de inventario para evaluar la meta exacta; no se presenta un falso Cumple. |
| Validación y emisión de factura de 3-5 días hábiles a menos de 24 h | Hay última validación y conformidad. Se muestra ese tramo parcial en minutos; faltan inicio de preparación y emisión de factura para el ciclo completo. |
| 0 % de penalidades por retrasos | No hay registros contractuales, fechas de entrega ni penalidades: no evaluable. |
| Estabilización en 6 meses desde despliegue | No hay fecha de despliegue operativo registrada. |

Los objetivos consultados no contienen una meta numérica específica de calidad.
La interfaz expone estas limitaciones junto a los indicadores, sin confundir una
razón de merma registrada con una discrepancia de inventario.

Prueba manual:
1. L-0101: 3.84 / 120 kg = **3.2 %**.
2. L-0102: 5.6 / 80 kg = **7 %**.
3. L-0201: 2.1 / 60 kg = **3.5 %**.
4. L-0301: 3 / 50 m = **6 %**, separado de kg.
5. L-0302: consumo 40 kg sin merma registrada = **0 % registrado**.
6. Calidad: **143 aprobadas, 1 rechazada, 6 en reproceso**, 150 registradas.
7. Sin conformidades iniciales: 3 pendientes. Tras validar OC-002 con discrepancias
   y emitir conformidad a OC-001: 1 pendiente, 1 con discrepancias y 1 conforme.
8. Con fechas 09:00 y 09:15, el tramo disponible es 15 min. No equivale a afirmar
   que la factura se emitió en menos de 24 h.
9. Para comprobar **Sin datos**, registrar una merma en OT-2026-003/L-0303 sin
   registrar consumo de ese lote. Gerencia no debe convertir ese caso en 0 %.

```mermaid
sequenceDiagram
    actor Gerente
    participant UI as Indicadores de gestión
    participant Fuentes as ViewModels de las tres áreas
    participant Calculo as ConsultaIndicadores
    Gerente->>UI: Abrir tablero
    UI->>Fuentes: Observar consumos, mermas, inspecciones y despachos
    Fuentes-->>UI: Registros actuales
    UI->>Calculo: Consolidar indicadores
    Calculo->>Calculo: Agrupar consumo y merma por OT/lote/unidad
    alt Consumo positivo en la misma unidad
        Calculo->>Calculo: Calcular merma / consumo * 100
    else Sin consumo válido
        Calculo->>Calculo: Conservar porcentaje ausente
    end
    Calculo->>Calculo: Reutilizar totales de calidad y contar estados
    Calculo->>Calculo: Recuperar fechas reales y tramo disponible
    Calculo-->>UI: Indicadores y datos ausentes
    UI-->>Gerente: Mostrar resultados, metas y límites de evaluación
```

## Navegación Sprint 4

```mermaid
flowchart TD
    Login[Inicio de sesión] --> Modulos[Producción y calidad / Logística / Gestión]
    Modulos --> Planta[Consumo, merma e inspecciones]
    Modulos --> Paquetes[HU15: Paquetes]
    Paquetes --> Validacion[HU09: Validación y conformidad]
    Modulos --> Gestion[Gestión]
    Gestion --> HU10[HU10: Operaciones]
    Gestion --> HU11[HU11: Finanzas]
    Gestion --> HU12[HU12: Gerencia]
    Planta -. Registros de la sesión .-> HU10
    Validacion -. Conformidad local .-> HU11
    HU10 -. Consultas reutilizadas .-> HU12
```

La tarea NAV-T01 del Excel aún describe el recorrido de EP04 del Sprint 3.
Se conserva la navegación existente y se documentan las entradas nuevas de EP05.
Las ramas son acumulativas: HU10 desde main, HU11 desde HU10 y HU12 desde HU11.
No se han subido a GitHub ni integrado a main.

## Verificación y fuentes

Las pruebas unitarias de visibilidad están en `test/.../visibilidad/` y las de
interfaz en `androidTest/.../visibilidad/`. Cubren costos parciales, coma decimal,
unidades distintas, filtros, conformidad como fuente, porcentajes con consumo
ausente/cero y el tramo temporal disponible. Las instrumentadas comprueban la
persistencia de costos, la lista exclusiva de conformes y la navegación a Gerencia.

El Excel usa 48 h para las 16 tareas frente a 64 h de capacidad; el Word conserva
42 h para las historias. Son cifras de fuentes distintas, no cambios del código.
La hoja de Sprint 4 indica 02/12-15/12; la hoja Proyecto aún muestra otro calendario.

Verificación final del 14/12/2026: **47 pruebas unitarias y 10 pruebas instrumentadas
aprobadas**, APK debug generado y Android Lint sin errores (con avisos preexistentes).
Las instrumentadas se ejecutaron en el AVD de pruebas sin una cuenta real iniciada.
Se conservan los archivos personales de Android Studio fuera de los commits.

## Interfaces para revisión

Una pantalla principal por historia; los resultados y los estados vacíos aparecen
dentro de esa pantalla. Las imágenes siguientes son capturas de la implementación
Android. Los prototipos de Stitch se encuentran en la sección posterior.

![HU10 - Resumen operativo con costo calculado](prototipos-sprint4/hu10-operaciones.png)

![HU11 - Despachos conformes para Finanzas](prototipos-sprint4/hu11-finanzas.png)

![HU12 - Indicadores de Gerencia](prototipos-sprint4/hu12-gerencia.png)

## Prototipos del Sprint 4 en Stitch

Se crearon y revisaron tres interfaces móviles en el
[proyecto TEJISUR de Stitch](https://stitch.google.com/projects/15819576396174991745),
una por historia:

- [S4 HU10 - Resumen operativo](https://stitch.google.com/preview/15819576396174991745?node-id=c5cb9ece7fab4db1b40bc4278f933fbc).
- [S4 HU11 - Despachos aptos para facturar](https://stitch.google.com/preview/15819576396174991745?node-id=aa2e184a4ac84e7bb57e3a359a78ec57).
- [S4 HU12 - Indicadores de gestión](https://stitch.google.com/preview/15819576396174991745?node-id=bdab162fd9104cc089d1ad72ad39820b).

Los marcos finales tienen ancho de 390 px y contenido móvil de 844 px de alto
con desplazamiento interno. Se conservaron las interfaces de los sprints anteriores
y se retiraron los tres borradores de escritorio reemplazados.

Se comprobó en HU10 el filtro L-0102 (5.6 kg y costo S/ 142.80), el cambio de costo
a S/ 30 (resultado S/ 168.00) y la cancelación sin modificar el valor guardado.
También se verificaron el caso de metros sin costo registrado, la fecha de
conformidad en HU11 y el desplazamiento y detalle de las metas SMART en HU12.

Los diseños se guardan en Stitch; este commit registra sus referencias y el
recorrido verificado. Los enlaces pueden requerir iniciar sesión con una cuenta
que tenga acceso al proyecto.
