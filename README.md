# 🌸 Pétalo

Diario del ciclo y de la salud de la mujer para Android y relojes Wear OS. Es gratis, rosa, animado y privado.

- **Sin internet:** la app no tiene permiso de internet, así que Android no la deja enviar datos.
- **Sin cuentas, sin anuncios y sin analíticas.** Todo se guarda en el teléfono.
- **Opcional:** PIN y huella, respaldo en un archivo que tú eliges, y "Borrar todo".

> Las fechas son estimaciones. Pétalo no diagnostica, no receta y no sirve como anticonceptivo. Da información general con fuentes y avisa cuándo conviene ir al médico.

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

**Salud de la mujer (opcional, por áreas)**
- En Ajustes > Áreas de salud se encienden solo las que ella quiera. Vienen activas dolor de cabeza y sangrado. El Diario muestra únicamente las áreas encendidas, para que siga siendo fácil.
- Dolor de cabeza y migraña (nivel, aura, desencadenantes y resumen de 3 meses), sangrado fuera de la regla, dolor pélvico por zonas, flujo vaginal, retención de líquidos e hinchazón, anticonceptivo y medicinas, chequeos (Papanicolaou, mamografía y otros), autoexploración de mama, prueba de ovulación y embarazo (semana, trimestre y señales de alarma).
- Pestaña **Mi salud**: señales para comentar con el médico (con nivel: urgente, pronto o en tu próxima cita), lecturas cortas y la lista de fuentes.
- Cada texto médico muestra su fuente con año: OMS, ACOG, NHS, CDC y NICE. Las páginas web llevan «consultado en 2026» y las guías su año de publicación.
- Si ella marca algo que necesita atención el mismo día (por ejemplo, sangrado muy fuerte o dolor de cabeza con aura de golpe), el Diario lo dice arriba con calma.
- El informe para el médico incluye las nuevas áreas y las señales con su fuente.
- Recordatorios de salud aparte (anticonceptivo, chequeos y autoexploración). Nunca se ven con la pantalla bloqueada.
- Recordatorios para cuidarse (opcionales): agua, comida, moverse, respirar, pausas y consejos para el estrés del trabajo, con fuente. Por defecto llegan a horas espontáneas dentro de su horario despierta; también hay horario fijo.
- Artículo "Estrés del trabajo y de emprender" en Mi salud, con fuentes del NHS y la OMS.
- Presión arterial en el Diario (sección Más): la alta, la baja y el pulso, con su categoría al instante. Si Samsung Health u otro tensiómetro guarda la presión en Health Connect y ella da el permiso, se pasa sola al Diario sin pisar lo que escribió a mano. En Mi salud hay una gráfica desde la primera lectura y entra en el informe para el médico. Avisos: más de 180/120 (urgente, con los síntomas que piden ir a emergencias), 140/90 o más en el embarazo (preeclampsia), varias lecturas de 130/80 o más y presión baja con mareo. Artículo con rangos, lo distinto en las mujeres y cuándo consultar. Fuentes: CDC, NHS, Heart and Stroke Foundation, Mayo Clinic. No diagnostica.
- Síntomas autoinmunes en la misma tarjeta de síntomas del Diario (cansancio que no mejora al descansar, articulaciones dolorosas, hinchadas o rígidas al despertar, dolor muscular, ronchas con el sol, fiebre baja, caída de cabello, ojos y boca secos, llagas, dedos que cambian de color con el frío, ganglios, hormigueo, mente nublada, pérdida de peso y dolor en el pecho). En Mi salud se ven en una gráfica día por día desde el primer registro, entran en el informe para el médico, hay un artículo con cuándo consultar y un aviso si se repiten. Fuentes: Office on Women's Health (EE. UU.), NHS (lupus y artritis reumatoide) y Johns Hopkins Medicine. No diagnostica.
- Ululette, la gatita calicó con su bufanda roja, se sienta en la esquina de abajo de todas las pantallas y reacciona a lo que ella anota (ánimo, dolor, regla, sueño). De noche se duerme. Es pequeña, se vuelve casi transparente al desplazar y se puede ocultar en Ajustes. Sus imágenes vienen del proyecto Ululette (`app/src/main/assets/ululette`).

**Mensajes especiales de Christopher 💌**
- Una tarjeta en Inicio con un mensaje que cambia según el día: regla, dolor, síntomas autoinmunes, ánimo bajo, días buenos y cualquier día. Son 84.
- Opcional: un aviso cada pocos días a la hora que ella elija. El aviso nunca se ve con la pantalla bloqueada.
- Para editarlos, abre `app/src/main/assets/mensajes_para_ella.txt`. Cada línea es un mensaje y va dentro de su sección (`[regla]`, `[dolor]`, `[sintomas]`, `[animo_bajo]`, `[dia_bueno]`, `[cualquier_dia]`). Las líneas que empiezan con `#` son notas y `de:` es la firma. Al subir el cambio, Actions compila la app nueva.

**Galaxy Watch 4 en adelante (Wear OS 3+)**
- App con el anillo del ciclo y botones rápidos: empezó o terminó la regla, pastilla, ánimo, dolor, dolor de cabeza y flujo.
- Mosaico (Tile) que se ve al deslizar desde la esfera.
- Complicación con el día del ciclo para poner dentro de la esfera.
- Lo que se registra en el reloj se guarda en el teléfono.

## Relojes compatibles

- **Con app de Pétalo:** relojes con Wear OS 3 o más nuevo, como Galaxy Watch 4 en adelante, Pixel Watch y otros Wear OS 3+.
- **Solo datos por Health Connect:** Garmin, Fitbit, Xiaomi (Mi Fitness), Amazfit (Zepp), Withings, Oura, Whoop, Polar y Coros, si su app oficial comparte con Health Connect. Pétalo lee esos datos en el teléfono.
- **Sin confirmar:** Huawei. **No compatible:** Apple Watch (no funciona con Android).

## Privacidad y Costa Rica

- Al abrir la app por primera vez se pide el consentimiento informado (Ley 8968 de protección de datos personales). Si ella no acepta, se borra todo.
- Los datos se quedan en el teléfono y en el reloj. Ella puede exportarlos o borrarlos cuando quiera.
- Pétalo es una herramienta de información y bienestar, no un dispositivo médico. El reglamento RTCR 505:2022 aplica a equipo biomédico.
- Si algún día se vende o se publica para más gente, conviene consultarlo con un abogado, con la PRODHAB y con el Ministerio de Salud.

## Cómo bajar los APK

Enlaces directos a la última versión (sirven desde el celular):

- Teléfono: https://github.com/Christopherge0/appAndres/releases/download/apk-ultima/petalo-telefono.apk
- Reloj: https://github.com/Christopherge0/appAndresRelog/releases/download/apk-ultima/petalo-reloj.apk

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
