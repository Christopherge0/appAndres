# 🌸 Pétalo

Diario del ciclo menstrual para Android y Galaxy Watch. Es gratis, rosa, animado y privado.

- **Sin internet:** la app no tiene permiso de internet, así que Android no la deja enviar datos.
- **Sin cuentas, sin anuncios y sin analíticas.** Todo se guarda en el teléfono.
- **Opcional:** PIN y huella, respaldo en un archivo que tú eliges, y "Borrar todo".

> Las fechas son estimaciones. Pétalo no sirve como anticonceptivo ni como diagnóstico.

## Qué incluye

**Teléfono**
- Anillo animado con el día del ciclo, la fase y cuánto falta para la regla (con un rango de días).
- Calendario de colores: regla, regla estimada, días fértiles, ovulación y días antes de la regla.
- Diario del día: flujo, dolor, energía, ánimo, 14 síntomas, pastilla, relaciones, sueño, temperatura y notas.
- Resumen: ciclo y regla promedio, regularidad, gráfico de barras e historial. Se puede marcar un ciclo como atípico.
- Informe en texto para el médico (sin las notas personales).
- Consejos para cada fase: para ella y para su pareja (modo pareja).
- Recordatorios discretos: antes de la regla, pastilla diaria y diario.
- Widget rosa para la pantalla de inicio: día del ciclo y cuánto falta. Si hay PIN, no muestra detalles.
- Tema claro, oscuro o automático. Respeta "quitar animaciones" del teléfono.
- Health Connect (opcional): trae las horas de sueño que mide el Galaxy Watch en Samsung Health y guarda las reglas.
- **Tu cuerpo 💓** (en Resumen, con Health Connect activo): pasos de hoy, último pulso, oxígeno, sueño y peso que Samsung Health pasa a Health Connect. Si llegan pulso en reposo, variabilidad, respiración o temperatura, también se muestran. Lo que no llega no aparece. Permisos aparte y solo de lectura.
- **Mensajitos para ti 💌** (Ajustes): frase de ánimo y consejos de su fase vienen activados (uno al día como máximo y los consejos solo al cambiar de fase). Ella puede apagarlos, cambiar la hora y elegir diario, cada 2 días o semanal. También puede encender «Preguntarme cómo me siento» (abre el Diario) y «Apoyo cuando me siento bajita». Si marca triste o ansiosa varios días seguidos, el Diario le sugiere con cariño hablar con alguien de confianza o con un profesional. Con PIN, los avisos del ciclo y del ánimo no se ven con la pantalla bloqueada.

**Galaxy Watch 4 en adelante (Wear OS 3+)**
- App con el anillo del ciclo y botones rápidos: empezó o terminó la regla, pastilla, ánimo, dolor y flujo.
- Mosaico (Tile) que se ve al deslizar desde la esfera.
- Complicación con el día del ciclo para poner dentro de la esfera.
- Lo que se registra en el reloj se guarda en el teléfono.

## Cómo bajar los APK

Cada vez que se sube código, GitHub Actions compila las dos apps.

1. Entra al repositorio en GitHub y abre la pestaña **Actions**.
2. Abre la ejecución más reciente de **Compilar Pétalo** que tenga ✅.
3. Abajo, en **Artifacts**, descarga **petalo-apks** (un .zip con dos APK):
   - `app-debug.apk`: el teléfono.
   - `wear-debug.apk`: el reloj.

## Instalar en el teléfono

1. Pasa `app-debug.apk` al teléfono y ábrelo.
2. Si Android lo pide, permite "instalar apps desconocidas" para esa app (Archivos, Chrome, etc.).
3. Abre Pétalo y sigue la bienvenida.

## Instalar en el Galaxy Watch

El reloj no tiene tienda para archivos sueltos, así que se instala con `adb` desde una computadora:

1. En el reloj: **Ajustes > Acerca del reloj > Software** y toca 5 veces **Versión de software** para activar el modo desarrollador.
2. En **Ajustes > Opciones de desarrollador** activa **Depuración ADB** y **Depuración por Wi-Fi**. Anota la IP y el puerto que aparecen.
3. En la computadora (con [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools)):
   ```
   adb pair IP:PUERTO_DE_EMPAREJAMIENTO
   adb connect IP:PUERTO
   adb install wear-debug.apk
   ```
4. En el teléfono, abre Pétalo > **Ajustes > Galaxy Watch y Samsung Health** y activa **Sincronizar con el reloj**.
5. En el reloj, mantén presionada la esfera para agregar la complicación, o desliza para agregar el mosaico **Pétalo: ciclo**.

Las dos apps deben venir de la misma compilación (el mismo .zip), porque comparten la firma.

## Actualizar sin perder datos

Cada compilación de GitHub firma las apps con una llave temporal nueva. Android solo acepta una actualización firmada con la misma llave, así que hay dos caminos:

**Camino rápido (sin configurar nada):** antes de instalar una versión nueva, en Pétalo ve a **Ajustes > Guardar respaldo**. Desinstala Pétalo, instala el APK nuevo y usa **Restaurar respaldo**.

**Camino cómodo (una sola vez):** crea una llave fija y guárdala como secreto del repositorio. Desde una computadora con Java:

```
keytool -genkeypair -v -keystore petalo.jks -alias petalo -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 petalo.jks > petalo.b64
```

En GitHub: **Settings > Secrets and variables > Actions > New repository secret** y crea estos cuatro:

| Nombre | Valor |
|---|---|
| `PETALO_KEYSTORE` | el contenido de `petalo.b64` |
| `PETALO_KEYSTORE_PASSWORD` | la contraseña de la llave |
| `PETALO_KEY_ALIAS` | `petalo` |
| `PETALO_KEY_PASSWORD` | la contraseña de la llave |

Desde ahí todas las compilaciones usan la misma firma y se puede actualizar encima. Guarda `petalo.jks` en un lugar seguro y no lo subas al repositorio. La primera vez con la llave fija hay que hacer el camino rápido una última vez.

## Cómo está hecho

```
core/   Kotlin puro: modelos, predicciones, calendario, comandos, informe, protocolo del reloj (con pruebas)
app/    Teléfono: Jetpack Compose + Material 3
wear/   Reloj: Compose para Wear OS, Tiles y complicaciones
```

Capas y patrones:
- **Datos:** `JsonFileDataSource` (archivo privado con AtomicFile) y `CycleRepository` (patrón Repository).
- **Dominio:** `CycleFacade` (patrón Facade) coordina el repositorio, predicciones, recordatorios, respaldos, Health Connect y el reloj.
- **Gestores:** `ReminderScheduler`, `BackupManager`, `HealthConnectManager`, `WearSyncManager`.
- **Fábricas:** `NotificationFactory`, `TipFactory`, `PetaloViewModelFactory`, `WatchAction.toCommand()`.
- **Núcleo:** Strategy (`PredictionStrategy`), Command (`CycleCommand`), Builder (`DoctorReportBuilder`).
- **Interfaz:** MVVM con `StateFlow`, componentes reutilizables, accesibilidad (descripciones, encabezados, tamaños táctiles de 44 dp o más).

Cómo predice: promedia los últimos 6 ciclos válidos (de 21 a 45 días, sin los marcados como atípicos). La ovulación se estima 14 días antes de la próxima regla y los días fértiles van de 5 días antes a 1 día después.

## Compilar en la computadora

Con Android Studio (Ladybug o más nuevo) abre la carpeta y ejecuta `app` o `wear`. Desde la terminal:

```
./gradlew :core:test assembleDebug
```
