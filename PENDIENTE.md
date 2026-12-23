# Pendiente

Nota de trabajo de la rama `restyle`, escrita el 23-12-2026. Hay que borrarla antes de mezclar en `main`.

Para retomar con Claude: abre Claude Code en esta carpeta y dile que lea `PENDIENTE.md`.

## Dónde está cada cosa

- `restyle` es la rama de trabajo y contiene también todo `ir-remote`. Las dos están en GitHub, sin PR.
  `main` no se ha tocado. `wallhouse-launcher` no tiene cambios.
- Hecho en `restyle`:
  - Mando por infrarrojos desde el móvil (módulo `:ir`, RC5 y NEC, mando de las teles Vestel).
  - Añadir una tele "solo mando", con su propia página.
  - Botón de apagar y botón de apagar pantalla en el mando.
  - Cambio manual entre red e infrarrojos, en el menú ⋮ del mando.
  - Estilo WallHouse (`app/src/main/java/app/tellyscope/ui/theme/WallHouse.kt`): negro, blanco, un rojo,
    esquinas rectas, tipografía condensada, títulos en mayúsculas con el punto rojo.
  - Aviso propio cuando la búsqueda no encuentra red por culpa de una VPN.
- El mando se queda con teclas redondas y relleno gris. La versión de teclas cuadradas de línea fina se
  probó y se descartó.

## Entorno

El entorno de compilación es un flake de Nix que está fuera del repositorio, en `~/wallhouse/env/flake.nix`
(JDK 25, SDK de Android con las plataformas 34 y 37, `adb`). En otro ordenador no existe: hay que copiarlo.

```sh
cd ~/wallhouse/wallhouse-tv

# Todo: tests, lint y límite de tamaño del APK
nix develop ../env#tv -c ./gradlew build

# APK de pruebas, que se instala junto a la app publicada sin tocarla
nix develop ../env#tv -c ./gradlew :app:assembleDebug -Ptellyscope.alpha=1
nix develop ../env#tv -c adb install -r app/build/outputs/apk/debug/app-debug.apk

# Las pantallas renderizadas quedan en app/build/intermediates/roborazzi/
nix develop ../env#tv -c ./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest' -Proborazzi.test.record=true
```

Los commits llevan el autor `TheWallHouse <257195515+TheWallHouse@users.noreply.github.com>`, como el resto
del repositorio.

## Por probar con la tele (Vestel, Android TV 11)

Nada de esto se ha probado contra una tele real. La app de pruebas es "WallHouse TV" con el identificador
`io.github.thewallhouse.wallhousetv.alpha`.

### Infrarrojos

- [ ] En la tele "solo mando" (Vestel), abrir Control remoto y pulsar flechas, OK, Atrás, volumen y silencio
      apuntando a la tele. Anotar qué teclas responden.
- [ ] Botón de apagar: que apague y que vuelva a encender.
- [ ] Home: hoy manda el código `Smart_home` (RC5, comando 0x2E). Si no hace lo esperado, el otro candidato
      es `Menu` (0x30). Los nombres se emparejan en `ir/src/main/kotlin/app/tellyscope/ir/IrRemote.kt` y los
      códigos están en `ir/src/main/resources/remotes/vestel.ir`.
- [ ] Si ninguna tecla responde, mirar el emisor del móvil con la cámara de otro móvil: debe parpadear.

### Tele conectada por depuración

- [ ] Qué marca declara la tele: `adb shell getprop ro.product.brand`, `ro.product.manufacturer` y
      `ro.product.model`. El infrarrojo solo se ofrece para Vestel, Telefunken, Finlux, Digihome, Bush y
      Techwood (`BUNDLED_REMOTES` en `app/src/main/java/app/tellyscope/data/Infrared.kt`). Si declara otra,
      añadirla ahí.
- [ ] Con la tele conectada, apagarle la Wi-Fi o la depuración: el mando debe pasar solo a "Infrarrojos".
- [ ] Con la tele conectada, menú ⋮ del mando → "Usar infrarrojos": la cabecera debe decir "Infrarrojos" y
      las teclas deben seguir moviendo la tele. "Usar la red" lo deshace.
- [ ] Botón de apagar por red.
- [ ] Botón de apagar pantalla: que se vaya la imagen, que el sonido siga y que cualquier tecla la devuelva.
- [ ] Botones de streaming del mando: editarlos manteniendo pulsado uno y abrir una app.

### Lecturas que deciden trabajo futuro (no cambian nada en la tele)

- [ ] Brillo: `adb shell settings get system screen_brightness` y `adb shell dumpsys display | grep -i bright`.
      Si la tele no tiene un brillo estándar, la alternativa es oscurecer la imagen desde el launcher.
- [ ] Mando de Google sin depuración: `nc -vz <ip-de-la-tele> 6466` y `nc -vz <ip-de-la-tele> 6467`.
      Si no responden, el plan del mando por red sin depuración cambia.

### En el móvil, sin tele

- [ ] Con la VPN activa, al pulsar "+ Dispositivo" la pantalla de búsqueda debe decir "Hay una VPN activa en este
      teléfono" y abrir los ajustes de VPN.
- [ ] Repasar todas las pantallas con el estilo nuevo. El modo demostración las enseña sin tele:
      `adb shell am start -S -n io.github.thewallhouse.wallhousetv.alpha/app.tellyscope.MainActivity --es scenario fake`

## Por hacer

### Mando

- Más teclas del mando Vestel: números, canal +/−, fuente. El archivo ya trae 47 y se usan 12.
- Más marcas y protocolos (Samsung, Sony, RC6…), desde Flipper-IRDB, que es CC0.
- Brillo desde el mando, según salga la lectura de arriba.
- El nombre de la tele se corta pronto en la cabecera del mando, porque los dos botones nuevos le quitan sitio.

### App de pruebas

- La compilación alpha (`1.0.3-alpha.1`) avisa de que "ya está disponible WallHouse TV 1.0.3", porque cree que
  la versión publicada es más nueva. Se cierra con "Cancelar"; conviene silenciarlo en las compilaciones alpha.

### Estilo

- Los botones de acción, el selector de tres partes de Apps y el indicador de la barra inferior siguen
  redondos: Material no deja cambiarlos desde el tema y son unos 200 sitios.
- Las etiquetas de los botones siguen en minúsculas.
- Las tarjetas siguen rellenas en gris en vez de ser una rejilla de líneas.

### Sin depuración (el objetivo original)

- Canal propio en el launcher para Personalizar: servidor en la red local dentro del launcher, emparejado con
  un código en pantalla, y que la app del móvil lo descubra. El launcher pasaría a tener permiso `INTERNET`.
- Mando por el protocolo de Google (puertos 6466 y 6467), en un módulo Kotlin propio.
- Debloat, instalar apps, enviar archivos y las mejoras seguirán pidiendo depuración: no hay otra vía.

### Documentación y capturas

- Rehacer toda la documentación y las capturas con el estilo y las funciones nuevas:
  - `README.md` de la raíz, que sigue siendo el de Tellyscope, con sus enlaces.
  - `.github/README.md`, que aún enlaza a `TheWallHouse/cleanyourtv`.
  - `docs/screenshots/` (9 imágenes) y `docs/guide/` (guía paso a paso con 16 capturas).
  - `docs/site/` y `docs/index.html`.
  - `CONTRIBUTING.md`, que describe el flujo de Tellyscope.
- El catálogo de launchers dice "Seven looks" y el launcher ya tiene nueve.

### Publicar

- Abrir el PR de `restyle` a `main` cuando lo de la tele esté probado.
- Añadir la línea de `CHANGELOG.md`, que pide enlace al PR.
- Borrar este archivo.
