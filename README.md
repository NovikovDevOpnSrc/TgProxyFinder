# TgProxyFinder — поиск и проверка прокси для Telegram

[![CI](https://github.com/NovikovDevOpnSrc/TgProxyFinder/actions/workflows/ci.yml/badge.svg)](https://github.com/NovikovDevOpnSrc/TgProxyFinder/actions/workflows/ci.yml)
[![Download](https://img.shields.io/badge/⬇_Download-latest_release-2EB8FF)](https://github.com/NovikovDevOpnSrc/TgProxyFinder/releases/latest)

Кроссплатформенное приложение (Windows + Android) для поиска, проверки и добавления
прокси в Telegram:

| Список прокси | QR для передачи |
|:---:|:---:|
| ![Список прокси](docs/screenshots/android-list.png) | ![QR-код прокси](docs/screenshots/android-qr.png) |

| Источники | Настройки |
|:---:|:---:|
| ![Источники](docs/screenshots/android-sources.png) | ![Настройки](docs/screenshots/android-settings.png) |

![Демонстрация](docs/demo.gif)


- **Источники** — список URL (GitHub-списки прокси): добавление, удаление,
  включение/отключение, автопоиск новых источников через GitHub API с исключением
  ненужных навсегда.
- **Проверка** — работоспособность прокси проверяется **нативной библиотекой
  Telegram (TDLib, метод `testProxy`)** — реальным запросом к дата-центрам
  Telegram через прокси, без аккаунта и авторизации. Области проверки у кнопки
  «Проверить»: все показанные / только непроверенные / пропустить проверенных
  моложе N минут (настройка).
- **Добавление в Telegram** — кнопка «В Telegram» формирует нативную ссылку
  `tg://proxy?server=…&port=…&secret=…` или `tg://socks?server=…&port=…&user=…&pass=…`
  (ссылки `https://t.me` не используются). На Windows ссылка передаётся прямо в
  Telegram.exe (обход браузера и активация уже открытого окна).
- **QR-код прокси** — кнопка в карточке показывает QR со ссылкой `tg://`:
  другой пользователь наводит камеру телефона, и Telegram предлагает подключить
  прокси. Работает без открытия сайтов — ссылка уходит прямо в приложение.
- **Экспорт** — список отображаемых прокси (с учётом фильтров) в одном из трёх
  форматов: ссылки tg://, простой построчный список, JSON.
- **Фоновая проверка (Android)** — на время проверки работает foreground-сервис:
  в шторке виден прогресс («Проверено N из M · живых · мёртвых») и кнопка
  «Остановить»; статусы инкрементально сохраняются на диск каждые 200
  проверенных — перерыв связи/выгрузка процесса не теряют уже проверенное.
  На телефонах с агрессивной экономией батареи (Honor/Huawei и др.)
  дополнительно снять ограничение: Настройки → Батарея → Запуск приложений →
  TgProxyFinder → отключить «Автоматическое управление».
- **Лог ошибок** — все ошибки загрузки/парсинга/проверки пишутся в файл
  `logs/errors.log` (с ротацией при 2 МБ); из настроек лог можно посмотреть
  и выгрузить в файл (Windows — диалог сохранения, Android — системный шеринг).

Текущая версия: **1.4.0**. Интерфейс — **русский и английский** (выбор в
настройках, по умолчанию — язык системы).

## Как пользоваться

Типовая последовательность: **Обновить** (скачать списки) → **Проверить** →
фильтр **«Живые»** → выбрать прокси с меньшей задержкой → **«В Telegram»** →
подтвердить «Подключить прокси» в открывшемся диалоге Telegram.

### Экран «Прокси»

- **Обновить** — скачать списки со всех включённых источников; над списком
  виден итог («Всего N · живых X · показано Y»).
- **Проверить (N)** — проверить показанные прокси. Во время проверки кнопка
  заменяется на **«Остановить»**, а под шапкой идёт строка прогресса
  «Проверено N из M · живых · мёртвых». На Android одновременно висит
  уведомление с тем же прогрессом и кнопкой «Остановить» в шторке.
  Прерванная проверка не теряет результат: статусы сохраняются на диск по ходу.
- **▾ рядом с «Проверить»** — область проверки: все показанные / только
  непроверенные / не перепроверять прокси, проверенные менее N минут назад
  (N задаётся в настройках). Для больших списков удобно «Только непроверенные».
- **Фильтры** — чипы статуса («Все», «Живые», «Мёртвые», «Не проверенные») и
  типа («Все типы», «MTProto», «SOCKS5»). Комбинации работают вместе.
- **Карточка прокси** — адрес `host:port`, для MTProto — секрет, справа бейдж
  статуса: «не проверен», живой (с задержкой в миллисекундах) или мёртвый.
  Кнопки: **«В Telegram»** — открыть ссылку подключения в Telegram
  (`tg://proxy` / `tg://socks`), **«Копировать ссылку»** — та же ссылка
  в буфер обмена.
- **Экспорт** — выгрузить отфильтрованный список в одном из трёх форматов:
  tg://-ссылки, построчный `host:port`, JSON. На Windows — диалог сохранения
  файла, на Android — системный диалог отправки.

### Экран «Источники»

- Список источников: адрес, время и результат последнего обновления, сколько
  прокси найдено. Переключатель включает/выключает источник; удаление убирает
  источник вместе с принадлежавшими ему прокси.
- **Добавить** — диалог со ссылкой на список (http/https); формат определяется
  автоматически.
- **Автопоиск** — поиск новых списков по GitHub; кандидаты показываются с
  числом найденных прокси, каждого можно **«Добавить»** или **«Исключить»**
  (исключённые больше не предлагаются).

### Экран «Настройки»

- Проверка прокси: «Таймаут, сек» (по умолчанию 10), «Параллельно» — число
  одновременных проверок, «Автоудаление мёртвых после N неудач» (0 — выкл.),
  «Не перепроверять проверенных N минут» (0 — выкл., добавляет пункт в меню
  области проверки).
- Автопоиск источников: «GitHub-токен» — необязателен, повышает лимиты
  поискового API.
- **«Сохранить настройки»** — применить введённые значения.
- Диагностика: **«Просмотреть лог»** — журнал ошибок (время, категория,
  описание), **«Экспорт файла лога»** — сохранить или отправить файл журнала.

Поддерживаемые форматы списков (автоопределение): JSON-массивы, строки
`host:port`, `host:port:user:pass`, `user:pass@host:port`, `socks5://…`,
`host:port:secret` (MTProto), а также ссылки `tg://…` и `https://t.me/…`.

## Сборка

Требуется JDK 17 (путь можно задать в `org.gradle.java.home`) и Android SDK
(платформа 36, `local.properties → sdk.dir`).

```bash
# Windows-приложение (портативная сборка со встроенной JRE, без установки):
./gradlew :composeApp:createReleaseDistributable
# результат: composeApp/build/compose/binaries/main-release/app/TgProxyFinder/ → запустить TgProxyFinder.exe

# Windows-приложение для запуска из среды разработки:
./gradlew :composeApp:run

# Android APK (debug):
./gradlew :composeApp:assembleDebug
# результат: composeApp/build/outputs/apk/debug/composeApp-debug.apk

# Android APK (release, подписанный): создать keystore и файл keystore.properties
# в корне (формат — см. signingConfigs в composeApp/build.gradle.kts), затем:
./gradlew :composeApp:assembleRelease

# Тесты (парсеры, ссылки) и smoke-тест TDLib:
./gradlew :shared:jvmTest
./gradlew :composeApp:desktopTest --tests "*Smoke*"
```

Установщики `.msi/.exe` собираются вместе с портативной версией
(`./gradlew :composeApp:packageReleaseDistributionForCurrentOS`); для локальной
сборки нужен WiX Toolset 3.x — CI скачивает его автоматически. Готовые
установщики и портативная сборка лежат в артефактах Actions на каждый пуш.

## Технологии

| Слой | Решение |
|---|---|
| Язык / UI | Kotlin Multiplatform, Compose Multiplatform (Material 3) |
| Проверка прокси (Windows) | [TDLight](https://github.com/tdlight-team/tdlight-java) — готовые нативные бинарники TDLib (`tdlight-natives:windows_amd64`) |
| Проверка прокси (Android) | `org.drinkless.tdlib` — пребилты TDLib из [TGX-Android/tdlib](https://github.com/TGX-Android/tdlib) (через JitPack-зеркало) |
| Сеть | Ktor (CIO на desktop, OkHttp на Android); fallback загрузки raw.githubusercontent.com через GitHub Contents API |
| Хранение | JSON-файлы в директории данных приложения (`%APPDATA%/TgProxyFinder`, `filesDir`) |

Метод проверки: `TdApi.TestProxy(Proxy, dc_id, timeout)` — официальный способ
TDLib проверить прокси до авторизации; поддерживает MTProto
(`ProxyTypeMtproto(secret)`) и SOCKS5 (`ProxyTypeSocks5(user, pass)`).

## Структура проекта

```
shared/                    # общая логика (KMP, без UI)
  commonMain/              # модели, парсеры, GitHub-поиск, хранение, логгер, AppModel
  jvmMain / androidMain    # платформенные actual: файлы, лог, HTTP-движок
composeApp/                # UI (Compose Multiplatform)
  commonMain/              # экраны: Прокси / Источники / Настройки / Лог
  desktopMain/             # окно Windows, TDLight-чекер, открытие tg://, экспорт лога
  androidMain/             # MainActivity, TDLib-чекер, шеринг лога (FileProvider)
```

## Данные приложения

- `sources.json` — источники; `proxies.json` — прокси со статусами;
  `settings.json` — настройки; `exclusions.json` — исключённые репозитории.
- `logs/errors.log` — лог ошибок (ротация → `errors.log.1`).

## Замечания

- Скорость и результат проверки зависят от сети: если провайдер/DPI блокирует
  соединения к дата-центрам Telegram, большинство прокси будут «мёртвыми»
  (проверка честно это покажет; сырой SOCKS5-зонд подтверждает то же поведение).
- Автопоиск без GitHub-токена ограничен лимитами API (~10 поисковых запросов/мин);
  токен можно указать в настройках.

## English

![Proxy list](docs/screenshots/android-list.png)

TgProxyFinder is a cross-platform (Windows + Android) application for finding
and checking Telegram proxies (MTProto and SOCKS5). The interface is available
in Russian and English (selectable in Settings; follows the system language
by default).

What it does:

- **Sources** — proxy lists are downloaded from configurable URLs
  (GitHub-hosted lists and others); new sources can be discovered
  automatically via the GitHub API, and unwanted repositories can be excluded
  forever.
- **Checking** — every proxy is verified by the native Telegram library
  (TDLib, the `testProxy` method): a real request to Telegram data centers
  through the proxy, no account or login required. Check scopes: all shown /
  unchecked only / skip proxies checked recently (configurable threshold).
- **Background checks (Android)** — a foreground service shows the progress
  in a notification with a Stop button; statuses are saved to disk
  incrementally every 200 checked items, so an interrupted pass loses
  nothing.
- **Connecting** — the "To Telegram" button opens a native
  `tg://proxy` / `tg://socks` link; on Windows the link goes straight to
  Telegram.exe.
- **Export** — the filtered list can be exported as tg:// links, a plain
  `host:port` list, or JSON.
- **Error log** — fetch/parse/check errors are written to a rotating log file
  that can be viewed and exported from Settings.

Typical flow: **Refresh** → **Check** → filter **Alive** → pick the proxy
with the lowest latency → **To Telegram**.

Supported list formats (auto-detected): JSON arrays, `host:port`,
`host:port:user:pass`, `user:pass@host:port`, `socks5://…`,
`host:port:secret` (MTProto), `tg://…` and `https://t.me/…` links.

Building: JDK 17 + Android SDK (platform 36); see the Gradle tasks in the
section above. CI (GitHub Actions) builds a signed APK, a portable Windows
build and `.msi`/`.exe` installers on every push; pushing a `v*` tag
publishes a GitHub Release.

## Лицензия

Код распространяется по лицензии [MIT](LICENSE); сторонние компоненты
и их лицензии перечислены в [NOTICE](NOTICE).
