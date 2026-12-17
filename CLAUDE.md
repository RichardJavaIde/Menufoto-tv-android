# CLAUDE.md — MenuFoto TV (app Android)

Memoria del proyecto. Léelo antes de tocar código. Idioma de trabajo: español.

## 1. Qué es

App Android mínima que abre la pantalla de **Modo TV** de MenuFoto (`https://<cliente>/tv/<token>`) a pantalla completa dentro de un **WebView**. Sustituye al navegador de Downloader (que dibuja un puntero rojo encima de la publicidad). Debe funcionar en **Fire TV, Android TV y cualquier Android** (cajas genéricas, tablets) y arrancar sola al encender el aparato.

Toda la lógica del reproductor (diapositivas, ofertas, sin conexión, ETag, latido) vive en la app web (`../menu-digital-visual`, ver su `CLAUDE.md`). Esta app **no** duplica esa lógica.

- Paquete / applicationId: `menufoto.tv` (no se puede cambiar una vez publicado).
- Kotlin, vistas XML (sin Compose), AGP 9 (Kotlin integrado), `minSdk 23`, `targetSdk 37`.
- Fire TV de pruebas: Stick 4K 2.ª gen, Fire OS 8.1 (= Android 11).

## 2. Plan por fases

1. **Base** (hecha): WebView a pantalla completa, inmersivo, pantalla siempre encendida, lanzadores `LAUNCHER` + `LEANBACK_LAUNCHER`, banner provisional. URL fija `https://testmenu.devfitt.com/tv/1` (cliente de pruebas).
2. **Configuración** (hecha y probada en Raspberry Pi 4 con Android 16; pendiente en Fire TV): `SetupActivity` en el primer arranque; URL en SharedPreferences (`TvConfig`), solo `https://…/tv/<token>` con el token validado con el mismo patrón que la app web. Acceso oculto desde MainActivity: Menú mantenido 5 s o OK ×7 en menos de 3 s. Detalle completo en `README.md`.
3. **Robustez** (hecha y probada en Pi): reintento cada **15 s** si falla la página principal (error de red o 5xx; no en 4xx); `onRenderProcessGone` → `recreate()`; Atrás bloqueado; si el WebView es < 111 (leído del user agent) se muestra un aviso y no se carga.
4. **Arranque automático** (hecho y probado en Pi; pendiente en Fire TV; el modo HOME y abrir el ajuste automáticamente quedan descartados por ahora, por decisión de Richard): `BootReceiver` de `BOOT_COMPLETED` y `QUICKBOOT_POWERON`; el estado del permiso y el botón para activarlo están en SetupActivity; MainActivity es `singleTask`. En Android 10+ requiere el permiso "Mostrar sobre otras apps" (`SYSTEM_ALERT_WINDOW`); en Fire TV puede requerir `adb shell appops set menufoto.tv SYSTEM_ALERT_WINDOW allow`. La app debe abrirse una vez tras instalarla. Opción extra: registrarse como pantalla de inicio (HOME) para cajas genéricas.
5. **Entrega**: 5.1 git, 5.2 marca, 5.3 versión 1.0.0 y 5.4 firma están hechas; la APK release está probada en la Pi y en el Fire TV. La 5.5 (R2 + código de Downloader) está pospuesta y por ahora se usa Google Drive. 5.6: `INSTALACION-CLIENTE.md` (de usted, soporte Duran41001@gmail.com, código `XXXXX` pendiente) e `INSTALACION-TECNICO.md`.

## 3. Archivos

| Archivo | Para qué |
| --- | --- |
| `app/src/main/AndroidManifest.xml` | Permisos, lanzadores, banner, orientación, `configChanges` |
| `app/src/main/java/menufoto/tv/MainActivity.kt` | Entrada: TV o configuración; WebView, pantalla completa, acceso oculto |
| `app/src/main/java/menufoto/tv/SetupActivity.kt` | Pantalla de configuración |
| `app/src/main/java/menufoto/tv/TvConfig.kt` | Guardar, leer y validar la URL |
| `app/src/main/java/menufoto/tv/BootReceiver.kt` | Arranque automático; `canAutoStart()` |
| `app/src/main/res/layout/activity_main.xml` | Solo el WebView |
| `app/src/main/res/layout/activity_setup.xml` | Diseño de la configuración |
| `app/src/main/res/drawable/{button_tv,input_tv}.xml`, `res/color/button_tv_text.xml` | Resaltado de foco para el control remoto |
| `app/src/main/res/drawable-xhdpi/banner.png` | Banner 320×180 (Android TV / Fire TV), generado desde `marca/` |
| `marca/` | Logo original, `icono-1024.png` (fuente para Image Asset Studio, fondo `#F8FBFD`) y `banner-320x180.png` |
| `app/src/main/res/values*/themes.xml` | Tema sin barra con fondo negro |

## 4. Probar

- Emulador: Device Manager → crear un dispositivo **Television (1080p)** → Run.
- Fire TV: Opciones de desarrollador → Depuración ADB; luego `adb connect <IP>:5555` y Run desde Android Studio (el Fire TV aparece como dispositivo).

## 5. Convenciones

- Cambios pequeños y verificables; que compile (Build → Make Project) antes de entregar.
- Textos de interfaz en español.
- Richard aprueba el plan antes de cualquier cambio de código.
- Mantener `README.md` al día en cada fase (estado, decisiones, pruebas).
- Firma release: `app/build.gradle.kts` lee `keystore.properties` (gitignored, con las contraseñas). **Nunca leer ni mostrar ese archivo**; la plantilla es `keystore.properties.example`. La llave está en `../llaves/menufoto-tv.jks`. Generar con `.\gradlew assembleRelease` y verificar con `apksigner` que diga `CN=MenuFoto`.
- Usar `AppCompatButton` (no `Button`) para fondos propios; evitar atributos de API 26+ en layouts (`paddingHorizontal`, etc.) porque `minSdk` es 23.
