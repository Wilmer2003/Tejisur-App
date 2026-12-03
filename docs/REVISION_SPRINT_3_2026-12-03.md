# Revisión del Sprint 3: HU09 y HU15

## Fuentes revisadas

- [Historias de Usuario propuestas para TEJISUR V1](https://docs.google.com/document/d/1c0eWUojdtHlV1EBdDi9_qemMZ7LoxsP2/edit), modificado por Wilmer el 02/12/2026.
- [Plantilla Scrum: Sprint Backlog 03](https://docs.google.com/spreadsheets/d/1oh4DMCHK26XY3rsPWv4H2hgWYPPQJ_69/edit?gid=2083615343#gid=2083615343), modificado el 02/12/2026.
- [Stitch: prototipo TEJISUR](https://stitch.google.com/projects/15819576396174991745).

Al actualizar el repositorio, `origin/main` estaba en `3c0c536`, la integración de
nuestro PR #5. No había cambios posteriores de código publicados por el compañero.
Los cambios nuevos se encontraron en la documentación y en el backlog.

## Qué cambió

| Antes | Ahora | Consecuencia |
| --- | --- | --- |
| HU09 consulta, HU10 validación y HU11 conformidad | HU09: Validar despacho y emitir conformidad | Son pasos de una historia completa, no tres historias independientes. |
| HU17: paquetes listos para empaque | HU15: Confirmar paquetes listos para empaque | Actualizar la identificación del prototipo y los recorridos de prueba. |
| Discrepancias registradas y conformidad bloqueada | Con discrepancias y devolución a Preparación para corrección | Registrar la devolución, mostrar motivos y hacerla visible desde Paquetes. |
| EP04: Logística y despacho | EP04: Validación y conciliación de despachos | Mantener la terminología de la revisión. |
| Cuatro historias, 54 h estimadas | HU09 y HU15, 16 tareas incluidas navegabilidad, 42 h estimadas | La planificación agrupa el flujo completo. |

La nueva HU09 cubre tres escenarios: despacho coincidente; despacho con diferencias
devuelto a preparación; intento de conformidad sin validación correcta. HU15 mantiene
la confirmación parcial de paquetes terminados y el bloqueo por pendientes o reproceso.

En la nueva numeración, HU10 y HU11 pertenecen a EP05 (resumen operativo y consulta de
despachos aptos para facturar). No se añaden esas historias financieras al Sprint 3.

La hoja **Historias de Usuario** del Excel todavía mostraba la separación anterior,
mientras **Sprint Backlog 03** y la sección EP04 del Word coincidían. Esta entrega
toma esos dos últimos como referencia. No se modificaron los archivos compartidos ni
las historias de otros sprints para resolver rótulos pendientes de actualizar.

## Comportamiento implementado

1. HU15 confirma los paquetes terminados seleccionados con fecha, hora y perfil.
2. HU09 consulta el pedido, compara por SKU y ejecuta la validación.
3. Si hay diferencias, guarda una devolución con la validación, fecha, responsable
   y discrepancias. El estado es Con discrepancias. No genera conformidad ni aviso.
4. **Ver devolución a preparación** presenta sus motivos y el destino de la orden.
5. **Ir a paquetes de esta orden** lleva a la OT correspondiente. Allí se puede
   consultar la devolución desde **Revisar devolución · DES-002**.
6. Repetir la validación de la misma preparación discrepante conserva la auditoría
   y evita devoluciones duplicadas.
7. Si Preparación entrega datos corregidos, se exige nueva validación. Cuando sea
   correcta, se conservan las devoluciones anteriores como resueltas.
8. Con validación vigente y correcta se puede emitir conformidad y aviso interno.

El detalle de devolución no sustituye la corrección física ni crea automáticamente
cantidades correctas. No se incorpora un editor de preparación fuera de las tareas
del Sprint Backlog 03. El aviso y la devolución mantienen el alcance local por usuario
de la entrega anterior; el intercambio entre dispositivos sigue pendiente.

## Compatibilidad y pruebas

La persistencia acepta las versiones 1 y 2 del JSON. Los registros anteriores se
conservan; cuando una validación antigua tiene discrepancias se reconstruye su
devolución usando la fecha y el perfil originales. No se borran datos para actualizar.

Se añadieron pruebas de auditoría de devolución, reintentos, aislamiento de despachos,
revalidación de una preparación corregida, recuperación del formato anterior y
navegación desde la devolución hacia la orden correcta de Paquetes.

Verificación final: 35 pruebas unitarias y 7 pruebas instrumentadas aprobadas,
APK de depuración generado y Android Lint sin errores. Las pruebas de interfaz
se ejecutaron en un emulador nuevo y aislado, sin usar una cuenta del equipo.

## Prototipo actualizado

Los estados útiles de consulta, validación y conformidad siguen representando pasos
de HU09. Se actualiza la numeración de los marcos anteriores y se incorpora el detalle
de devolución. Los marcos de Sprint 2 quedan fuera de esta revisión.

Se verificaron 11 marcos en Stitch. Se eliminaron tres versiones reemplazadas
del Sprint 3 y se conservaron las pantallas del Sprint 2.

[Abrir el proyecto de Stitch](https://stitch.google.com/projects/15819576396174991745).

Nombres del recorrido actualizado:

1. S3 HU15 · Paquetes terminados.
2. S3 HU15 · Paquetes pendientes.
3. S3 HU09 · Pedido coincidente.
4. S3 HU09 · Pedido con diferencias.
5. S3 HU09 · Ejecutar validación.
6. S3 HU09 · Validación correcta.
7. S3 HU09 · Con discrepancias y devuelto.
8. S3 HU09 · Devolución a preparación.
9. S3 HU09 · Confirmar conformidad.
10. S3 HU09 · Despacho conforme.
11. S3 HU09 · Conformidad bloqueada.

Los casos de ejemplo son OC-2026-001/DES-001 para conformidad, OC-2026-002/DES-002
para discrepancias y OT-2026-003/PAQ-006/PAQ-007 para confirmación parcial.
