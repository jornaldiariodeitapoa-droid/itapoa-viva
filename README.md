# Itapoá Viva

Aplicativo Android de código aberto da cidade de Itapoá/SC: praia e guarda-vidas, mapa com GPS e satélite, comércio local, câmeras ao vivo, horários de ônibus, vagas de emprego e alertas.

## Licença
GPL-3.0-or-later. Veja LICENSE.

## Build
Projeto Android simples (WebView) com o conteúdo em `app/src/main/assets/index.html`.

## Compilar
Requer JDK 17 e Android SDK 34. Com Gradle 8.7+:

```
gradle :app:assembleRelease
```

## F-Droid
Metadados em `fastlane/metadata/android/pt-BR/`. O app usa serviços de rede de terceiros para mapas (OpenStreetMap/ArcGIS), câmeras e links externos.
