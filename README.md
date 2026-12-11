# advancedgui

Библиотека для создания GUI на основе инвентарей в Paper-плагинах с декларативным описанием через YAML и программным builder API.

Актуальная версия — `1.0.1`, целевая платформа — Paper `1.21.5`, Java 21.

| Суть хайпа | Описание |
|---|---|
| **YAML или код** | GUI описывается в файле или кодом, результат одинаковый |
| **Нулевой оверхед на клики** | Перехват на уровне Netty, до ядра Minecraft не доходит |
| **Анимированные кнопки** | Looped display provider с настраиваемым интервалом смены |
| **Lifecycle-хуки** | На каждом уровне: GUI, layout, кнопка; pointcutы на создание, регистрацию и тик |
| **Расширяемые действия** | Кастомные интерпретаторы регистрируются через YAML на classpath |
| **Иммутабельное API** | Все объекты собираются через сгенерированные builders (@RecordInterface) |
| **Текстуры из коробки** | Локальные PNG автоматически уходят клиенту в сгенерированном ресурспаке |

## Установка

Артефакты публикуются в GitHub Packages при пуше тега `v*`.

```kotlin
repositories {
    maven {
        url = uri("https://maven.pkg.github.com/not-pishii/advancedgui")
        credentials {
            username = System.getenv("GITHUB_ACTOR")
            password = System.getenv("GITHUB_TOKEN")
        }
    }
}

dependencies {
    implementation("me.supcheg.advancedgui:advancedgui-platform-paper:1.0.1")
}
```

`advancedgui-platform-paper` транзитивно подключает `advancedgui-api`, `advancedgui-api-loader` и `advancedgui-resourcepack`. Нужен Java 21 и Paper `1.21.5`.

Это библиотека, а не плагин: её нужно забандлить в jar вашего плагина. Проще всего через Shadow:

```kotlin
plugins {
    id("com.gradleup.shadow") version "9.2.2"
}

dependencies {
    implementation("me.supcheg.advancedgui:advancedgui-platform-paper:1.0.1")
    compileOnly("io.papermc.paper:paper-api:1.21.5-R0.1-SNAPSHOT")
}

tasks.shadowJar {
    dependencies {
        include(dependency("me.supcheg.advancedgui:.*"))
        include(dependency("org.spongepowered:configurate-jackson:.*"))
    }
}
```

## Использование

### Инициализация контроллера

```java
PaperGuiController controller = paperGuiController(c -> c
    .plugin(this)
    .componentRenderer(r -> r
        .noItalicByDefault()
        .enableCache(guava(CacheBuilder::weakKeys))
    )
    .resourcePack(rp -> rp
        .serverAddress("127.0.0.1")
        .serverPort(59045)
        .required(false)
    )
);
```

Контроллер поднимает HTTP-сервер с ресурспаком и отправляет его игрокам при входе. `serverAddress` — адрес, по которому клиенты реально достучатся до сервера (не `127.0.0.1`, если сервер удалённый); `serverPort` — порт HTTP-сервера. Ссылки на пак версионируются по SHA-1, поэтому уже отправленный клиенту пак остаётся доступным. Если после регистрации новых GUI пак меняется, онлайн-игрокам он отправляется повторно.

### Открытие GUI

```java
controller.gui(Key.key("myplugin:main")).open(player);
```

В тестовом плагине то же самое доступно командой `/advancedgui open <players> <gui>`.

### Загрузка GUI из YAML

```java
try (var in = getResource("gui/main.yaml")) {
    GuiTemplate template = yamlGuiLoader().read(in);
    controller.register(template);
}
```

Чтобы читать локальные текстуры рядом с YAML-файлом, используйте `read(Path)`:

```java
GuiTemplate template = yamlGuiLoader().read(getDataFolder().toPath().resolve("gui/main.yaml"));
```

```yaml
# gui/main.yaml
key: 'myplugin:main'
layout:
  type: 'chest'
  rows: 3
  buttons:
    - coordinates:
        - '0:0'
        - '8:2'
      display-provider:
        resource: 'minecraft:paper'
        name: '<bold>Нажми меня'
        description:
          lines:
            - '<gray>Подсказка'
        attributes:
          - 'glowing'
      interactions:
        - priority: 'normal'
          action: { type: 'send', content: 'Привет!', target: 'chat' }
        - priority: 'normal'
          action: 'close'
background:
  nodes:
    - resource: 'textures/background.png'
      horizontal-alignment: -8
```

Поле `resource` — либо ключ ресурса (`namespace:path`), либо путь к файлу относительно каталога YAML (расширение отбрасывается, namespace берётся из `key` GUI). Локальные файлы попадают в сгенерированный ресурспак, поэтому клиенту не нужно устанавливать плагин. Для кнопок доступны и ключи, и локальные файлы; фоновые узлы поддерживают только локальные файлы, потому что текстура фона генерируется в ресурспак и сопоставляется символу шрифта.

### Сборка GUI через builder API

```java
GuiTemplate template = GuiTemplate.gui(gui -> gui
    .key(Key.key("myplugin:main"))
    .background(background -> {})
    .lifecycleListenerRegistry(registry -> {})
    .layout(ChestLayoutTemplate.chestLayout(layout -> layout
        .rows(3)
        .lifecycleListenerRegistry(registry -> {})
        .button(ButtonTemplate.buttonTemplate(btn -> btn
            .addCoordinate(Coordinate.coordinate(0, 0))
            .addCoordinate(Coordinate.coordinate(8, 2))
            .displayProvider(SingleButtonDisplayProvider.singleButtonDisplayProvider(dp -> dp
                .display(ButtonDisplay.buttonDisplay(d -> d
                    .resource(new KeyResourceSource(Key.key("minecraft:paper")))
                    .name(Component.text("Нажми меня"))
                    .description(description -> {})
                    .addAttribute(ButtonAttribute.glowing())
                ))
            ))
            .interaction(ButtonInteraction.buttonInteraction(i -> i
                .priority(NamedPriority.NORMAL)
                .action(/* action */)
            ))
            .lifecycleListenerRegistry(registry -> {})
        ))
    ))
);
```

Обязательные свойства (`background`, `lifecycleListenerRegistry` на каждом уровне, `description` у `ButtonDisplay`) можно оставить пустыми, но задать их нужно: builder не подставляет значения по умолчанию.

### Анимированная кнопка

```yaml
display-provider:
  switch-duration: 1s
  displays:
    - resource: 'minecraft:red_wool'
      name: '<red>Состояние A'
    - resource: 'minecraft:green_wool'
      name: '<green>Состояние B'
```

```java
// или через builder
LoopedButtonDisplayProvider.loopedButtonDisplayProvider(dp -> dp
    .switchDuration(Duration.ofSeconds(1))
    .addDisplay(ButtonDisplay.buttonDisplay(d -> d
        .resource(new KeyResourceSource(Key.key("minecraft:red_wool")))
        .name(Component.text("Состояние A"))
        .description(description -> {})
    ))
    .addDisplay(ButtonDisplay.buttonDisplay(d -> d
        .resource(new KeyResourceSource(Key.key("minecraft:green_wool")))
        .name(Component.text("Состояние B"))
        .description(description -> {})
    ))
)
```

### Lifecycle-хуки

```java
GuiTemplate template = GuiTemplate.gui(gui -> gui
    .key(Key.key("myplugin:main"))
    .background(background -> {})
    .lifecycleListenerRegistry(registry -> registry
        // вызывается при создании runtime-объекта GUI
        .addListener(LifecycleListener.lifecycleListener(l -> l
            .pointcut(ObjectPointcut.objectConstructPointcut())
            .priority(NamedPriority.NORMAL)
            .action(ctx -> { /* инициализация */ })
        ))
        // вызывается каждый серверный тик
        .addListener(LifecycleListener.lifecycleListener(l -> l
            .pointcut(TickPointcut.beforeTickPointcut())
            .priority(NamedPriority.NORMAL)
            .action(ctx -> { /* обновить состояние */ })
        ))
    )
    .layout(/* ... */)
);
```

`LifecycleContext` отдаёт только `subject()` — сам объект, для которого сработал хук. Хуки `objectConstruct` и `beforeTick`/`afterTick` работают на уровнях GUI, layout и кнопки. Pointcutы `RegistrationPointcut` вызываются только при регистрации и снятии GUI с контроллера; отдельного события «GUI открыт для игрока» нет.

### GUI с наковальней (ввод текста)

```yaml
key: 'myplugin:search'
layout:
  type: 'anvil'
  buttons:
    - coordinates:
        - '2:0'
      display-provider:
        resource: 'minecraft:paper'
        name: 'Поиск'
      interactions:
        - priority: 'normal'
          action: 'close'
```

`AnvilLayoutTemplate` дополнительно поддерживает `InputUpdateListener` — слушатель, вызываемый при каждом изменении текста в поле наковальни.

### Кастомное действие

```java
public class TeleportActionInterpretContext implements ActionInterpretContext {
    // параметры, считанные из YAML
}

public class TeleportActionInterpreter implements ActionInterpreter<TeleportActionInterpretContext> {
    @Override
    public <AC extends ActionContext> ActionHandle<AC> interpretActionHandle(
            TeleportActionInterpretContext ctx, Class<AC> targetType) {
        // логика телепортации
    }
}
```

```yaml
# action_interpreters.yml (на classpath плагина)
- name: teleport
  context-parser: com.example.TeleportActionInterpretContextParser
  interpreter: com.example.TeleportActionInterpreter
```

После этого `teleport` доступен в YAML-описаниях кнопок наравне со встроенными `close` и `send`.

### Интеграция с сетевым стеком Minecraft

Клики по кнопкам перехватываются на уровне Netty-пайплайна — до того, как пакет попадает в ядро Minecraft. Никакого Bukkit Inventory API, никаких лишних событий: пакет `SERVERBOUND_CONTAINER_CLICK` поглощается библиотекой и до серверной логики не доходит. Оверхед на взаимодействие с GUI нулевой.

---

## Устройство

### Модель шаблонов

GUI описывается через трёхуровневую иерархию шаблонов: `GuiTemplate` → `LayoutTemplate` → `ButtonTemplate`. При открытии GUI для игрока шаблон инстанцируется в объекты времени выполнения (`Gui` → `Layout` → `Button`), сам шаблон при этом остаётся неизменным и переиспользуется.

### Координатная система

Положение кнопок задаётся в формате `col:row`. Одна кнопка может занимать несколько слотов — все перечисленные координаты получают один и тот же отображаемый предмет. Маппинг в индекс слота инвентаря выполняется через `CoordinateTranslator`: для chest это `row * 9 + col`.

### Система действий

При взаимодействии с кнопкой выполняются `ButtonInteraction` в порядке приоритета. Каждое действие разрешается через `ActionInterpreter`, зарегистрированный по имени. Встроенные: `close`, `send`.

### Загрузчик

`YamlGuiLoader` / `JsonGuiLoader` десериализует `GuiTemplate` из потока или `Path`. Кастомные типы (Adventure-компоненты, `Coordinate`, `Duration`, `SequencedSortedSet`, `ResourceSource`) обрабатываются отдельными `TypeSerializer`. Десериализация `Buildable`-интерфейсов работает через рефлексию: ключи конфига сопоставляются с методами builder'а по имени, `@Nullable`-свойства остаются необязательными.

При чтении через `read(Path)` локальные текстуры загружаются относительно каталога YAML; пути за пределы этого каталога отклоняются. При записи (`write`, команда `print`) локальный ресурс сериализуется как обычный ключ, а не как встроенные байты, поэтому такой вывод не восстанавливает исходные PNG.

### Ресурспак

`advancedgui-resourcepack` собирает zip-пак из локальных текстур: `pack.mcmeta`, шрифты `spaces` и `interface_font`, иконки предметов и item-модели. Фоновым изображениям назначаются символы из Private Use Area, кнопкам — собственные item-модели. Пак раздаётся встроенным HTTP-сервером (`ResourcePackHttpServer`) и отправляется игрокам через Adventure `sendResourcePacks`.

Ссылки на скачивание версионируются по SHA-1 (`/resourcepack/<sha1>.zip`), поэтому отправленный клиенту хэш всегда соответствует отдаваемому файлу, даже если после регистрации новых GUI пак пересобрался. Сборка zip детерминирована, а старые версии пака удерживаются в памяти ограниченное время.

### `@RecordInterface`

Annotation processor, генерирующий иммутабельный impl и fluent builder из интерфейса с геттерами. Используется для всех API-типов (`GuiTemplate`, `ButtonTemplate`, `ButtonDisplay` и др.). `@Nullable`-геттеры становятся необязательными свойствами builder'а, а загрузчик пропускает отсутствующие nullable-ключи.

---

## Разработка

```bash
./gradlew build
```

Проверить библиотеку вживую можно тестовым плагином:

```bash
./gradlew :advancedgui-platform-paper:platform-paper-test-plugin:runServer
```

Тестовый плагин лежит в `advancedgui-platform-paper/platform-paper-test-plugin` и показывает загрузку YAML, локальные текстуры и команду `advancedgui`.

## Лицензия

MIT. См. [LICENSE](LICENSE).
