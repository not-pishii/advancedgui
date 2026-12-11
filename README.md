# advancedgui

Библиотека для создания GUI на основе инвентарей в Paper-плагинах с декларативным описанием через YAML и программным builder API.

Актуальная версия — `1.0.0`, целевая платформа — Paper `1.21.5`, Java 21.

| Суть хайпа | Описание |
|---|---|
| **YAML или код** | GUI описывается в файле или кодом, результат одинаковый |
| **Нулевой оверхед на клики** | Перехват на уровне Netty, до ядра Minecraft не доходит |
| **Анимированные кнопки** | Looped display provider с настраиваемым интервалом смены |
| **Lifecycle-хуки** | На каждом уровне: GUI, layout, кнопка; pointcutы на открытие и тик |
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
    implementation("me.supcheg.advancedgui:advancedgui-platform-paper:1.0.0")
}
```

`advancedgui-platform-paper` транзитивно подключает `advancedgui-api`, `advancedgui-api-loader` и `advancedgui-resourcepack`. Нужен Java 21 и Paper `1.21.5`.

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

Контроллер поднимает HTTP-сервер с ресурспаком и отправляет его игрокам при входе. `serverAddress` — хост, по которому клиенты достучатся до сервера; `serverPort` — порт HTTP-сервера. Если пак меняется после регистрации новых GUI, онлайн-игрокам он отправляется повторно.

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

Поле `resource` — либо ключ ресурса (`namespace:path`), либо путь к файлу относительно каталога YAML (расширение отбрасывается, namespace берётся из `key` GUI). Локальные файлы попадают в сгенерированный ресурспак, поэтому клиенту не нужно устанавливать плагин.

### Сборка GUI через builder API

```java
GuiTemplate template = GuiTemplate.gui(gui -> gui
    .key(Key.key("myplugin:main"))
    .layout(ChestLayoutTemplate.chestLayout(layout -> layout
        .rows(3)
        .button(ButtonTemplate.buttonTemplate(btn -> btn
            .coordinate(Coordinate.coordinate(0, 0))
            .coordinate(Coordinate.coordinate(8, 2))
            .displayProvider(SingleButtonDisplayProvider.singleButtonDisplayProvider(dp -> dp
                .display(ButtonDisplay.buttonDisplay(d -> d
                    .resource(new KeyResourceSource(Key.key("minecraft:paper")))
                    .name(Component.text("Нажми меня"))
                    .attribute(BuiltinButtonAttributes.GLOWING)
                ))
            ))
            .interaction(ButtonInteraction.buttonInteraction(i -> i
                .priority(NamedPriority.normal())
                .action(/* action */)
            ))
        ))
    ))
);
```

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
    .display(ButtonDisplay.buttonDisplay(d -> d
        .resource(new KeyResourceSource(Key.key("minecraft:red_wool")))
        .name(Component.text("Состояние A"))
    ))
    .display(ButtonDisplay.buttonDisplay(d -> d
        .resource(new KeyResourceSource(Key.key("minecraft:green_wool")))
        .name(Component.text("Состояние B"))
    ))
)
```

### Lifecycle-хуки

```java
GuiTemplate template = GuiTemplate.gui(gui -> gui
    .key(Key.key("myplugin:main"))
    .lifecycleListenerRegistry(registry -> registry
        // вызывается при открытии GUI для игрока
        .listener(LifecycleListener.lifecycleListener(l -> l
            .pointcut(RegistrationPointcut.postRegisterPointcut())
            .priority(NamedPriority.normal())
            .action(ctx -> ctx.source().audience().sendMessage(
                Component.text("GUI открыт")
            ))
        ))
        // вызывается каждый серверный тик
        .listener(LifecycleListener.lifecycleListener(l -> l
            .pointcut(TickPointcut.beforeTickPointcut())
            .priority(NamedPriority.normal())
            .action(ctx -> { /* обновить состояние */ })
        ))
    )
    .layout(/* ... */)
);
```

Тот же механизм работает на уровне `LayoutTemplate` и `ButtonTemplate`.

### GUI с наковальней (ввод текста)

```yaml
key: 'myplugin:search'
layout:
  type: 'anvil'
  buttons:
    - coordinates:
        - '2:0'
      display-provider:
        texture: 'minecraft:paper'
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

### Ресурспак

`advancedgui-resourcepack` собирает zip-пак из локальных текстур: `pack.mcmeta`, шрифты `spaces` и `interface_font`, иконки предметов и item-модели. Фоновым изображениям назначаются символы из Private Use Area, кнопкам — собственные item-модели. Пак раздаётся встроенным HTTP-сервером (`ResourcePackHttpServer`) и отправляется игрокам через Adventure `sendResourcePacks`.

### `@RecordInterface`

Annotation processor, генерирующий иммутабельный impl и fluent builder из интерфейса с геттерами. Используется для всех API-типов (`GuiTemplate`, `ButtonTemplate`, `ButtonDisplay` и др.). `@Nullable`-геттеры становятся необязательными свойствами builder'а, а загрузчик пропускает отсутствующие nullable-ключи.

---

## Лицензия

MIT. См. [LICENSE](LICENSE).
