<div align="center">

<img src="fastlane/metadata/android/ru-RU/images/icon.png" width="96" alt="Иконка Ghost Mode">

# Ghost Mode

**Недоступен для звонков — а мобильный интернет работает.**

[![Release](https://img.shields.io/github/v/release/Foxlape/GhostMode?style=flat-square)](https://github.com/Foxlape/GhostMode/releases/latest)
[![CI](https://img.shields.io/github/actions/workflow/status/Foxlape/GhostMode/ci.yml?branch=main&style=flat-square&label=CI)](https://github.com/Foxlape/GhostMode/actions/workflows/ci.yml)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](#требования)
[![License](https://img.shields.io/github/license/Foxlape/GhostMode?style=flat-square)](LICENSE)

[English version](README.md) · [Скачать](https://github.com/Foxlape/GhostMode/releases/latest) · [История изменений](CHANGELOG.md)

</div>

Ghost Mode делает телефон «выключенным» для всех, кто звонит, — они слышат *«абонент недоступен»*, — а LTE / 5G
интернет продолжает работать. Мессенджеры, карты и музыка работают как обычно, не доходят только сотовые звонки.
Без режима полёта и без правил блокировки вызовов.

<p align="center">
  <img src="fastlane/metadata/android/ru-RU/images/phoneScreenshots/1_home_on_dark.png" width="200" alt="Режим включён">
  <img src="fastlane/metadata/android/ru-RU/images/phoneScreenshots/2_home_off_dark.png" width="200" alt="Режим выключен">
  <img src="fastlane/metadata/android/ru-RU/images/phoneScreenshots/3_presets_dark.png" width="200" alt="Пресеты">
  <img src="fastlane/metadata/android/ru-RU/images/phoneScreenshots/4_stats_dark.png" width="200" alt="Статистика">
</p>

## Возможности

- **Работает без root** через [Shizuku](https://shizuku.rikka.app) (а также Sui и совместимые форки); root через
  KernelSU, Magisk или APatch определяется автоматически.
- **Точное восстановление.** Перед включением приложение запоминает исходные типы сетей, значения всех изменяемых
  настроек и отключаемые IMS-сервисы. Выключение возвращает ровно это — даже если вы сменили пресет или SIM либо
  перезагрузили телефон.
- **Пресеты** для Pixel / чистого Android, Samsung One UI, Xiaomi HyperOS, OnePlus, vivo / iQOO и Android 9–11, плюс
  свои наборы команд с импортом и экспортом в JSON.
- **Две SIM**: недоступной можно сделать SIM 1, SIM 2 или обе.
- **Плитка в шторке, виджет на рабочий стол, ярлыки.**
- **Расписание** из нескольких окон, как будильники: каждую ночь 23:00–07:30, по будням 8:00–20:00 с обедом и так
  далее. И **таймер автовыключения**.
- **Автоматизация**: Tasker, Automate, MacroDroid или `adb` могут включать и выключать режим, см.
  [Автоматизация](#автоматизация).
- **Учитывает перезагрузку**: применяет режим заново, если есть root / Sui, иначе присылает уведомление.
- **Диагностика** по каждой SIM, полный **журнал команд** и **статистика**.
- Дизайн Material You, тёмная и светлая темы, русский, английский, упрощённый китайский и бразильский португальский языки.
- Без рекламы, трекеров и аналитики. В сеть выходит, только если вы включили проверку обновлений.

## Требования

| | Минимум | Рекомендуется |
|---|---|---|
| Android | 8.0 (API 26) | 12+ (API 31+) — shell-команды телефонии, на которых работает большинство пресетов |
| Права | Shizuku v11+ **или** root | — |
| Сеть | Покрытие LTE | Оператор с VoLTE |

## Установка

- **GitHub Releases** — [последний APK](https://github.com/Foxlape/GhostMode/releases/latest) и `SHA256SUMS.txt`.
- **[Obtainium](https://github.com/ImranR98/Obtainium)** — добавьте `https://github.com/Foxlape/GhostMode`, чтобы получать обновления автоматически.
- **F-Droid / IzzyOnDroid** — запрошено в [#3](https://github.com/Foxlape/GhostMode/issues/3); метаданные fastlane для
  обоих каталогов уже в репозитории.

Официальные сборки подписаны этим сертификатом (он же в *Настройки → О приложении*):

```
SHA-256: FB:2A:E9:C4:80:BB:0F:04:55:65:F7:B5:CA:BF:01:7D:98:18:21:A9:33:F0:78:53:DD:47:12:28:D5:71:B0:50
```

Проверка: `apksigner verify --print-certs GhostMode-vX.Y.Z.apk`.

## Быстрый старт

1. **Дайте доступ** — один из вариантов:
   - *Shizuku*: скачайте APK с [GitHub](https://github.com/RikkaApps/Shizuku/releases/latest) (кнопка
     *Скачать Shizuku* в приложении открывает эту же страницу), запустите через **беспроводную отладку** (Android 11+)
     или ADB, затем нажмите **Дать доступ** в Ghost Mode. Подходит и поддерживаемый форк
     [thedjchi/Shizuku](https://github.com/thedjchi/Shizuku/releases/latest): он умеет запускаться сам после
     перезагрузки, и Ghost Mode сможет применить режим заново без root.
   - *Root*: откройте Ghost Mode и разрешите запрос в KernelSU / Magisk / APatch.
2. **Выберите пресет** на вкладке *Пресеты*. Начните с **Универсального**; если звонки всё равно проходят —
   попробуйте пресет вашего производителя.
3. **Нажмите на призрака.** Позвоните себе с другого телефона: должно звучать «абонент недоступен», а мобильный
   интернет — работать (для проверки выключите Wi-Fi).

Не работает? Откройте *Настройки → Диагностика* и *Журнал команд*, затем
[создайте issue](https://github.com/Foxlape/GhostMode/issues/new/choose) со скопированным журналом.

## Автоматизация

Включите Настройки → Автоматизация и отправьте broadcast из Tasker, Automate, MacroDroid или `adb`:

| Поле | Значение |
|---|---|
| Пакет | `com.ghostmode.app` (обязательно: без пакета Android не доставит broadcast) |
| Действие | `com.ghostmode.app.action.TURN_ON`, `com.ghostmode.app.action.TURN_OFF` или `com.ghostmode.app.action.TOGGLE` |
| Таймер (необязательно) | когда снова выключить режим: `minutes` (можно дробные, `1.5`), `seconds` или `until` (Unix-время в секундах или миллисекундах) |

```sh
adb shell am broadcast -p com.ghostmode.app -a com.ghostmode.app.action.TURN_ON --ei minutes 60
```

Числа можно передавать как int, long, float, double или строку. Если в запросе несколько таймеров, `until` важнее
`seconds`, а `seconds` важнее `minutes`. Запрос с таймером не в пределах от секунды до семи дней ничего не меняет и
попадает в журнал команд, так что из-за опечатки телефон не останется беззвучным навсегда.

Условия вроде «только когда выключен Wi-Fi» или «только в офисе» проще собрать в самом приложении автоматизации. Пока
переключатель выключен, запросы игнорируются и отмечаются в журнале команд. Учтите, что после включения такие broadcast
сможет отправить любое приложение на телефоне.

## Как это работает

Пресет — это список shell-команд, которые выполняются через Shizuku или `su`. Встроенные пресеты комбинируют:

| Рычаг | Команда | Эффект |
|---|---|---|
| IMS выкл. | `cmd phone ims disable -s <слот>` | Нет регистрации VoLTE / VoWiFi |
| Только LTE | `cmd phone set-allowed-network-types-for-users -s <слот> 01000001000000000000` | Звонку некуда «откатиться» в 2G/3G (CSFB) |
| IMS-пакет | `pm disable-user --user 0 <пакет IMS>` | Для прошивок, игнорирующих команду IMS |
| Настройки | `settings put global preferred_network_mode… 11`, `volte_vt_enabled 0` | Samsung, Android 9–11 |

| Пресет | Для кого | Что добавляет |
|---|---|---|
| **Универсальный** | Любой Android 12+ (по умолчанию) | Отключает IMS-сервис, который реально использует телефон (определяется на лету) |
| **Чистый Android / Pixel** | Pixel, Motorola, Nothing, близкие к стоку | IMS выкл. + только LTE |
| **Xiaomi HyperOS / MIUI** | Xiaomi, Redmi, POCO | Как у чистого Android |
| **Samsung One UI** | Galaxy S / A / Z | Переключатели VoLTE, `preferred_network_mode` для всех подписок, IMS-пакеты Samsung |
| **OnePlus / OxygenOS** | OnePlus 8–13 | IMS-пакеты Qualcomm / MediaTek |
| **vivo / iQOO** | OriginOS, Funtouch OS | Как у OnePlus |
| **Android 9–11** | Телефоны без команд Android 12 | `preferred_network_mode` + переключение режима полёта |

В своих пресетах доступны подстановки:

- `-s 0` — заменяется на выбранный слот SIM, команда выполняется для каждого слота.
- `{{SAVED_MASK}}` — маска типов сетей, сохранённая до включения режима.
- `{{IMS_PACKAGES}}` — IMS-пакеты, которые сейчас используют выбранные SIM.

Исходные значения ключей `settings put` и пакеты, отключённые через `pm disable-user`, восстанавливаются автоматически.

## Ограничения

> [!WARNING]
> Не полагайтесь на Ghost Mode, если вы должны быть на связи в экстренных ситуациях.

- **SMS** могут задерживаться до выключения режима у операторов, доставляющих SMS через IMS.
- **Переадресация** «если недоступен» отправит звонящих на автоответчик.
- На Samsung операторы, требующие VoLTE (например, Jio или американские операторы), включают его обратно, а IMS-сервис
  Samsung работает до перезагрузки. Сначала Ghost Mode пробует отвязать его от телефонии (экспериментально). Если это
  невозможно, на главном экране появляется кнопка «Перезагрузить»: после перезагрузки режим остаётся включённым, а сервис
  больше не запускается. Без root после перезагрузки снова запустите Shizuku. Если телефон перезагрузится, пока сервис
  отвязан, Ghost Mode спросит, перезагружали ли вы его сами, и перестанет отвязывать сервис на этом телефоне, если он
  перезагрузился сам.
- Команды различаются между прошивками. Если пресет не работает — пришлите диагностику и журнал команд.
- Используйте приложение только на своём устройстве и в рамках местного законодательства.

## Конфиденциальность

В Ghost Mode нет аккаунтов, аналитики и рекламы, и приложение никуда не отправляет ваши данные. Единственный сетевой
запрос — необязательная проверка обновлений на GitHub.

**Журналом можно спокойно делиться.** Журнал команд хранится на телефоне, в памяти, пока вы сами его не скопируете.
Перед записью в журнал приложение удаляет номера телефонов, IMEI, IMSI, ICCID, IP- и MAC-адреса и почту. Команды
диагностики читают только заранее заданный список значений и не делают полных дампов системы, а другие приложения на
телефоне в журнал не попадают.

В журнале остаётся только то, без чего проблему не исправить: модель телефона, версия прошивки, код и название
оператора, состояние сети и службы IMS. Сами по себе эти данные вас не идентифицируют. Фильтр работает автоматически,
так что перед публикацией журнал всегда можно прочитать.

## Сборка

Нужны JDK 17+ и Android SDK 35.

```bash
./gradlew assembleDebug            # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest        # юнит-тесты
./gradlew assembleRelease          # подпись из keystore.properties, иначе без подписи
./gradlew testDebugUnitTest -Pscreenshots --tests '*ScreenshotTest*'   # перегенерировать скриншоты
```

Подпись релиза читается из `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) или из
переменных окружения `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

## Участие

Нашли команды, которые работают на вашем телефоне? Создайте
[запрос пресета](https://github.com/Foxlape/GhostMode/issues/new?template=preset_request.yml). Про изменения кода —
[CONTRIBUTING.md](CONTRIBUTING.md). Уязвимости — [SECURITY.md](SECURITY.md).

## Лицензия

[Apache License 2.0](LICENSE)
