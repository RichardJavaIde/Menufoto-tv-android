# MenuFoto TV — App Android

App Android que muestra la pantalla de **Modo TV** de MenuFoto (`https://<restaurante>/tv/<pantalla>`) a pantalla completa en un televisor, para publicidad dentro del local: ofertas, platos más pedidos, categorías y galerías de fotos.

Funciona en **Fire TV**, **Android TV** y **cualquier aparato Android** (cajas TV Box genéricas, tablets).

---

## Índice

1. [Por qué existe esta app](#1-por-qué-existe-esta-app)
2. [Cómo funciona](#2-cómo-funciona)
3. [Estado del proyecto (fases)](#3-estado-del-proyecto-fases)
4. [Requisitos](#4-requisitos)
5. [Configurar la pantalla](#5-configurar-la-pantalla)
6. [Acceso oculto para cambiar la dirección](#6-acceso-oculto-para-cambiar-la-dirección)
7. [Desarrollo: compilar y probar](#7-desarrollo-compilar-y-probar)
8. [Conectar un Fire TV por ADB](#8-conectar-un-fire-tv-por-adb)
9. [Estructura del proyecto](#9-estructura-del-proyecto)
10. [Decisiones técnicas](#10-decisiones-técnicas)
11. [Solución de problemas](#11-solución-de-problemas)
12. [Ideas a futuro](#12-ideas-a-futuro)

---

> **Guías de instalación:** [para el cliente](INSTALACION-CLIENTE.md) · [para el técnico](INSTALACION-TECNICO.md)

## 1. Por qué existe esta app

Antes, la pantalla de TV se abría con el navegador de la app **Downloader** en el Fire TV. Ese navegador dibuja un **puntero rojo (círculo)** encima de la página para poder moverse con el control remoto. El puntero lo dibuja la propia app Downloader, por encima de la página web, así que **la página no puede ocultarlo** (el `cursor-none` de la app web solo funciona en navegadores de PC).

Una app propia con un **WebView** (un navegador incrustado, sin barras ni botones) no tiene puntero, y además permite:

- pantalla siempre encendida;
- arranque automático al encender el aparato (fase 4);
- configurar la dirección de cada cliente sin tocar código;
- un ícono con la marca MenuFoto en el menú del televisor.

## 2. Cómo funciona

```
Encender / abrir la app
        │
        ▼
  MainActivity ──¿hay dirección guardada?──No──► SetupActivity (escribir la dirección)
        │ Sí                                              │ Guardar y abrir
        ▼                                                 │
  WebView a pantalla completa  ◄──────────────────────────┘
  con https://<restaurante>/tv/<pantalla>
```

- **La app no tiene lógica de publicidad.** Todo (diapositivas, ofertas, horarios, efectos, funcionamiento sin conexión, actualización con ETag, latido "En línea") lo hace la app web de MenuFoto (`../menu-digital-visual`). La app Android solo la muestra limpia.
- Lo que se cambia en el **panel de administración** de MenuFoto aparece solo en la TV, sin reinstalar nada.

## 3. Estado del proyecto (fases)

| Fase | Contenido | Estado |
| --- | --- | --- |
| 1. Base | WebView a pantalla completa, modo inmersivo, pantalla siempre encendida, aparece en el menú de Fire TV / Android TV / Android | ✅ Hecha y probada en Fire TV |
| 2. Configuración | Pantalla para escribir la dirección, validación, acceso oculto para cambiarla | ✅ Hecha y probada en Raspberry Pi 4 (pendiente de probar en Fire TV) |
| 3. Robustez | Reintento cada 15 s si la página no carga, recarga si el WebView se cae, Atrás no cierra la app, aviso si el WebView es demasiado viejo | ✅ Hecha y probada en Raspberry Pi 4 (pendiente en Fire TV) |
| 4. Arranque automático | Abrirse sola al encender el aparato | ✅ Hecha y probada en Raspberry Pi 4 (pendiente en Fire TV) |
| 5. Entrega | Git (5.1), ícono y banner de marca (5.2), versión (5.3), APK firmada (5.4), descarga con R2 + código de Downloader (5.5), guía de instalación (5.6) | 🔄 En curso: 5.1–5.4 hechas (APK 1.0.0 firmada, probada en Pi y Fire TV). 5.5 pospuesta: por ahora la APK se reparte desde Google Drive. 5.6 hecha (falta poner el código de descarga real en lugar de `XXXXX`) |

## 4. Requisitos

**Aparato donde se instala**

- Android **6.0 o superior** (`minSdk 23`). Incluye Fire TV con Fire OS 6, 7 y 8.
- **WebView 111 o superior.** La app web usa Next.js 16 y CSS moderno (`container-type`), que no funcionan en motores más viejos. Los Fire TV lo actualizan solos; muchas cajas baratas **no**.
- Conexión a internet.

> ⚠️ Las cajas TV Box baratas a menudo **falsean la versión de Android** en Ajustes. Para ver la real: `adb shell getprop ro.build.version.sdk` (24 = Android 7.0, 28 = Android 9) y la del WebView con `adb shell dumpsys webviewupdate`.

**Aparatos probados**

| Aparato | Android real | WebView | Resultado |
| --- | --- | --- | --- |
| Fire TV Stick 4K (2.ª gen) | Fire OS 8.1 (Android 11) | Actual | ✅ APK release 1.0.0 instalada con Downloader (enlace de Google Drive) funciona |
| Raspberry Pi 4 Model B (compilación tablet) | Android 16 | Actual | ✅ Fases 1 a 4 funcionan, incluido el arranque automático (con teclado: Enter = OK, tecla Menú = Menú) |
| TV Box genérica "TVBOX" (dice Android 9) | **Android 7.0** (SDK 24) | **52** (2016) | ❌ WebView demasiado viejo para Next.js 16 |

**Para desarrollar**

- Android Studio (probado con 2026.2.3).
- Fire TV o emulador de Android TV.

## 5. Configurar la pantalla

La primera vez que se abre la app aparece **"Configurar MenuFoto TV"**:

1. Seleccionar el campo de texto con las flechas y pulsar **OK** → aparece el teclado en pantalla.
2. Escribir la dirección de la pantalla tal como aparece en el panel de MenuFoto, sección **TV**. Ejemplo:
   `https://mirestaurante.com/tv/pantalla-1`
3. Pulsar **Guardar y abrir** (o el botón "Listo" del teclado).

La dirección queda guardada en el aparato. En los siguientes arranques la app abre directamente la pantalla de TV.

**Reglas de validación** (si no se cumplen, sale un mensaje en rojo):

| Regla | Mensaje |
| --- | --- |
| No puede estar vacía | "Escribe la dirección de la pantalla." |
| Debe empezar por `https://` | "La dirección debe empezar por https://" |
| Debe tener un dominio (con punto) | "La dirección no tiene un dominio válido…" |
| La ruta debe ser `/tv/<pantalla>` (letras, números, `-` o `_`, máx. 64) | "La dirección debe tener el formato https://…/tv/…" |

Antes de guardar se quitan los espacios y la barra final (`/`), para guardar siempre la dirección igual. El patrón de `<pantalla>` es el mismo con el que la app web valida el enlace (`^[A-Za-z0-9_-]{1,64}$`).

Solo se aceptan direcciones **https** (todos los clientes usan HTTPS y Android bloquea `http` por seguridad).

## 6. Acceso oculto para cambiar la dirección

Para que un empleado o cliente no desconfigure la pantalla por accidente, no hay ningún botón visible. Hay dos formas de abrir la configuración mientras se ve la TV:

| Forma | Cómo | Para qué aparatos |
| --- | --- | --- |
| **Menú 5 s** | Mantener pulsado el botón **Menú (≡)** del control durante 5 segundos | Fire TV y controles con botón Menú |
| **OK ×7** | Pulsar **OK** (botón central) **7 veces seguidas** en menos de 3 segundos | Cualquier control remoto (algunas cajas genéricas no tienen Menú) |

Al entrar así, la dirección actual aparece ya escrita y hay un botón **Cancelar** para volver a la TV sin cambiar nada. Al guardar una dirección nueva, la TV se recarga con ella.

Para **borrar la configuración por completo** (como si fuera una instalación nueva): Configuración del aparato → Aplicaciones → MenuFoto TV → **Borrar datos**, o por ADB (ver sección 8).

## 6.1 Robustez (fase 3)

La app se recupera sola de los problemas típicos de un local:

| Situación | Qué hace la app |
| --- | --- |
| No hay internet al abrir (p. ej. tras un corte de luz, el aparato arranca antes que el router) | Muestra "Sin conexión con MenuFoto. Reintentando cada 15 segundos…" y reintenta sola cada 15 s. Al cargar, el aviso desaparece. |
| El servidor responde con error 5xx (p. ej. mientras se reinicia el contenedor en Coolify) | Igual: aviso y reintento cada 15 s. |
| El servidor responde 4xx (enlace que no existe) | No reintenta: la app web muestra su propio mensaje ("Enlace no válido"). |
| Se cae el proceso que dibuja la página (poca memoria) | Recrea el WebView y recarga, sin cerrar la app (Android 8+). |
| Alguien pulsa Atrás (o Esc en un teclado) | No pasa nada. Para salir de la app: botón Inicio. |
| El WebView del aparato es menor que la versión 111 | No carga la página y muestra un aviso con la versión encontrada y cómo solucionarlo. |

**Importante:** solo se vigila la carga de la **página principal**. Las consultas que hace el reproductor cada vuelta (`/api/tv/<token>` con ETag, imágenes) las sigue manejando la app web, que ya funciona sin conexión con lo descargado.

## 6.2 Arranque automático (fase 4)

Cuando el aparato termina de encender, Android avisa a la app (`BOOT_COMPLETED`) y esta abre la pantalla de TV sola.

**Requisitos:**

1. Tener una dirección configurada.
2. Haber abierto la app **al menos una vez** después de instalarla (hasta entonces Android no le entrega el aviso).
3. En **Android 10 o superior** (incluye Fire TV con Fire OS 8), Android no deja abrir pantallas en segundo plano salvo que la app tenga el permiso **"Mostrar sobre otras apps"**.

**Cómo activar el permiso:** en la pantalla de configuración hay una sección **Arranque automático** que muestra si está *Activado* o *Desactivado*. Si está desactivado, el botón **Activar arranque automático** abre el ajuste de Android: activar MenuFoto TV en la lista y volver.

Algunos aparatos (como **Fire TV**) ocultan ese ajuste. Entonces la app lo indica y el permiso se da una sola vez desde la PC:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s 192.168.X.X:5555 shell appops set menufoto.tv SYSTEM_ALERT_WINDOW allow
```

En Android 9 o anterior no hace falta permiso: siempre aparece *Activado*.

## 7. Desarrollo: compilar y probar

1. Abrir la carpeta `menufoto-tv-android` en Android Studio.
2. **Build → Make Project** para compilar y ver errores.
3. Elegir el dispositivo (emulador o Fire TV) en la lista junto al botón ▶ y pulsar **Run ▶**: compila, instala y abre la app.

**Emulador de Android TV:** Device Manager → **+** → **Television** → *Television (1080p)* → elegir una imagen del sistema → Finish.

**Checklist de prueba de la fase 2:**

- [ ] Borrar datos de la app → al abrirla aparece la configuración (sin botón Cancelar).
- [ ] Una dirección mal escrita muestra el mensaje de error correspondiente.
- [ ] Una dirección correcta abre la TV.
- [ ] Cerrar y abrir la app → va directa a la TV.
- [ ] Menú 5 s → abre la configuración con la dirección escrita.
- [ ] OK ×7 → abre la configuración.
- [ ] Cancelar → vuelve a la TV sin cambios.
- [ ] Cambiar la dirección → la TV se recarga con la nueva.

**Checklist de prueba de las fases 3 y 4:**

- [ ] Sin red al abrir la app → aviso "Sin conexión…"; al reconectar, carga sola en ≤ 15 s.
- [ ] Dirección `https://noexiste.devfitt.com/tv/1` → aviso y reintento (no la página de error de Chrome). Luego volver a la dirección buena.
- [ ] Atrás / Esc en la TV → no pasa nada.
- [ ] Caja con WebView viejo (TV Box Android 7) → aviso con "versión 52".
- [ ] Configuración → sección Arranque automático: *Desactivado* → botón → conceder permiso → al volver dice *Activado*.
- [ ] Reiniciar el aparato (`adb reboot`) → la app se abre sola al terminar de encender.
- [ ] Abrir la app desde el menú cuando ya está abierta → no se duplica.
- [ ] Lo anterior sigue igual: la TV carga, pasan las diapositivas, funciona el acceso oculto.

## 7.1 Publicar una versión (APK firmada)

**La llave de firma** (`menufoto-tv.jks`) es lo más importante del proyecto después del código:

- Android solo instala una actualización **encima** de la app si está firmada con **la misma llave**. Si la llave se pierde, cada cliente tendría que desinstalar la app y volver a configurar cada TV.
- Ubicación: `C:\Users\r\Documents\MenuFoto\llaves\menufoto-tv.jks` (**fuera** del proyecto; además `.gitignore` bloquea `*.jks`).
- Copia de seguridad en un segundo sitio (R2, USB o Google Drive) y contraseñas en un gestor de contraseñas.
- La app que instala **Run ▶** va firmada con una llave de **depuración** distinta: para pasar de esa a la APK release (o al revés) hay que **desinstalar** primero (se pierden la dirección y el permiso de arranque).

**Huella de la llave oficial** (dato público: sirve para comprobar que una APK es la auténtica). `apksigner verify --print-certs` debe mostrar:

```
Signer #1 certificate DN: C=DO, O=DevFitt, CN=MenuFoto
Signer #1 certificate SHA-256 digest: bd9682a328f504e2ba68089f775ff260901ef7d1cf72f1072f3988d40f2145d9
```

**Configurar la firma (una sola vez por PC):**

La firma se configura en `app/build.gradle.kts`, que lee los datos de la llave del archivo **`keystore.properties`** en la raíz del proyecto. Ese archivo tiene las contraseñas, así que **no va a git** (está en `.gitignore`).

1. Copiar `keystore.properties.example` como `keystore.properties`.
2. Escribir en la copia las contraseñas reales (ruta con `/`; si una contraseña tiene `\`, escribirla doble `\\`).
3. Si no existe `keystore.properties`, el proyecto compila igual para **Run ▶**, pero la APK release sale sin firmar (`app-release-unsigned.apk`).

> No se usa el asistente *Generate Signed App Bundle or APK*: en esta versión de Android Studio no deja seleccionar la variante (error "Please select the build variants to build and sign").

**Pasos para cada versión nueva:**

1. En `app/build.gradle.kts`, **subir `versionCode`** (1 → 2 → 3…) y actualizar `versionName` (p. ej. `1.0.0` → `1.0.1` para arreglos, `1.1.0` para funciones nuevas).
2. Generar la APK firmada, de una de estas dos formas:
   - Android Studio: **Build → Generate App Bundles or APKs → Generate APKs** (con la variante *release* activa en el panel *Build Variants*), o
   - PowerShell, en la carpeta del proyecto: `.\gradlew assembleRelease`
3. La APK queda en `app\build\outputs\apk\release\app-release.apk` (git la ignora).
   - Si el archivo se llama `app-release-unsigned.apk`, falta `keystore.properties` (ver abajo).
   - Comprobar con qué llave está firmada (debe decir `CN=MenuFoto`, **no** `CN=Android Debug`):
     ```powershell
     $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
     $bt = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" -Directory | Sort-Object Name -Descending | Select-Object -First 1
     & "$($bt.FullName)\apksigner.bat" verify --print-certs app\build\outputs\apk\release\app-release.apk
     ```
4. **Probar la APK release** antes de repartirla: la versión release optimiza el código (R8) y puede comportarse distinto. Instalar con:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s <IP:PUERTO> install -r app\build\outputs\apk\release\app-release.apk
   ```
   y repetir lo esencial: carga la TV, configuración, acceso oculto, arranque automático.
5. Commit + etiqueta de git (`git tag v1.0.0` y `git push --tags`), y subir la APK a la dirección de descarga (sección 5.5, pendiente).

| Versión | versionCode | Fecha | Cambios |
| --- | --- | --- | --- |
| 1.0.0 | 1 | 2026-12-17 | Primera versión: fases 1 a 4 + marca |

## 8. Conectar un Fire TV por ADB

ADB (*Android Debug Bridge*) permite instalar y controlar la app desde la PC por Wi-Fi.

**En el Fire TV (una sola vez):**

1. Configuración → **Mi Fire TV** → **Acerca de** → pulsar **7 veces** sobre el nombre del dispositivo (activa las Opciones de desarrollador; en Fire OS 8 están ocultas).
2. Mi Fire TV → **Opciones de desarrollador** → **Depuración ADB: Activado**.
3. Anotar la IP: Mi Fire TV → Acerca de → **Red**.

**En la PC (PowerShell):**

```powershell
# Conectar (cambiar la IP). La primera vez aparece en la TV "¿Permitir depuración?" → Permitir siempre.
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" connect 192.168.X.X:5555

# Ver aparatos conectados: debe decir "device" (si dice "unauthorized", falta aceptar en la TV)
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices

# Borrar los datos de la app (simula instalación nueva)
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s 192.168.X.X:5555 shell pm clear menufoto.tv
```

> En PowerShell el `&` del principio es obligatorio: le dice que el texto entre comillas es un programa a ejecutar. Sin él sale el error "Token 'connect' inesperado".

Cuando el Fire TV está conectado, aparece en la lista de dispositivos de Android Studio y se instala con **Run ▶**.

## 9. Estructura del proyecto

```
menufoto-tv-android/
├── README.md                  ← este archivo
├── INSTALACION-CLIENTE.md     ← guía para el cliente (solo control remoto, trato de usted)
├── INSTALACION-TECNICO.md     ← guía para el técnico (ADB, permisos, checklist en el local)
├── keystore.properties.example ← plantilla de la firma (la copia real NO va a git)
├── CLAUDE.md                  ← memoria del proyecto para Claude Code
├── marca/                    ← logo original, ícono 1024×1024 y banner 320×180 (fuentes de la marca)
└── app/src/main/
    ├── AndroidManifest.xml    ← permisos, lanzadores TV/Android, pantallas registradas
    ├── java/menufoto/tv/
    │   ├── MainActivity.kt    ← entrada: decide TV o configuración; WebView; acceso oculto
    │   ├── SetupActivity.kt   ← pantalla de configuración + estado del arranque automático
    │   ├── TvConfig.kt        ← guardar/leer/validar la dirección (SharedPreferences)
    │   └── BootReceiver.kt    ← arranque automático al encender
    └── res/
        ├── layout/
        │   ├── activity_main.xml   ← solo el WebView
        │   └── activity_setup.xml  ← diseño de la configuración
        ├── drawable/
        │   ├── (drawable-xhdpi/banner.png ← banner 320×180 de Android TV y Fire TV)
        │   ├── button_tv.xml       ← fondo de botón con resaltado de foco
        │   └── input_tv.xml        ← fondo del campo de texto con resaltado de foco
        ├── color/button_tv_text.xml ← color del texto del botón según foco
        └── values/
            ├── strings.xml         ← todos los textos en español
            └── themes.xml          ← tema sin barra y fondo negro
```

## 10. Decisiones técnicas

| Decisión | Por qué |
| --- | --- |
| **WebView** en vez de reescribir el reproductor en Android | La app web ya hace todo; un solo código que mantener. Lo que cambia en el panel llega solo a las TV. |
| **Kotlin + vistas XML**, sin Compose | App pequeña y ligera; las plantillas "Television" de Android Studio usan Compose y pesan más sin aportar nada aquí. |
| Paquete **`menufoto.tv`** | Identificador único de la app. No se puede cambiar una vez publicada. |
| **`minSdk 23`** (Android 6) | Cubre casi todos los Fire TV y cajas actuales. Los Fire TV de 1.ª gen (Fire OS 5) quedan fuera, y su WebView no soporta Next.js 16 de todos modos. |
| Lanzadores **`LAUNCHER` + `LEANBACK_LAUNCHER`** | `LAUNCHER` = menú de Android normal; `LEANBACK_LAUNCHER` = menú de Android TV / Fire TV. Con los dos, una sola APK para todos. |
| `touchscreen` y `leanback` con **`required="false"`** | Que se pueda instalar tanto en TV (sin táctil) como en aparatos que no son TV. |
| **`configChanges`** en MainActivity | Si cambia la resolución u orientación, Android recrearía la pantalla y la página se recargaría. Así sigue sin cortes. |
| **`FLAG_KEEP_SCREEN_ON`** | La pantalla nunca se apaga ni salta el protector mientras la app está abierta (sustituye al wake lock web, que Silk puede no soportar). |
| **MainActivity es siempre la entrada** | Ella decide si mostrar TV o configuración. El arranque automático (fase 4) siempre abrirá MainActivity. |
| **SetupActivity con `exported="false"`** | Solo la propia app puede abrirla. |
| Dirección en **SharedPreferences** | Almacén simple clave/valor que sobrevive a reinicios; se borra al desinstalar o "Borrar datos". |
| Acceso oculto con **`dispatchKeyEvent`** | Recibe todas las teclas del control antes que el WebView, así se detectan las combinaciones sin que la página intervenga. |
| Menú 5 s con **`Handler.postDelayed`** | Empieza una cuenta al pulsar y se cancela al soltar; no depende de que el control envíe "repeticiones" de tecla (varía entre controles). |
| **`AppCompatButton`** en vez de `Button` | Con el tema Material3, `<Button>` se convierte en MaterialButton e ignora el fondo personalizado con resaltado de foco. |
| **Resaltado de foco** (borde azul / fondo blanco) | En una TV no hay ratón: uno se mueve con las flechas y necesita ver qué está seleccionado. |
| Solo **https** | Todos los clientes usan HTTPS; Android bloquea `http` por defecto. |
| Reintento solo si falla la **página principal** (`isForMainFrame`) | Las consultas del reproductor (ETag, imágenes) ya tienen su propia lógica sin conexión en la app web; no hay que interferir. |
| Reintentar en **5xx** pero no en **4xx** | 5xx = servidor caído o reiniciándose (se arregla solo); 4xx = enlace mal (reintentar no sirve, la app web ya lo explica). |
| Reintento cada **15 s** | Elegido por Richard: recupera rápido tras un corte sin saturar el servidor. |
| Versión del WebView leída del **user agent** (`Chrome/NN`) | Funciona en todas las versiones de Android (la API oficial solo existe desde Android 8). Mínimo **111** por Next.js 16. |
| `onRenderProcessGone` → `recreate()` | Si el motor de la página muere, se crea la pantalla de nuevo en lugar de cerrar la app. |
| Atrás bloqueado con `OnBackPressedDispatcher` | Forma actual recomendada por Android (el antiguo `onBackPressed` está obsoleto). |
| **`BootReceiver`** con `exported="true"` | Necesario para recibir el aviso del sistema; `BOOT_COMPLETED` es protegido, ninguna otra app puede falsificarlo. También escucha `QUICKBOOT_POWERON` (algunas cajas). |
| Permiso **"Mostrar sobre otras apps"** | Es la excepción que Android 10+ da para abrir pantallas desde segundo plano. |
| MainActivity con **`launchMode="singleTask"`** | Si la app ya está abierta (por el arranque) y alguien la abre desde el menú, no se crea una segunda copia. |

## 11. Solución de problemas

| Problema | Causa probable / solución |
| --- | --- |
| `Token 'connect' inesperado` en PowerShell | Falta el `&` al principio del comando. |
| `cannot connect … (10060)` | La PC no llega al Fire TV: revisar que Depuración ADB esté activada, que la IP sea correcta y que PC y Fire TV estén en la misma red (no Wi-Fi de invitados). |
| `failed to authenticate` / `unauthorized` | Normal la primera vez: aceptar el aviso "¿Permitir depuración?" en la TV. |
| La IP del Fire TV cambió | Pasa tras reiniciar el router. Mirar la nueva IP y repetir `adb connect`. |
| Pantalla negra o "Enlace no válido" | La dirección está mal o la pantalla está desactivada en el panel. Abrir la configuración (Menú 5 s / OK ×7) y revisarla. |
| Aviso "Sin conexión…" que no desaparece | El aparato no tiene internet o el servidor está caído. Revisar la red; la app reintenta sola cada 15 s. |
| Aviso "navegador interno demasiado antiguo" | El WebView es menor que 111. Actualizar *Android System WebView* (Play Store o APK) o usar otro aparato. |
| La app no se abre sola al encender | Revisar: (1) que se haya abierto una vez tras instalarla, (2) que en Configuración diga *Activado*, (3) en Fire TV, dar el permiso por ADB (sección 6.2). Algunas cajas baratas bloquean el aviso de encendido. |
| En Fire TV se abre la app y luego aparece el Inicio de Amazon encima | Posible carrera al encender (el Inicio carga después). Anotarlo: se puede añadir un pequeño retraso antes de abrir la app. |

## 12. Ideas a futuro

- Configurar la dirección escaneando un **código QR** con el móvil, o con un **código corto**, en lugar de escribirla con el control remoto.
- Permiso de arranque en Fire TV **sin laptop**, con una app de ADB en un móvil Android. Sin probar (ver INSTALACION-TECNICO.md §9).
- Modo **"pantalla de inicio"** (HOME) para cajas genéricas y la Raspberry Pi: el aparato arranca directamente en MenuFoto TV, sin depender del permiso. No sirve en Fire TV (Amazon no deja cambiar su Inicio). *Descartado por ahora (decisión de Richard, 2026-12-16).*
- Abrir automáticamente el ajuste "Mostrar sobre otras apps" al guardar la dirección por primera vez (hoy se hace con el botón de la sección Arranque automático). *Descartado por ahora (decisión de Richard, 2026-12-16).*

> Nota: la app **no puede darse a sí misma** el permiso "Mostrar sobre otras apps". Android lo impide por seguridad; siempre hace falta una persona (interruptor en Ajustes) o un comando `adb` desde una PC.
