# TOTP Authenticator

[![CI](https://github.com/FamousMonsterr/totp-authenticator/actions/workflows/ci.yml/badge.svg)](https://github.com/FamousMonsterr/totp-authenticator/actions/workflows/ci.yml)
[![Release](https://github.com/FamousMonsterr/totp-authenticator/actions/workflows/release.yml/badge.svg)](https://github.com/FamousMonsterr/totp-authenticator/actions/workflows/release.yml)
[![Read in English](https://img.shields.io/badge/README-English-blue)](README.md)

Приложение для двухфакторной аутентификации: генерирует коды TOTP на **macOS, Windows, Linux и Android** из одной кодовой базы на Kotlin Multiplatform.

![TOTP Authenticator на macOS](docs/screenshot-macos.png)

- **Работает с любым сервисом**, который показывает QR-код или ключ настройки: GitHub, Google, Microsoft, Dropbox и другие.
- **Без сети, без регистрации, без телеметрии.** Коды считаются на устройстве, а у Android-сборки нет разрешения выходить в сеть.
- **Ключи хранятся там, где их защищает система**: Связка ключей macOS, «Диспетчер учётных данных» Windows, Secret Service в Linux (или файл, доступный только вам), Android Keystore.
- **Любое число аккаунтов**, у каждого живой отсчёт. Клик по строке копирует код.

## Скачать

Готовые сборки лежат на странице [Releases](https://github.com/FamousMonsterr/totp-authenticator/releases/latest). GitHub Actions собирает каждую из исходников с тегом, и к каждому релизу приложен `SHA256SUMS.txt`.

| Платформа | Файл | Примечание |
| --- | --- | --- |
| macOS, Apple Silicon | `TOTP-Authenticator-<версия>-macos-arm64.dmg` | См. «Как открыть на macOS» |
| macOS, Intel | `TOTP-Authenticator-<версия>-macos-x86_64.dmg` | См. «Как открыть на macOS» |
| Windows 10/11 | `TOTP-Authenticator-<версия>-windows-x86_64.msi` | Ставится на пользователя, права администратора не нужны |
| Windows, портативная | `TOTP-Authenticator-<версия>-windows-x86_64-portable.zip` | Распаковать и запустить |
| Linux, x86_64 | `TOTP-Authenticator-<версия>-linux-x86_64.deb` | Debian, Ubuntu, Mint и производные |
| Linux, портативная | `TOTP-Authenticator-<версия>-linux-x86_64-portable.zip` | Распаковать и запустить |
| Android 7.0+ | `TOTP-Authenticator-<версия>-android.apk` | Подписан ключом проекта |

### Как открыть на macOS

Приложение не нотаризовано Apple, поэтому при первом запуске macOS предупредит. Запустите его один раз, затем откройте **Системные настройки → Конфиденциальность и безопасность** и нажмите **Всё равно открыть**. Или снимите флаг загрузки в Терминале:

```sh
xattr -cr "/Applications/TOTP Authenticator.app"
```

### Windows SmartScreen

Нажмите **Подробнее → Выполнить в любом случае**.

### Android

Разрешите установку из браузера, когда система спросит.

## Как добавить аккаунт

Когда сервис настраивает двухфакторную аутентификацию, он показывает QR-код и, как правило, текстовый «ключ настройки» или «секрет». Скопируйте его, нажмите **+** в TOTP Authenticator, вставьте и сохраните.

Сохраните резервные коды, которые предложит сервис. Приложение ничего не синхронизирует: ключ есть только на тех устройствах, куда вы его ввели.

## Безопасность

- В приложении нет сетевого кода, а Android-пакет не запрашивает ни `INTERNET`, ни разрешений на доступ к данным; в его манифесте есть только служебные записи подписанного уровня, которые добавляют библиотеки AndroidX.
- Ключи передаются в защищённое хранилище системы и нигде не записываются открытым текстом, с одним исключением: в Linux без Secret Service ключ лежит в `~/.local/share/totp-authenticator/accounts.json` с доступом только для вашего пользователя.
- Нет облачной синхронизации, импорта из недоверенных источников и доступа к камере.

Нашли проблему? Сообщите о ней приватно, см. [SECURITY.md](SECURITY.md).

## Сборка из исходников

Нужен JDK 17. Для Android ещё нужен Android SDK (`ANDROID_HOME`).

```sh
./gradlew run              # запустить десктопное приложение
./gradlew desktopTest      # тесты
./gradlew packageDmg       # macOS (.dmg)
./gradlew packageMsi       # Windows (.msi)
./gradlew packageDeb       # Linux (.deb)
./gradlew assembleDebug    # Android APK в build/outputs/apk/debug
```

Пакеты собираются на соответствующей системе: `.dmg` на macOS, `.msi` на Windows, `.deb` на Linux.

### Выпуск релиза

1. Установите `appVersionName` (и `appVersionCode` для Android) в `gradle.properties`.
2. Отправьте тег `v<appVersionName>`.

После этого workflow *Release* соберёт все пять пакетов, для каждого десктопного приложения проверит запуск и опубликует всё как GitHub Release. Android APK подписывается ключом из секретов репозитория (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`); без них APK подписывается отладочным ключом.

## Лицензия

[MIT](LICENSE)
