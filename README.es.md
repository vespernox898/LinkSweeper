<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | Español | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#requisitos"><img src="docs/images/badge-android.svg" alt="Android 12 o posterior"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="Licencia: GPL-3.0"></a>
  <a href="#sistemas-compatibles"><img src="docs/images/badge-status.svg" alt="Estado: beta"></a>
  <a href="#privacidad"><img src="docs/images/badge-tracking.svg" alt="Anuncios y analítica: ninguno"></a>
  <img src="docs/images/badge-languages.svg" alt="Idiomas: 7">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="Última versión"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="Descargas"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="Estrellas"></a>
</p>

*Este texto es una traducción automática y no lo ha revisado un hablante nativo. Las correcciones son bienvenidas.*

**LinkSweeper comprueba si los enlaces llevan rastreo cuando los copias. Con un toque los cambia por un enlace limpio.** Es gratis, de código abierto y trabaja en tu teléfono.

Muchas aplicaciones añaden un identificador a los enlaces que compartes. Con él, la plataforma puede saber quién envió un enlace y quién lo abrió. Al copiar uno de esos enlaces, aparece una tarjeta en la parte superior de la pantalla con los parámetros encontrados y su uso probable. Tú decides si cambiar el enlace.

```
Antes    https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
Después  https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="La tarjeta que aparece al copiar un enlace">
  <img src="docs/images/stats.png" width="30%" alt="Estadísticas por día, tipo y plataforma">
  <img src="docs/images/styles.png" width="30%" alt="Los estilos disponibles">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="Una gota arrastrada por la barra de cristal líquido">

**Novedad en 0.2.0:** convierte un enlace limpio en un código QR, desde la tarjeta o el historial, para que otra persona lo escanee. Se crea en tu teléfono y puedes guardarlo o compartirlo.

<img src="docs/images/qr.png" width="75%" alt="Un enlace limpio convertido en código QR">

## Qué hace

- **Funciona mientras copias.** No hace falta abrir el menú de compartir ni pegar el enlace en otra aplicación: copias como siempre y la tarjeta aparece sola.
- **No molesta el resto del tiempo.** Si no hay enlace o no hay nada que quitar, no aparece nada. Las excepciones son una dirección que parece peligrosa o un código que no se puede leer.
- **Explica antes de cambiar.** Cada parámetro muestra su uso probable. El portapapeles solo cambia cuando tocas el botón. También puedes elegir plataformas que se limpian sin preguntar, y deshacerlo al momento.
- **Encuentra enlaces dentro del texto.** También en medio de un mensaje o sin `https://`.
- **Todo se queda en el teléfono.** El texto copiado no se envía a ningún sitio. No hay anuncios, cuentas ni analítica, y el modo local corta todas las conexiones.

Hay 32 plataformas con reglas propias, entre ellas YouTube, X, Instagram, TikTok, Reddit y Amazon. Las reglas de [ClearURLs](https://github.com/ClearURLs/Rules) cubren más de 150 sitios más. [Lista completa (en inglés)](docs/PLATFORMS.md)

**Lo que no puede hacer:** ningún conjunto de reglas encuentra todo el rastreo, y algún enlace puede dejar de abrirse sin sus parámetros.

## Sistemas compatibles

| Sistema | Estado | Descarga |
| --- | --- | --- |
| Android 12 o posterior | Compatible (beta) | APK en [Releases](https://github.com/vespernox898/LinkSweeper/releases) |
| LineageOS basado en Android 12 o posterior | Compatible (beta) | El mismo APK |
| Windows | Previsto, aún no disponible | Ninguna |
| iPhone y iPad | Previsto, aún no disponible | Ninguna |
| HarmonyOS | Previsto, aún no compatible | Ninguna |

Cada fabricante modifica Android a su manera, así que algo puede funcionar de otra forma en tu teléfono. Si algo falla, abre un issue.

## Requisitos

- Android 12 o posterior.
- [Shizuku](https://shizuku.rikka.app/) o un servicio compatible, porque Android no permite que las aplicaciones normales lean el portapapeles en segundo plano. Shizuku es gratis y funciona sin root, pero normalmente hay que iniciarlo de nuevo al reiniciar el teléfono. Si el teléfono ya tiene root, puedes usarlo en su lugar.
- Tu consentimiento la primera vez y el permiso para mostrarse sobre otras aplicaciones.

La aplicación también está en español. Esa traducción es automática y se agradecen las correcciones.

## Privacidad

La aplicación solo se conecta cuando tocas un botón, por ejemplo para buscar una versión nueva o expandir un enlace corto, o a la hora de actualización de reglas que hayas activado. Todas las direcciones están en la [versión en inglés](README.md#privacy).

Después de copiar, Android puede avisar de que se ha pegado texto en «Shell». Es LinkSweeper, que comprueba si hay un enlace.

[Todas las funciones en detalle (en inglés)](docs/FEATURES.md)

## Instalación y comprobación

Instala la aplicación solo desde este repositorio y comprueba la firma con `apksigner verify --print-certs`. El SHA-256 del certificado auténtico es:

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

El programa se ofrece tal cual, sin ninguna garantía: [DISCLAIMER.md](DISCLAIMER.md). Licencia: GPL-3.0-only, [LICENSE](LICENSE).
