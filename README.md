# Itapoá Viva

Aplicativo Android de código aberto da cidade de Itapoá/SC: praia e guarda-vidas, mapa com GPS e satélite, comércio local, câmeras ao vivo, horários de ônibus, vagas de emprego e alertas e acesso direto ao CBMSC Cidadão (app oficial dos Bombeiros de SC: ocorrências e praias em tempo real, emergência 193).

## Licença
GPL-3.0-or-later. Veja LICENSE.

## Build
App Android nativo, sem WebView, targetSdk 36, versão 4.4.

## Compilar
Requer JDK 17 e Android SDK 34. Com Gradle 8.7+:

```
gradle :app:assembleRelease
```

## F-Droid
Metadados em `fastlane/metadata/android/pt-BR/`. O app usa serviços de rede de terceiros para mapas (OpenStreetMap/ArcGIS), câmeras e links externos.
