# Sprint 4 - Visibilidad operativa y financiera

Fuente revisada el 14/12/2026: [Plantilla Scrum V1.xlsm](https://drive.google.com/file/d/1oh4DMCHK26XY3rsPWv4H2hgWYPPQJ_69/view), hoja **Sprint Backlog 04**, filas 16-36.
El Word de historias confirma HU10, HU11 y HU12 como EP05. Las etiquetas EP04 de
esa hoja y la numeración de la hoja Historias de Usuario están desactualizadas.
No se han modificado los documentos compartidos.

| Historia | Alcance | Rama |
| --- | --- | --- |
| HU10 | Resumen de merma, costo, calidad y despachos | feature/sprint-4-hu10 |
| HU11 | Consulta de despachos con conformidad y su fecha | feature/sprint-4-hu11 |
| HU12 | Indicadores, metas SMART y fechas disponibles | Pendiente |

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
