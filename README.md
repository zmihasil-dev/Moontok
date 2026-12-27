# Moontok

Android-мод от Mihasil (@Mihasil_rbx) с редактором MoonStudio, палитрами и набором лунных иконок. Это самостоятельная модификация [MargyT](https://git.narez.xyz/narezany/MargyT) от @narezany. Автор основы не выпускает эту версию.

## Moonrise Alpha 3

В настройках Moontok нажмите MoonStudio под шапкой. В разделе иконок доступны 24 варианта. Во вкладках значков и рамок сначала показывается коллекция Moontok. Moon ID показывает награды по подписанному каталогу. Кнопка «Исходники» открывает GitHub или сохраняет ZIP этой сборки.

[Как работает Moon ID и выдача наград](moon-admin/README.md)

## Сборка

Нужны JDK 17, Python 3.12 с Pillow 11.3.0 и универсальный APK TikTok 47.9.3. Исходный APK и ключи в репозиторий не входят. Положите файл в apk/tiktok.apk. В Windows задайте JAVA_HOME и запустите build-moontok.ps1 из PowerShell. Зависимости Java скачиваются при первом запуске. Для сборки без PowerShell установите MARGYT_NO_PARTY=1 и выполните `python -m margyt apk/tiktok.apk -o build/Moontok-alpha3.apk`. Нативные ART-хуки и праздничная игра в эту версию не включены.

[Проверка](MOONTOK.md) · [Лицензия GPL-3.0](LICENSE) · [Дополнительные условия](ADDITIONAL-TERMS.md)
