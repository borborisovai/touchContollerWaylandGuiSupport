# TouchController Wayland GUI Support

**RU** · [English](#english)

Вспомогательный мод для [Minecraft 1.21.1 (Fabric)](https://fabricmc.net/) + [TouchController](https://github.com/TouchController/TouchController/),
который включает сенсорное управление в **стандартных GUI игры** (инвентарь, верстак, сундуки, меню настроек, чат, кнопки и т.д.) на **Wayland**.

## Зачем это нужно

* Minecraft Java использует **GLFW**, а у GLFW **нет поддержки тачскрина вообще**.
* На Wayland композитор **не эмулирует мышь** для касаний (в отличие от Windows/X11), поэтому
  касания не доходят ни до `Mouse`, ни до экранов (`Screen`) — GUI полностью игнорирует touchscreen.
* У **TouchController** есть собственный нативный Wayland-бэкенд
  ([`proxy/server/linux/wayland.cpp`](https://github.com/TouchController/TouchController/blob/master/touchcontroller/proxy/server/linux/wayland.cpp)),
  который слушает `wl_touch` рядом с GLFW. Но эти касания используются **только для кнопок самого TouchController**:
  как только открыт какой-либо GUI, TouchController их отбрасывает
  ([`RenderEvents.kt`](https://github.com/TouchController/TouchController/blob/master/touchcontroller/common/event/render/RenderEvents.kt):
  `if (GameState.inGui) touchStateModel.clearPointer()`).

Итог: на Wayland касания работают только на кастомных кнопках TouchController и нигде больше.
Этот мод закрывает именно этот пробел — **не переизобретая Wayland-код**, а переиспользуя
нативную обработку касаний TouchController.

## Как это работает

```
wl_touch (композитор)
   └─ libproxy_server_wayland.so  (нативная часть TouchController)
        └─ WaylandPlatform.pollEvent()  → ProxyMessage (AddPointerMessage / RemovePointerMessage)
             ├─ TouchController: свои кнопки управления (как и раньше)
             └─ этот мод (mixin в pollEvent): снимок касаний → события мыши для открытого Screen
```

1. `WaylandPlatformMixin` (mixin с `remap = false` по имени класса TouchController) перехватывает
   каждое сообщение, которое TouchController опрашивает из нативного Wayland-бэкенда.
   Сообщение не изменяется — TouchController продолжает работать как прежде.
2. `TouchControllerBridge` читает координаты касания (нормализованные 0..1, как у TouchController)
   через рефлексию — поэтому **TouchController не нужен на этапе компиляции** и его внутренние
   классы могут немного меняться между версиями.
3. `TouchGuiController` превращает касания в события мыши для текущего экрана:
   * первое касание → `Screen.mouseClicked(x, y, button)`
   * движение пальца → `Screen.mouseMoved(x, y)` + `Screen.mouseDragged(x, y, button, dx, dy)`
   * отпускание → `Screen.mouseReleased(x, y, button)`
   * второй палец (вертикальное движение) → `Screen.mouseScrolled(...)` — прокрутка списков
4. `MouseAccessor` двигает «невидимую» мышь (`Mouse.x`/`Mouse.y`) вместе с пальцем, поэтому
   подсветка кнопок и тултипы предметов следуют за пальцем.
5. `TouchIndicatorRenderer` рисует кружок в точке касания (на тачскрине курсора не видно).

Палец, который **уже лежал на экране** в момент открытия GUI (например, палец, которым нажали
кнопку инвентаря в TouchController), игнорируется до отпускания — случайных кликов в инвентаре не будет.

Бонус: собственные экраны настроек TouchController (они построены на библиотеке `combine` и тоже
принимают ввод через ванильные `mouseClicked`/`mouseMoved`/`mouseScrolled`) становятся
сенсорными тоже.

## Структура проекта

| Файл | Роль |
| --- | --- |
| `input/TouchControllerBridge` | разбор сообщений TouchController (рефлексия), без Minecraft-классов |
| `input/TouchGuiController` | конечный автомат «касание → мышь», без Minecraft-классов |
| `input/GuiMouseTarget` | интерфейс «стороннего мира» (экран, координаты, курсор) |
| `client/MinecraftGuiMouseTarget` | реализация `GuiMouseTarget` поверх `MinecraftClient`/`Screen` |
| `mixin/WaylandPlatformMixin` | перехват `WaylandPlatform#pollEvent()` (`remap = false`) |
| `mixin/MouseAccessor` | доступ к `Mouse#x`/`Mouse#y` (виртуальный курсор) |
| `mixin/TouchControllerGuiMixinPlugin` | mixin пропускается, если TouchController нет/он изменился |
| `render/TouchIndicatorRenderer` | кружок в точке касания |

Логика, не зависящая от Minecraft, покрыта unit-тестами (`src/test/java`, JUnit 5):

```bash
./gradlew test
```

## Установка

1. Minecraft **1.21.1**, загрузчик **Fabric**.
2. [Fabric API](https://modrinth.com/mod/fabric-api) для 1.21.1.
3. [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) (нужен самому TouchController).
4. [TouchController](https://modrinth.com/mod/touchcontroller) (Fabric-версия).
5. Этот мод — положить jar в папку `mods`.

Мод **обязан** использоваться вместе с TouchController (он объявлен как зависимость в `fabric.mod.json`).

## Настройки

Файл `config/touchcontroller-gui.json` (создаётся при первом запуске):

| Параметр | По умолчанию | Описание |
| --- | --- | --- |
| `enabled` | `true` | Включить сенсорное управление в GUI |
| `moveVirtualCursor` | `true` | Двигать виртуальную мышь за пальцем (подсветка, тултипы) |
| `showTouchIndicator` | `true` | Рисовать кружок в точке касания |
| `twoFingerScroll` | `true` | Второй палец прокручивает список под первым |
| `scrollSensitivity` | `1.0` | Скорость прокрутки (отрицательное значение — инвертировать) |
| `clickButton` | `0` | Какую кнопку мыши эмулирует касание: `0` — левая, `1` — правая |
| `debugLogging` | `false` | Подробный лог событий |

## Сборка

```bash
./gradlew build          # готовый мод: build/libs/touchcontroller-wayland-gui-support-*.jar
./gradlew test           # unit-тесты логики касаний
./gradlew genSources     # (опционально) исходники Minecraft в IDEA
```

Требуется JDK 21+ (проект собирается под `release 21`).
В репозитории есть GitHub Actions workflow (`.github/workflows/build.yml`): он собирает мод,
прогоняет тесты и дополнительно проверяет jar (наличие классов, подставленная версия в
`fabric.mod.json`, ремаппинг mixin-аннотаций в intermediary-имена).

Порт на другую версию Minecraft = поменять `minecraft_version`/`yarn_mappings`/`fabric_version`
в `gradle.properties` и сверить имена методов в `MinecraftGuiMouseTarget` (остальной код от
версии Minecraft не зависит).

## Ограничения

* Работает на **Wayland** (через Wayland-бэкенд TouchController). На X11/Windows тач в GUI
  и так эмулируется ОС/композитором как мышь.
* Как и у TouchController, нормализация координат предполагает совпадение размеров
  `wl_surface` и буфера кадра; при дробном HiDPI-масштабировании возможна небольшая
* неточность (наследуется от TouchController).
* Проверяйте игру в **полноэкранном режиме** — как и у TouchController, оконный режим Wayland
  может вести себя по-разному в зависимости от композитора.
* Если TouchController изменит внутренние имена классов (`WaylandPlatform`, `AddPointerMessage`),
  мод отключит перехват и сообщит об этом в логе (mixin пропускается через `IMixinConfigPlugin`).

## Отладка

В логе при запуске:

```
[TouchController GUI] Loaded (enabled: true, touchcontroller: true, wayland tap: true)
```

`touchcontroller: false` — не установлен TouchController; `wayland tap: false` — класс
`WaylandPlatform` не найден (не та версия/сборка TouchController).

## Лицензия

Код мода — **LGPL-3.0-or-later** (как и у TouchController). Смотрите [LICENSE](LICENSE).

---

# English

Helper mod for **Minecraft 1.21.1 (Fabric)** + [TouchController](https://github.com/TouchController/TouchController/)
that enables **touch input in vanilla GUIs** (inventories, crafting tables, menus, chat, buttons, ...) on **Wayland**.

## Why

* Minecraft uses **GLFW**, which has no touch support at all.
* On Wayland the compositor does **not** emulate a mouse for touch events (unlike Windows/X11),
  so touches never reach `Mouse`/`Screen` and GUIs ignore the touchscreen completely.
* **TouchController** ships its own native Wayland backend that listens for `wl_touch`, but those
  pointers only drive TouchController's own on-screen buttons: as soon as a GUI is open it drops them
  (`RenderEvents: if (GameState.inGui) touchStateModel.clearPointer()`).

This mod reuses TouchController's native touch handling (instead of reinventing it) and replays
the touches as mouse events for the currently open screen.

## How it works

1. `WaylandPlatformMixin` (`remap = false`, target by class name) observes every message
   TouchController polls from its native Wayland backend; the message is left untouched.
2. `TouchControllerBridge` reads the normalized (0..1) touch coordinates via reflection, so
   TouchController is not needed at compile time.
3. `TouchGuiController` converts them into `mouseClicked` / `mouseMoved` / `mouseDragged` /
   `mouseReleased` / `mouseScrolled` calls on the open `Screen`.
4. `MouseAccessor` moves the invisible virtual mouse with the finger, so hover highlights and
   tooltips follow it; `TouchIndicatorRenderer` draws a ring at the touch position.

A finger that was already down when the screen appeared (e.g. the one that pressed a
TouchController button which opened the inventory) is ignored until released — no accidental clicks.

Bonus: TouchController's own config screens (built with the `combine` library, which also takes
input through vanilla `mouseClicked`/`mouseMoved`/`mouseScrolled`) become touch operable as well.

The Minecraft-independent logic (`TouchControllerBridge`, `TouchGuiController`) is covered by
JUnit 5 tests in `src/test/java`; run them with `./gradlew test`.

## Install

Fabric 1.21.1 + [Fabric API](https://modrinth.com/mod/fabric-api) + [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) + [TouchController](https://modrinth.com/mod/touchcontroller) (Fabric build) + this mod in `mods/`.

## Build

```bash
./gradlew build
```

Requires JDK 21+. Settings live in `config/touchcontroller-gui.json` (see the table above).

## License

LGPL-3.0-or-later, see [LICENSE](LICENSE).
