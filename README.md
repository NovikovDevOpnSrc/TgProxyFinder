# TgProxyFinder — поиск и проверка прокси для Telegram

[![CI](https://github.com/NovikovDevOpnSrc/TgProxyFinder/actions/workflows/ci.yml/badge.svg)](https://github.com/NovikovDevOpnSrc/TgProxyFinder/actions/workflows/ci.yml)

Кроссплатформенное приложение (Windows + Android) для поиска, проверки и добавления
прокси в Telegram:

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

Текущая версия: **1.2.0**.

Поддерживаемые форматы списков (автоопределение): JSON-массивы, строки
`host:port`, `host:port:user:pass`, `user:pass@host:port`, `socks5://…`,
`host:port:secret` (MTProto), а также ссылки `tg://…` и `https://t.me/…`.

## Сборка

Требуется JDK 17 (путь можно задать в `org.gradle.java.home`) и Android SDK
(платформа 36, `local.properties → sdk.dir`).

```bash
# Windows-приложение (портативный zip со встроенной JRE, без установки):
./gradlew :composeApp:packageReleaseDistributionForCurrentOS
# результат: composeApp/build/compose/binaries/release/*.zip → распаковать и запустить TgProxyFinder.exe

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

Установщики `.msi/.exe` (опционально): раскомментировать `targetFormats(TargetFormat.Exe, TargetFormat.Msi)`
в `composeApp/build.gradle.kts` — потребуется WiX Toolset 3.x.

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

## Лицензия

Код распространяется по лицензии [MIT](LICENSE); сторонние компоненты
и их лицензии перечислены в [NOTICE](NOTICE).
