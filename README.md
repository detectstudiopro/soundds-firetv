# SoundDS TV (Fire TV / Android TV)

Cáscara Android mínima para ver SoundDS en la tele: un WebView a pantalla
completa sobre https://soundds.duckdns.org, con categoría TV (LEANBACK)
para que aparezca en el lanzador del Fire TV y navegación por mando.

Es la **fase 1** del proyecto grande (app nativa con Android Auto + TV):

1. **Esta APK** — WebView + mando D-pad + teclas multimedia reenviadas a la web.
2. Página web `/tv` de SoundDS (aún por construir) a la que apuntará la APK.
3. App nativa (Android Auto + TV + móvil) reusando este repo, la CI y la firma.

## Compilación

Todo se compila en GitHub Actions (`.github/workflows/build.yml`): el Mac
no necesita el SDK de Android ni disco extra. Cada push a `main` deja la
APK como artefacto del workflow; las versiones se publican como Release.

La firma usa los secretos `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS` y `KEY_PASSWORD` (la llave vive en el Mac, en `signing/`,
fuera de git, y su copia en los secretos de GitHub).

## Instalación en el Fire TV

1. Instala «Downloader» en el Fire TV y abre la URL de la Release.
2. Instala el `.apk` que pida («permitir orígenes desconocidos» solo para Downloader).
3. SoundDS TV aparecerá en el lanzador de la tele.

Con ADB (desde un ordenador): `adb install soundds-tv-release.apk`.
