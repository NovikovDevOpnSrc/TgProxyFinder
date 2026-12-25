# F-Droid: заявка на включение (черновик к публикации)

Публикация: создать issue на https://gitlab.com/fdroid/fdroiddata
по шаблону «New App» (нужен аккаунт GitLab). Текст ниже — готовый к вставке.

---

**App name:** Tg Proxy Finder

**Package ID:** com.tgproxyfinder.app (Application ID в AndroidManifest/gradle:
`com.tgproxyfinder.app`)

**Summary (en):** Find and check working proxies for Telegram (MTProto/SOCKS5)

**Summary (ru):** Поиск и проверка рабочих прокси для Telegram

**License:** MIT (код приложения); зависимости: TDLib — Boost-1.0,
OpenSSL — Apache-2.0 (см. NOTICE в репозитории)

**Source code:** https://github.com/NovikovDevOpnSrc/TgProxyFinder

**Website/Issues:** там же (GitHub Issues).

**Описание (en):**
Tg Proxy Finder downloads public proxy lists for Telegram (MTProto and
SOCKS5), checks each proxy via TDLib `testProxy` for liveness and latency,
and offers one-tap connection through the native `tg://` link or a QR code
to share a proxy with another user. Foreground service on Android keeps a
long check running with incremental saving of results. UI: Russian/English.
Platforms: Android and Windows desktop (Kotlin Multiplatform + Compose).

**Категория:** Internet / Utilities (`Internet` в F-Droid).

## ⚠️ Блокер: сборка из исходников

Текущая Android-сборка зависит от
`com.github.capullo-tech:lib-tdlib-android:<commit>` (JitPack) — это
**готовые** `libtdjni.so` + OpenSSL (verbatim redistribution пребилтов
TGX-Android). Политика F-Droid запрещает пребилт-блобы.

**План устранения (до подачи заявки):**
1. Заменить JitPack-координату на сборку TDLib из исходников в дереве
   проекта: официальный скрипт TDLib
   https://github.com/tdlib/td/tree/master/example/app — прогон NDK-сборки
   (android/build-tdlib.sh), либо взять рецепт из Telegram-FOSS
   (gitlab.com/Telegram-FOSS-Team), где TDLib собирается in-recipe.
2. Требования сборки: Android NDK, CMake, gperf, PHP (для генерации
   tl-схемы — использует официальный генератор), OpenSSL из исходников.
3. Проверить: 4 ABI (arm64-v8a обязательна; 16KB page alignment для
   Android 15+), размер APK вырастет незначительно (TDLib ~12 МБ/ABI).
4. Джава-API `org.drinkless.tdlib` генерится той же сборкой — конфликтов
   с текущим кодом нет (мы используем те же классы TdApi/Client).
5. После этого — метаданные в fdroiddata: build `assembleRelease`
   (подпись F-Droid собственными ключами, наш release-signing в CI
   не участвует), fastlane-скриншоты и описания (`fastlane/metadata/...`).

Оценка усилий: 1–2 дня инженерии + прогон сборки; риск — тайминги
F-Droid-билдера (TDLib компилируется ~30–40 мин на их раннерах).

## Что уже соответствует требованиям

- Лицензия MIT, NOTICE с лицензиями зависимостей — есть.
- Сборка без проприетарных SDK: ktor, kotlinx, Compose (Apache-2.0),
  TDLib (BSL-1.0) — все open source.
- Репозиторий публичный, теги/releases стабильные, versionCode монотонный
  (ГГММДДЧЧ).
- Нет телеметрии/рекламы/трекеров (зависимости можно проверить их
  сканером exodus).
