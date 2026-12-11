# Changelog

## 1.0.0 — 2026-12-12

Первый публичный релиз.

### Возможности

- Декларативное описание GUI через YAML/JSON или builder API.
- Шаблоны `GuiTemplate` → `LayoutTemplate` → `ButtonTemplate` с lifecycle-хуками.
- Перехват кликов на уровне Netty без событий Bukkit.
- Анимированные кнопки через `LoopedButtonDisplayProvider`.
- Кастомные действия, регистрируемые из `action_interpreters.yml`.
- Локальные текстуры: `read(Path)` читает PNG рядом с YAML, кладёт их в сгенерированный ресурспак и раздаёт клиентам по HTTP.
- Фоны из нескольких `BackgroundNode` с горизонтальным выравниванием.
- `@Nullable`-свойства в `@RecordInterface`: необязательные поля в builder и загрузчике.
- Публикация `advancedgui-api`, `advancedgui-api-loader`, `advancedgui-resourcepack`, `advancedgui-platform-paper` в GitHub Packages.

### Исправления

- Клики по слотам за пределами layout игнорируются и больше не роняют обработчик пакетов.
- Ошибки обработки пакетов логируются вместо падения потока.
- Правильный ресурс-пак `pack_format` для Minecraft 1.21.5.
