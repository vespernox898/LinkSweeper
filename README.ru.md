<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | Русский | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#требования"><img src="docs/images/badge-android.svg" alt="Android 12 и новее"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="Лицензия: GPL-3.0"></a>
  <a href="#поддерживаемые-системы"><img src="docs/images/badge-status.svg" alt="Состояние: бета"></a>
  <a href="#конфиденциальность"><img src="docs/images/badge-tracking.svg" alt="Реклама и аналитика: нет"></a>
  <img src="docs/images/badge-languages.svg" alt="Языков: 7">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="Последняя версия"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="Загрузки"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="Звёзды"></a>
</p>

*Этот текст переведён машинным способом и не проверен носителем языка. Исправления приветствуются.*

**LinkSweeper проверяет ссылки на слежение, когда вы их копируете. Одно нажатие заменяет ссылку чистой.** Бесплатно, с открытым исходным кодом, вся проверка идёт на телефоне.

Многие приложения добавляют к ссылкам метки, по которым сервис может узнать, кто поделился ссылкой и кто её открыл. Когда вы копируете такую ссылку, вверху экрана появляется карточка: в ней перечислены найденные метки и их вероятное назначение. Заменять ссылку или нет, решаете вы.

```
До     https://vk.com/club1?ref=group_menu&ref_source=ad&trackcode=abc&w=wall-1_2
После  https://vk.com/club1?w=wall-1_2
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="Карточка после копирования ссылки">
  <img src="docs/images/stats.png" width="30%" alt="Статистика по дням, видам меток и сервисам">
  <img src="docs/images/styles.png" width="30%" alt="Стили на выбор">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="Перетаскивание капли по стеклянной панели">

## Что умеет приложение

- **Работает при копировании.** Многие похожие программы нужно вызывать из меню «Поделиться» или вставлять в них ссылку вручную. Здесь вы копируете как обычно, и карточка появляется сама.
- **Не беспокоит зря.** Если ссылки нет или удалять нечего, ничего не появляется. Исключения: адрес выглядит опасным или код из сообщения не удалось прочитать.
- **Сначала объясняет.** У каждой метки указано вероятное назначение. Буфер обмена меняется только после нажатия. Для выбранных сервисов можно включить очистку без вопроса, и её можно сразу отменить.
- **Находит ссылку в тексте.** Ссылка может стоять в середине сообщения, даже без `https://`.
- **Всё остаётся на телефоне.** Скопированный текст никуда не отправляется. Нет рекламы, учётных записей и аналитики. Локальный режим отключает все соединения.

## VK, Ozon, Яндекс и другие сервисы

Собственные правила есть для 32 сервисов, среди них VK, Ozon, Дзен, Яндекс, YouTube, Instagram, TikTok и Reddit. Ещё более 150 сайтов покрывают правила [ClearURLs](https://github.com/ClearURLs/Rules). [Полный список (на английском)](docs/PLATFORMS.md).

- **VK:** удаляются метки `ref`, `ref_source` и `trackcode`, а ссылка на запись сохраняется. Из переходов через `away.php` извлекается настоящий адрес. Ссылки на ботов и мини-приложения не меняются, потому что `ref` может быть нужен им для работы.
- **Короткие ссылки** `vk.cc`, `clck.ru` и `ozon.ru/t/…` раскрываются одним запросом и только по вашему нажатию.

**Чего приложение не может:** никакой набор правил не находит все виды слежения, а некоторые ссылки могут перестать открываться без своих меток.

## Поддерживаемые системы

| Система | Состояние | Загрузка |
| --- | --- | --- |
| Android 12 и новее | Поддерживается (бета) | APK в разделе [Releases](https://github.com/vespernox898/LinkSweeper/releases) |
| LineageOS на основе Android 12 и новее | Поддерживается (бета) | Тот же APK |
| Windows | В планах, пока недоступно | Нет |
| iPhone и iPad | В планах, пока недоступно | Нет |
| HarmonyOS | В планах, пока не поддерживается | Нет |

Производители по-разному изменяют Android, поэтому на вашем телефоне что-то может работать иначе. Если что-то не работает, создайте issue.

## Требования

- Android 12 или новее.
- [Shizuku](https://shizuku.rikka.app/) или совместимая служба. Android не разрешает обычным приложениям читать буфер обмена в фоне. Shizuku бесплатен и работает без root, но после перезагрузки телефона его обычно нужно запускать снова. Если на телефоне уже есть root, можно использовать его.
- Ваше согласие при первом запуске и разрешение показывать окна поверх других приложений.

Интерфейс приложения есть на русском языке. Перевод тоже машинный, исправления приветствуются.

## Конфиденциальность

Приложение выходит в сеть, только когда вы сами нажимаете кнопку, например для проверки новой версии или раскрытия короткой ссылки, либо по расписанию обновления правил, если вы его включили. Все адреса перечислены [в английской версии](README.md#privacy).

После копирования Android может сообщить, что в «Shell» вставлен текст. Это LinkSweeper проверяет, есть ли там ссылка.

## Подробнее

[Описание всех функций (на английском)](docs/FEATURES.md)

## Установка и проверка

Устанавливайте приложение только из этого репозитория и проверяйте подпись командой `apksigner verify --print-certs`. SHA-256 подлинного сертификата:

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

Программа предоставляется «как есть», без каких-либо гарантий: [DISCLAIMER.md](DISCLAIMER.md). Лицензия: GPL-3.0-only, [LICENSE](LICENSE).
