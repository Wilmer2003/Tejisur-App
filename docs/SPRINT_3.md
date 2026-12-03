# Sprint 3: validación y conciliación de despachos (HU09 y HU15)

Actualizado según el Word de historias y Sprint Backlog 03 revisados el 03/12/2026.
La antigua separación HU09/HU10/HU11 se concentra en HU09; la antigua HU17 pasa
a HU15. Las clases de consulta, validación y conformidad son responsabilidades
internas de la misma HU09.

## Abrir y ejecutar

Abrir esta carpeta completa como proyecto en Android Studio. En Settings > Build,
Execution, Deployment > Build Tools > Gradle, seleccionar un Gradle JDK compatible
(probado con JDK 21). Sincronizar, seleccionar el módulo `app` y ejecutar en un
emulador o dispositivo. Después de iniciar sesión, tocar **Logística** en la barra
superior. Los roles LOGISTICA, JEFA_LOGISTICA, OPERARIA_LIDER y FINANZAS llegan
directamente a este módulo.

## Historias y recorrido de prueba

| Historia | Función | Prueba manual |
| --- | --- | --- |
| HU15 | Confirmar paquetes terminados para empaque y registrar responsable y fecha. | En Paquetes, seleccionar OT-2026-001, marcar PAQ-001 y PAQ-002 y confirmar. |
| HU09 | Consultar y validar el despacho, registrar discrepancias y devolución a Preparación, o emitir conformidad y aviso interno a Finanzas. | En Pedido, seleccionar OC-2026-001, validar e ir a Conformidad. Para discrepancias, utilizar OC-2026-002 y revisar su devolución. |

- OC-2026-002 contiene cantidades faltantes y un producto no solicitado, aunque
  el total preparado coincide con el total pedido. La validación registra las
  diferencias, cambia el estado a Con discrepancias, bloquea la conformidad y
  registra automáticamente la devolución a Preparación con fecha, perfil y motivos.
  Abrir **Ver devolución a preparación** y después **Ir a paquetes de esta orden**.
  En Paquetes, OT-2026-002 muestra **Revisar devolución · DES-002**. No genera
  aviso a Finanzas para ese despacho. Revalidar los mismos datos conserva la
  devolución original y evita duplicarla.
- OT-2026-003 permite confirmar únicamente PAQ-006. PAQ-007 permanece bloqueado
  por reproceso; no hay que esperar a que termine para confirmar PAQ-006.
- Cerrar y abrir la aplicación conserva las confirmaciones, validaciones y avisos.
  Cada usuario tiene su propio almacenamiento local. Una conformidad ya emitida
  conserva su fecha y no genera avisos duplicados.
- Cancelar el diálogo de emisión deja el despacho sin conformidad.
- La devolución comunica qué debe corregirse y conserva su auditoría. La pantalla
  nueva no edita cantidades ni resuelve diferencias automáticamente: la corrección
  física y la actualización de la preparación pertenecen al proceso de Preparación.
  Al recibir datos corregidos debe ejecutarse otra validación. Una validación
  correcta cierra las devoluciones pendientes y conserva su historial.
- Los datos locales de formato 1 se recuperan sin borrar registros ni cerrar la
  sesión. Una validación anterior con discrepancias adquiere su devolución pendiente;
  las escrituras nuevas utilizan el formato 2.

## Archivos principales

Todos los archivos Kotlin del módulo están en
`app/src/main/java/com/app_moviles/tejisurapp/logistica/`:

- `model/Logistica.kt`: entidades, comparación de cantidades por SKU y huella de
  los datos para invalidar una validación si cambia la preparación.
- `model/GestionPaquetes.kt`, `GestionValidacion.kt` y `GestionConformidad.kt`:
  reglas de HU15 y de las operaciones internas de HU09, independientes de Android.
  La validación genera la devolución cuando encuentra diferencias.
- `model/DatosDemoLogistica.kt`: pedidos y paquetes de ejemplo.
- `data/AlmacenLogistica.kt`: persistencia JSON en SharedPreferences por usuario;
  guarda conformidad y aviso en una sola escritura.
- `ui/LogisticaViewModel.kt`: selección y estado de las pantallas, operaciones y
  guardado; publica cambios mediante LiveData.
- `ui/LogisticaFragment.kt`: muestra el estado y conecta los botones al ViewModel.

La interfaz está en `app/src/main/res/layout/fragment_logistica.xml`,
`item_producto_despacho.xml` e `item_paquete_logistica.xml`. Los textos están en
`app/src/main/res/values/strings_logistica.xml`. MainActivity conecta el módulo
con la navegación de Producción y Calidad.

## Alcance de esta entrega

La autenticación utiliza el Firebase existente. Los pedidos y paquetes son datos
de ejemplo y su estado se guarda en el dispositivo por usuario. Los avisos a
Finanzas se consultan dentro del módulo: todavía falta conectar pedidos, paquetes
y avisos a una fuente compartida para trabajar entre varios dispositivos y roles.
La selección de roles del login determina la pantalla inicial; no implementa
permisos de servidor para las operaciones del nuevo módulo.

## Verificación

Desde la raíz del proyecto, con JAVA_HOME apuntando al JDK 21:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

El segundo comando requiere un emulador o dispositivo de pruebas sin sesión
iniciada. Las pruebas instrumentadas reinician solo los datos locales de ejemplo
del usuario de pruebas, recorren los botones, comprueban bloqueos y persistencia,
y guardan capturas en el directorio externo de archivos de la aplicación.

Las dependencias de pruebas usan Espresso 3.7.0 y AndroidX JUnit 1.3.0. La
actualización de Espresso corrige el acceso a InputManager que fallaba al simular
toques en el emulador Android 17, según las
[notas oficiales de AndroidX Test](https://developer.android.com/jetpack/androidx/releases/test).

Las pruebas unitarias de logística están en `app/src/test/java/com/app_moviles/tejisurapp/logistica/`
(vista **test [unitTest]** en Android Studio). Las pruebas en dispositivo están en
`app/src/androidTest/java/com/app_moviles/tejisurapp/logistica/`.

Informes generados: `app/build/reports/tests/testDebugUnitTest/index.html`,
`app/build/reports/lint-results-debug.html` y
`app/build/reports/androidTests/connected/debug/index.html`.

APK de pruebas: `app/build/outputs/apk/debug/app-debug.apk`.

## Rama de actualización

`codex/sprint-3-hu09-hu15`, creada desde `origin/main` en la misma carpeta de trabajo.
La revisión de requisitos y sus fuentes están en `docs/REVISION_SPRINT_3_2026-12-03.md`.

## Historial de la entrega anterior

La primera entrega se dividió en cuatro ramas encadenadas desde `origin/main`:
`codex/sprint-3-hu09`, `codex/sprint-3-hu17`, `codex/sprint-3-hu10` y
`codex/sprint-3-hu11`. Se integró mediante el PR #5. Esas ramas y las guías de HU11
del 30/11/2026 usan la numeración anterior y se conservan como historial.
