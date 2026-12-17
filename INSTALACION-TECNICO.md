# MenuFoto TV — Guía técnica de instalación

Guía para el técnico que instala MenuFoto TV en el local del cliente. Para la guía del cliente (solo control remoto), ver [`INSTALACION-CLIENTE.md`](INSTALACION-CLIENTE.md). Detalles del proyecto en [`README.md`](README.md).

---

## 1. Kit del técnico

- [ ] Laptop con **ADB** (Android SDK `platform-tools`). En la PC de desarrollo:
  ```powershell
  $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
  ```
- [ ] La **APK release firmada** de la última versión (`app-release.apk`), verificada con `apksigner` (`CN=MenuFoto`, ver README §7.1).
- [ ] La **pantalla creada y activa** en el panel de MenuFoto del cliente (sección **TV**) y su dirección completa: `https://<dominio-del-cliente>/tv/<enlace>`.
- [ ] Acceso a la **red Wi-Fi** del local (la laptop y el aparato deben estar en la **misma red**).

---

## 2. ¿El aparato sirve?

Las cajas baratas a menudo **falsean la versión de Android** en Ajustes. Antes de instalar, comprobar la versión real y la del WebView (requisito: **WebView 111 o superior**).

```powershell
& $adb -s <IP:PUERTO> shell getprop ro.build.version.sdk
& $adb -s <IP:PUERTO> shell dumpsys webviewupdate | findstr /i "Current"
```

- SDK: `23` = Android 6, `24` = 7.0, `28` = 9, `30` = 11, `36` = 16.
- Si `dumpsys webviewupdate` no da resultado (Android antiguo):
  ```powershell
  & $adb -s <IP:PUERTO> shell dumpsys package com.google.android.webview | findstr versionName
  & $adb -s <IP:PUERTO> shell dumpsys package com.android.webview | findstr versionName
  ```
- **WebView < 111 → el aparato no sirve** (la app mostrará el aviso "navegador interno demasiado antiguo"). Ejemplo real: TV Box "TVBOX" que dice Android 9 pero es Android 7.0 con WebView 52.

---

## 3. Conectar por ADB

### Fire TV y Android ≤ 10 (puerto 5555)

1. En el aparato, activar opciones de desarrollador:
   - **Fire TV:** Configuración → Mi Fire TV → Acerca de → pulsar **7 veces** sobre el nombre del dispositivo.
   - **Android TV / cajas:** Ajustes → Preferencias del dispositivo → Información → pulsar **7 veces** sobre *Número de compilación*.
2. En Opciones para desarrolladores, activar **Depuración ADB** (o *Depuración USB*; si existe, también *ADB por red*).
3. IP del aparato: Fire TV → Mi Fire TV → Acerca de → **Red**; Android → Ajustes → Red.
4. Conectar:
   ```powershell
   & $adb connect <IP>:5555
   & $adb devices
   ```
   La primera vez aparece en la TV **"¿Permitir depuración?"** → marcar *Permitir siempre desde este equipo* → Aceptar. `adb devices` debe mostrar `device` (si dice `unauthorized`, falta aceptar).

> En PowerShell el `&` delante de la ruta de `adb.exe` es obligatorio.

### Android 11 o superior (Wireless debugging)

1. Opciones para desarrolladores → **Wireless debugging** (Depuración inalámbrica) → Activar.
2. **Pair device with pairing code**: aparecen una IP:puerto de emparejamiento y un código de 6 dígitos.
   ```powershell
   & $adb pair <IP>:<PUERTO_EMPAREJAR>      # pide el código de 6 dígitos
   & $adb connect <IP>:<PUERTO_PRINCIPAL>   # el que muestra la pantalla de Wireless debugging
   ```
   Ojo: **no es el 5555**, y el puerto cambia al reiniciar.

---

## 4. Instalar la APK

```powershell
# Instalación nueva
& $adb -s <IP:PUERTO> install app-release.apk

# Actualización (conserva dirección y permiso)
& $adb -s <IP:PUERTO> install -r app-release.apk
```

Si da `INSTALL_FAILED_UPDATE_INCOMPATIBLE`: hay instalada una versión con **otra firma** (p. ej. de pruebas con Run ▶). Hay que desinstalarla primero (se pierde la configuración):

```powershell
& $adb -s <IP:PUERTO> uninstall menufoto.tv
```

Alternativa sin ADB: Downloader con el código de descarga (ver guía del cliente).

---

## 5. Configurar

1. **Abrir la app una vez** desde el menú del aparato (Android no entrega el aviso de arranque a una app que nunca se abrió).
2. Escribir la dirección de la pantalla → **Guardar y abrir**. Atajo para no escribir con el control:
   ```powershell
   & $adb -s <IP:PUERTO> shell input text "https://<dominio>/tv/<enlace>"
   ```
3. **Permiso de arranque automático** (Android 10+; en Android ≤ 9 no hace falta):
   - **Fire TV** (no tiene el ajuste en pantalla):
     ```powershell
     & $adb -s <IP:PUERTO> shell appops set menufoto.tv SYSTEM_ALERT_WINDOW allow
     ```
   - **Android TV / cajas / tablets:** botón *Activar arranque automático* en la configuración de la app, o el mismo comando `appops`.
4. Comprobar en la configuración de la app (Menú 5 s / OK ×7) que **Arranque automático** dice **Activado** y que abajo aparece la **versión** correcta.

---

## 6. Lista de comprobación antes de irse del local

- [ ] La TV muestra las diapositivas del cliente a pantalla completa, sin barras.
- [ ] En el panel de MenuFoto (sección TV) la pantalla aparece **"En línea"** (tarda hasta 1 minuto).
- [ ] **Prueba de red:** desconectar el router/Wi-Fi → el contenido sigue en pantalla; reiniciar el aparato sin red → aviso "Sin conexión…"; reconectar → el menú aparece solo en ≤ 15 s.
- [ ] **Prueba de arranque:** reiniciar el aparato (`& $adb -s <IP:PUERTO> reboot` o desenchufar) → MenuFoto TV se abre sola.
  - Si en Fire TV aparece el Inicio de Amazon encima de la app, anotarlo (posible carrera al encender; ver README §11).
- [ ] Probar el acceso oculto (Menú 5 s y OK ×7) y **Cancelar**.
- [ ] Desactivar el **salvapantallas** y el **apagado automático** del aparato si los tiene (Fire TV: Configuración → Pantalla y sonidos / Preferencias → Salvapantallas → *Nunca*; Suspensión → *Nunca*).
- [ ] **Desactivar la depuración ADB** al terminar (seguridad: evita que otro equipo de la red controle el aparato). El permiso de arranque se conserva.
- [ ] Explicar al cliente: cómo abrir la configuración, que Atrás no cierra la app, y dejarle la guía del cliente.

---

## 7. Actualizar una TV ya instalada

- Instalar **encima** con `install -r` (o Downloader → Instalar). Se conservan la dirección y el permiso de arranque.
- Toda APK debe estar firmada con la **misma llave** (`menufoto-tv.jks`). Si no, Android la rechaza y obligaría a desinstalar.
- Antes de repartir una versión nueva: subir `versionCode` y probarla en la Pi y en el Fire TV (README §7.1).
- **Desinstalar borra** la dirección guardada y el permiso de arranque: en Fire TV habría que volver con la laptop.

---

## 8. Problemas técnicos

| Síntoma | Causa / solución |
| --- | --- |
| `Token 'connect' inesperado` | Falta el `&` delante de la ruta de `adb.exe`. |
| `cannot connect … (10060)` | Depuración ADB desactivada, IP incorrecta o laptop y aparato en redes distintas (Wi-Fi de invitados, aislamiento de clientes del router). |
| `failed to authenticate` / `unauthorized` | Aceptar "¿Permitir depuración?" en la TV. |
| La IP cambió | Pasa al reiniciar el router. Ver la IP nueva y repetir `adb connect`. Recomendable reservar una IP fija para el aparato en el router del local. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Firma distinta a la instalada: desinstalar y reinstalar (se pierde la configuración). |
| Aviso "navegador interno demasiado antiguo" | WebView < 111: el aparato no sirve (ver §2). |
| La app no arranca sola | ¿Se abrió una vez tras instalar? ¿Configuración dice *Activado*? En Fire TV, repetir `appops`. Algunas cajas baratas bloquean el aviso de encendido. |
| En Fire TV aparece el Inicio de Amazon encima | Posible carrera al encender. Anotar modelo y versión de Fire OS para valorar un retraso en `BootReceiver`. |
| "Enlace no válido" en la TV | Dirección mal escrita o pantalla desactivada en el panel. |

---

## 9. Idea a futuro: permiso de Fire TV sin laptop

Existen apps de ADB para **móviles Android** que se conectan por red al Fire TV y ejecutan comandos. Con ellas, el cliente (o el técnico sin laptop) podría ejecutar el `appops` desde el móvil. **Sin probar:** hay que verificarlo con el Fire TV de pruebas antes de incluirlo en la guía del cliente.
