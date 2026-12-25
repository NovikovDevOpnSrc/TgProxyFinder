# AlternativeTo: карточка приложения (черновик к публикации)

Публикация: https://alternativeto.net/manage/new/ (нужен аккаунт).
Категорию выбрать **Network Admin** или **VPN-сервис → альтернатива**,
тип: Free & Open Source.

---

## Title
Tg Proxy Finder

## Short description (лимит ~90 знаков, en)
Find, check and share working Telegram proxies (MTProto/SOCKS5), open source.

## Полное описание (en)
Tg Proxy Finder downloads public proxy lists for Telegram, checks every
MTProto/SOCKS5 proxy for liveness and latency directly via TDLib, sorts live
proxies by ping and connects you in one tap through the native tg:// link —
no websites or browsers involved. Share any proxy with another user via QR
code. Background checking with a progress notification on Android.
Open source (MIT), no ads, no trackers. Windows and Android.

## Описание (ru) — для русскоязычной аудитории каталогов
Tg Proxy Finder скачивает публичные списки прокси для Telegram, проверяет
каждый MTProto/SOCKS5-прокси на живость и задержку напрямую через TDLib,
сортирует живые по пингу и подключает в один тап нативной ссылкой tg:// —
без сайтов и браузеров. Любой прокси можно передать другому пользователю
QR-кодом. Фоновая проверка с прогрессом в уведомлении на Android.
Открытый исходный код (MIT), без рекламы и трекеров. Windows и Android.

## Tags
telegram, proxy, socks5, mtproto, proxy-checker, qr, open-source

## Platforms
Windows, Android (APK с GitHub Releases)

## Links
- Homepage / Download: https://github.com/NovikovDevOpnSrc/TgProxyFinder
- Releases: https://github.com/NovikovDevOpnSrc/TgProxyFinder/releases

## Правовая рамка (внутреннее, НЕ публиковать)
В публичных описаниях НЕ использовать формулировки «обход блокировок»,
«VPN-альтернатива», «bypass» — только «поиск/проверка рабочих прокси для
Telegram» (см. out/research/legal-status-rf.md, раздел о формулировках).

## Сравнение с ближайшими аналогами (2026-12-25, для поля «отличия»)

- anonymousleoric-cpu/TgProxyFinder (Android, персидский RTL): 3 источника
  захардкожены, проверка TCP-пингом, только MTProto.
- cloramin/TGProxy-Android / TGProxy-Windows (EN/FA): MTProto-only, проверка
  TCP + MTProto-рукопожатие (серьёзно), источники — 3 списка + вставка.
- Наши отличия: MTProto **и SOCKS5**; проверка нативным TDLib `testProxy`
  (полный реальный запрос к DC Telegram через прокси, без аккаунта);
  Android и Windows из одной кодовой базы; RU/EN интерфейс; фоновая проверка
  с инкрементальным сохранением; QR-код для передачи прокси другому
  пользователю; настраиваемые источники + автопоиск новых через GitHub API;
  подписанные релизы (APK/msi/exe/portable) из CI.

