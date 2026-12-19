# QQShield

**Paper/Leaf 26.3+ · Java 25 · автор AllF1RE0**

Плагин для серверов, где PvP живёт по расписанию: ночью PvP включается, днём —
выключается, а пропустить ночь можно голосованием. Плюс PvP-арена с раундами,
наградами и комбат-тегами, защита новичков и куча мелочей, которые обычно
приходится дописывать руками.

- **Изменения по версиям:** [CHANGELOG.md](CHANGELOG.md)
- **Правки, разборы и чек-листы проверки:** [CHANGES_AND_TESTS.md](CHANGES_AND_TESTS.md)

---

## Возможности

**Режимы дня и ночи**
- Своё расписание для каждого мира: `pve-start-tick` / `pvp-start-tick`.
- PvP днём блокируется, ночью включается; gamerule keepInventory переключается сам.
- Режим «сервер пуст — ничего не трогаем» (`online-check`).
- Принудительная смена режима командой `/qqshield mode <мир> <pvp|pve|auto>`.
- Статус-бар PVE/PVP, алерт смены фазы для PlaceholderAPI, эффекты дня по серии
  голосований.

**Голосование за пропуск ночи**
- Порог в процентах, автоматический старт с наступлением ночи, таймер, кулдаун.
- Исключения: операторы, AFK, креатив/спектатор/адвенчер, скрытые (vanish),
  право обхода.
- Авто-голос: ложь на кровать и поза GSit.
- Боссбар голосования со стадиями текста и цветом по заполнению.

> Если вместе с голосованием появляется оверлей `X/Y players sleeping` — это не
> QQShield, а собственное сообщение ядра Leaf/Purpur. Оно берёт `Y` из gamerule
> `playersSleepingPercentage`. Чтобы убрать его, установите пустую строку:
> `settings.messages.sleeping-players-percent: ''` в `purpur.yml`.

**PvP-арена**
- Регионы WorldGuard, комбат-теги, блокировка выхода (движением и телепортом),
  наказание за релог в бою, заблокированные команды с белым списком.
- Раунды: отсчёт старта, длительность, пауза между раундами, бонусный раунд,
  победитель по убийствам или «последний выживший».
- Визуал: боссбар с таймером, экшнбар с убийствами, титулы, kill-feed, частицы.
- 14 настраиваемых звуков.
- Лимиты игроков, награды (за раунд, по раундам, победителю и проигравшим),
  порог присутствия (анти-фарм), выталкивание влетевших на элитрах.

**Защита новичков (ServerProtection)**
- Боссбар, режим игры, запреты (ломать/ставить/бить/лить/поджигать), учёт
  наигранного времени, команды при входе и выходе.

**Интеграции**
- PlaceholderAPI (расширение `qqshield`), WorldGuard (+ свой флаг `pvp-phase`),
  WorldEdit, Minepacks, GSit, EssentialsX / CMI (AFK), CMI / Essentials (vanish).

---

## Требования

| | |
|---|---|
| Сервер | Paper / Leaf **26.3+** (Minecraft 1.21.11+) |
| Java | **25** (обязательно, иначе `UnsupportedClassVersionError`) |
| Обязательные плагины | нет |
| Необязательные | PlaceholderAPI, WorldGuard (арена и PvP-зоны), Minepacks, GSit, EssentialsX / CMI |

---

## Установка

1. Скопируйте `QQShield-1.0.0.jar` в папку `plugins/`.
2. Запустите сервер — плагин создаст:
   ```
   plugins/QQShield/
   ├── config.yml          # все настройки (с комментарием к каждому ключу)
   ├── lang.yml            # все сообщения (с комментарием к каждому ключу)
   └── data/               # рабочие данные (protection.yml и т.д.)
   ```
3. Настройте `config.yml`:
   - `worlds` — ваши миры и расписание;
   - `vote.percent` — какой процент голосов нужен;
   - `arena.regions` — регионы арены (если нужна арена).
4. Перезапустите сервер или выполните `/qqshield reload`.

> `config-version: 2` — серверный конфиг **не перезаписывается**: недостающие ключи
> подставляются из дефолтов, новые разделы дописываются в файл сами.

---

## Сборка (для разработчиков)

```powershell
# из папки проекта
.\build.bat                       # сборка
.\build.bat -Deploy "C:\server\plugins"   # сборка + копирование jar в сервер
```

Скрипт `build.ps1` собирает без Maven (javac + jar). Нужны API-jar'ы:

```powershell
.\build.ps1 -ApiDir "C:\path\server_api" -ServerJar "C:\path\server\server.jar"
```

| Аргумент | Назначение |
|---|---|
| `-ApiDir` | папка с `leaf-*.jar` и `PlaceholderAPI-*.jar` |
| `-ServerJar` | `server.jar` (Paper/Leaf) — берётся из вложенных библиотек |
| `-Deploy` | папка `plugins` сервера: готовый jar копируется туда |
| `-PapiJar`, `-LeafJar`, `-GuavaJar` | явные пути, если авто-поиск не подошёл |

Результат: `target\QQShield-1.0.0.jar`.

---

## Команды

Главная команда — `qqshield` (алиас `qqs`). Алиасы и названия меняются в `config.yml`
(`command.name`, `command.aliases`, `commands.*.aliases`).

| Команда | Что делает |
|---|---|
| `/qqshield help` | справка |
| `/qqshield vote` (алиас `/sleep`) | проголосовать за пропуск ночи |
| `/qqshield vote off` | снять свой голос |
| `/qqshield vote info` | состояние голосования |
| `/qqshield vote start` / `stop` | начать / остановить голосование (админ) |
| `/qqshield info [мир]` | текущая фаза и расписание мира |
| `/qqshield mode <мир> <pvp\|pve\|auto>` | принудительно сменить режим мира |
| `/qqshield reload` | перезагрузить конфиги |
| `/qqshield diag [мир]` | диагностика мира и фаз |
| `/qqshield diag vote` | кто участвует в голосовании и кто почему нет |
| `/qqshield arena start\|stop\|finish\|reset\|next\|status\|debug` | управление ареной |
| `/qqshield timer start\|stop\|resume\|remove\|list` | именованные таймеры (обратные отсчёты) |
| `/qqshield protection status\|reset\|finish <игрок>` | управление защитой новичков |

---

## Права

| Право | По умолчанию | Описание |
|---|---|---|
| `qqshield.use` | все | базовый доступ к командам |
| `qqshield.vote` | все | голосование за пропуск ночи |
| `qqshield.info` | все | информация о фазе |
| `qqshield.mode` | op | принудительная смена режима, `diag` |
| `qqshield.reload` | op | перезагрузка конфигов |
| `qqshield.admin` | op | полный доступ (включает mode, reload, protection.admin) |
| `qqshield.bypass.pvp` | op | бить игроков в PVE, не получать уведомлений о фазах |
| `qqshield.bypass.sleep` | op | ложиться спать и пропускать ночь в PVP-фазе |
| `qqshield.bypass.vote` | false | быть исключённым из голосования (не считается в %) |
| `qqshield.vote.include` | false | **вернуть** в голосование (даже оператору / креативу / скрытому) |
| `qqshield.vote.ignore.bypass` | false | старое имя `qqshield.vote.include` (псевдоним) |
| `qqshield.effects.bypass` | false | не получать эффекты дня |
| `qqshield.protection.bypass` | false | освободить от защиты новичка (точная проверка) |
| `qqshield.protection.admin` | op | `/qqshield protection ...` |
| `qqshield.bypass.arena` | op | игнорировать ограничения арены (выход, команды) |
| `qqshield.arena.admin` | op | `/qqshield arena ...` |
| `qqshield.timer.admin` | op | `/qqshield timer ...` (таймеры) |

> Важно: `qqshield.vote.include` **возвращает** игрока в голосование, а не наоборот.
> Права считаются **явно выданными** — оператору не хватает «всех прав» автоматически.

---

## Настройка

В `config.yml` комментарий есть **над каждым ключом**. Разделы:

| Раздел | Про что |
|---|---|
| `command`, `commands` | имя команды и алиасы подкоманд |
| `online-check` | что делать, пока сервер пуст |
| `debug`, `time-format` | отладка и формат времени |
| `worlds` | расписание PVE/PVP по мирам |
| `pvp` | блокировка PvP в PVE и право обхода |
| `keep-inventory` | `EVENT` или `GAMERULE`, что сохранять в PVE |
| `sleep` | запрет сна и пропуска ночи сном |
| `vote` | всё про голосование (порог, исключения, урон, боссбар) |
| `status-bar`, `alert`, `notify` | статус-бар, алерт для PAPI, уведомления |
| `effects` | эффекты дня по серии голосований |
| `hooks.minepacks` | рюкзаки Minepacks |
| `ServerProtection` | защита новичков |
| `pvp-regions` | PvP-зоны (флаг WorldGuard `pvp-phase`) |
| `arena` | вся арена |

---

## Голосование: как это работает

1. С наступлением ночи (или командой `vote start`) начинается голосование.
2. Порог = `vote.percent` процентов от **учитываемых** игроков.
3. Учитываются только те, кто может голосовать: в управляемом мире (если
   `only-managed-worlds`), не в исключении, не AFK.
4. Исключения: операторы (`ignore-ops`), AFK (`ignore-afk`), режимы из
   `ignore-gamemodes`, скрытые (`ignore-vanished`), право `qqshield.bypass.vote`.
   Вернуть игрока в голосование — `qqshield.vote.include`.
5. Голосовать можно командой `/qqshield vote`, ложью на кровать или позой GSit.
   Авто-голос не шлёт сообщений.
6. Урон по голосовавшему может снять голос (`vote.damage.mode`: OFF / ALWAYS / DELAY).
7. Порог набран → ночь плавно перематывается в день (`vote.complete.skip-seconds`).
   Урон по голосовавшему прерывает перемотку (`abort-on-damage`).

Диагностика: `/qqshield diag vote` показывает всех онлайн, кто учтён, кто проголосовал
и кто не участвует **с причиной**.

### Тишина вне управляемых миров

При `vote.only-managed-worlds: true` (по умолчанию) игроки в мирах, которых нет в
разделе `worlds` (незер, энд, любой свой мир), **полностью игнорируются**:

- не входят в знаменатель (не порог, а онлайн);
- не могут голосовать;
- **не получают вообще никаких сообщений** голосования — ни «проголосуйте»,
  ни «голосовать можно только в основном мире», ни уведомлений об исключении
  (даже если причина `world` есть в `vote.excluded-notify.reasons`);
- не видят боссбар голосования, а `%qqshield_vote_*%` и
  `%qqshield_night_skip_progress%` у них пустые.

Если перейти в незер после голосования — голос снимается автоматически.

### Что отменяет голос

Порядок проверки (`vote.damage`):

1. причина из `ignore-causes` — **никогда** не отменяет голос;
2. если задан `reset-causes` — отменяют **только** перечисленные причины
   (и источники `PLAYER` / `MOB`, если они указаны);
3. если `reset-causes` пуст:
   - урон **от игрока** (PvP, включая стрелы) — отменяет голос всегда;
   - урон **от мобов** — по `mob-damage-resets-vote` (по умолчанию **нет**);
   - урон **от окружения** (лава, падение, удушье) — отменяет голос.

```yaml
vote:
  damage:
    ignore-causes: [VOID, FALL, SUFFOCATION]   # никогда не отменяют
    reset-causes: []                            # пусто = правила по умолчанию
    mob-damage-resets-vote: false               # мобы не отменяют голос
```

Примеры `reset-causes` (можно смешивать причины и источники):

```yaml
reset-causes: [PLAYER, LAVA]                 # только PvP и лава
reset-causes: [ENTITY_ATTACK, SUFFOCATION, DROWNING]  # любые существа + удушье
reset-causes: [MOB, PROJECTILE]              # мобы и снаряды
```

Причины берутся из `EntityDamageEvent.DamageCause` (`LAVA`, `SUFFOCATION`,
`DROWNING`, `WITHER`, `FIRE`, `POISON`, `FALL`, `VOID`, `ENTITY_ATTACK`,
`PROJECTILE`, `THORNS`, `STARVATION` и т.д.). Неизвестное имя пишется
предупреждением в консоль и игнорируется.

Тот же фильтр применяется и к прерыванию перемотки ночи
(`vote.complete.abort-on-damage`, `abort-on-mob-damage`).

---

## Таймеры (обратные отсчёты)

Именованные таймеры — для проверок вроде «нельзя спавнить босса, пока тикает таймер».
Таймеры живут в `data/timers.yml` и переживают перезапуск сервера.

**Команда** (право `qqshield.timer.admin`):

```
/qqshield timer start <название> <длительность> [all|ник]   # запустить
/qqshield timer stop   <название> [all|ник]                 # остановить (остаток замораживается)
/qqshield timer resume <название> [all|ник]                 # продолжить остановленный
/qqshield timer remove <название> [all|ник]                 # удалить
/qqshield timer list                                        # список таймеров
```

Длительность: `3600`, `90s`, `10m`, `2h`, `1d`, `1h30m`. Без ника — таймер для всех
(`all`), с ником — личный таймер игрока.

**Заполнители:**

```
%qqshield_timer_<таймер>%              остаток в секундах (100000000)
%qqshield_timer_<таймер>_dd:hh:mm%    «04:04:02»
%qqshield_timer_<таймер>_ddд hhч mmм%  «04д 04ч 02м»
%qqshield_timer_<таймер>_mm%          всего минут (6002)
%qqshield_timer_<таймер>_hh%          всего часов
%qqshield_timer_<таймер>_ss%          всего секунд
%qqshield_timer_<ник>_<таймер>%       таймер конкретного игрока
%qqshield_timer_<ник>_<таймер>_mm%    личный таймер, всего минут
%qqshield_timer_<таймер>_active%      yes — идёт, no — остановлен/нет
%qqshield_timer_<таймер>_exists%      yes — таймер существует
%qqshield_timer_<ник>_<таймер>_active%  проверка личного таймера игрока
%qqshield_timer_<таймер>_state%       running | stopped
%qqshield_timer_<таймер>_total%       полная длительность в секундах
%qqshield_timer_<таймер>_started%     когда запущен (дд.ММ.гггг ЧЧ:ММ:СС)
%qqshield_timer_<таймер>_ends%        когда закончится
%qqshield_timer_<таймер>_owner%       владелец (ник или «все»)
%qqshield_timer_<таймер>_name%        имя таймера
%qqshield_timers_active%              yes — идёт хоть один таймер
%qqshield_timers_count%               сколько всего таймеров
%qqshield_timers_list%                список имён через запятую
```

Форматы: `dd` (дни), `hh` (часы), `mm` (минуты), `ss` (секунды) и их комбинации.
**Один токен = всего в этой единице** (`mm` → 6002 минут), **в составном формате
старшая единица — всего, младшие — компоненты** (`dd:hh:mm` → «04:04:02»,
`mmм ssс` → «60м 00с», `hh:мм` → «100:02»). Внутри формата можно писать свой
текст: `%qqshield_timer_boss_Осталось mmм%` → «Осталось 02м».
Регистр текста и формата сохраняется как написан (`&6Доступно!` не станет
`&6доступно!`).

### Время или текст

В заполнитель можно вписать **свой текст** — он показывается, когда таймер
не существует, не запущен или истёк. Формат: `<таймер>_<формат>_<текст>`.

```
%qqshield_timer_bossvedma_active_hhч mmм_&6доступно!%
```

| Таймер | Результат |
|---|---|
| идёт | «05ч 30м» (в указанном формате) |
| не существует / не запущен / истёк | «&6доступно!» |

Варианты:

```
%qqshield_timer_<таймер>_<формат>_<текст>%   время (в формате) или текст
%qqshield_timer_<таймер>_<текст>%             время (в секундах) или текст
%qqshield_timer_<таймер>_active_<текст>%      «yes» (идёт) или текст
%qqshield_timer_<ник>_<таймер>_<формат>_<текст>%  личный таймер игрока
```

### Свои тексты для «да/нет»

Через `|` в одном заполнителе можно задать **два** своих текста —
«когда таймер запущен» и «когда не запущен»:

```
%qqshield_timer_bossvedma_active_&6Доступно|&cНе доступно%
```

| Таймер | Результат |
|---|---|
| запущен | `&6Доступно` |
| не запущен / остановлен / истёк / **не существует** | `&cНе доступно` |

Если первая часть пустая — показывается время до конца:

```
%qqshield_timer_bossvedma_dd:hh:mm_|&cНе доступно%   →  «04:04:02» или «&cНе доступно»
```

Текст — это всё, что стоит после формата: можно писать цвета (`&6`, `&#RRGGBB`),
пробелы и подчёркивания (`&6_не_доступно`). Символ `%` в тексте использовать
нельзя — он закрывает заполнитель. Текст не должен выглядеть как формат
(`dd`, `hh`, `mm`, `ss`) и как имя модификатора (`active`, `exists`…).

Префикс `qqshield_timer_` и `qqshield_timers_` работают одинаково:
`%qqshield_timer_bossvedma%` = `%qqshield_timers_bossvedma%`.
(`qqshield_timers_active`, `_count`, `_list` — общие по серверу.)

### Авто-формат времени (`_auto`)

`%qqshield_timer_<таймер>_auto%` — время, где единицы подбираются автоматически:
осталось больше суток — показываются часы, больше часа — часы и минуты, и т.д.

```
%qqshield_timer_bossvedma_auto%          →  «47ч 59м 59с»  (осталось 1д 23ч 59м 59с)
%qqshield_timer_bossvedma_auto_&cНе запущен%  →  время или «&cНе запущен»
```

Правила и подписи единиц настраиваются в `config.yml`, раздел `timers.format`:

```yaml
timers:
  format:
    units:
      day: "д"
      hour: "ч"
      minute: "м"
      second: "с"
    separator: " "
    rules:
      - if: days          # осталось больше суток
        show: [hour, minute, second]
      - if: hours         # осталось больше часа
        show: [hour, minute, second]
      - if: minutes       # осталось больше минуты
        show: [minute, second]
      - if: always        # всегда (последнее правило)
        show: [second]
    text-not-running: ""  # текст, когда таймер не запущен
```

- `if` — условие: `days`, `hours`, `minutes`, `always`. Срабатывает **первое**
  подходящее правило (сверху вниз).
- `show` — какие единицы показывать: `day`, `hour`, `minute`, `second`.
  Можно смешивать: `[day, hour, minute]` → «1д 23ч 59м».
- `total: false` — старшая единица по модулю («23ч 59м 59с»), по умолчанию `true`
  (старшая единица всего: «47ч 59м 59с»).
- `units` — подписи единиц (можно «день», «часы», «минуты» вместо «д», «ч», «м»).
- `separator` — разделитель между единицами.
- `text-not-running` — текст, когда таймер не запущен (в заполнителе можно
  переопределить: `%qqshield_timer_<таймер>_auto_&cНе запущен%`).

**Ники с подчёркиванием не ломают разбор.** Плагин сначала ищет известные имена
таймеров, потом известных игроков (от длинных к коротким), поэтому
`%qqshield_timer_Ruslan_Gamer_boss_mm%` и `%qqshield_timer_{player_name}_boss_mm%`
работают одинаково. Если таймер не найден — заполнитель пустой.

Личный таймер игрока перекрывает общий: если у игрока есть личный таймер с таким
именем — в его заполнителе показывается личный, у остальных — общий.

---

## PvP-арена

**Включение:** `arena.Enabled: true`, регионы в `arena.regions`
(`"world:spawn-pvp"` — мир:регион, либо просто `"spawn-pvp"` — во всех мирах).

**Мастер-выключатель `arena.match`:**
- `true` (по умолчанию) — полная система арены: матчи и раунды, отсчёты,
  боссбар/экшнбар, сообщения и звуки, тег боя, блокировка команд, дроп
  инвентаря, респавн на арене, награды, телепорты;
- `false` — **только зона PvP**: урон в регионе разрешён (решает `PvpListener`),
  а всё остальное выключено. Арена работает как обычная PvP-зона без механик.

**Жизненный цикл:**
```
вход в регион → ожидание игроков (min) → отсчёт timer-start → раунд (round-duration)
  → пауза round-delay → следующий раунд → … → отсчёт timer-stop → финал
```

**Лимиты игроков:** `arena.players.min` / `arena.players.max`. Переполненная арена не
пускает никого (игрок отталкивается назад). Для отдельных регионов —
`arena.players.overrides` (`"world:spawn-pvp": "2/10"`).

**Завершение** — `arena.finish.mode`:
| Режим | Что делает |
|---|---|
| `COMMANDS` (по умолчанию) | выполняет `finish.commands`, например `asConsole! cmi spawn %player_name% -s` — каждый уходит на свой спавн |
| `NEAREST` | ближайшее безопасное место **за пределами** региона (у каждого своё) |
| `SAFE_ZONE` | телепорт в `arena.safe-zone` (одна точка для всех) |
| `RANDOM` | случайные координаты рядом с safe-zone |
| `TELEPORT_SPAWN` | на `rounds.spawn-x/y/z` |
| `NONE` | ничего не делать |

Если команда не сработала (например, нет CMI) — через 5 тиков игрока всё равно
выносит за пределы региона.

**Без телепорта — `arena.finish.teleport: false`:** никто никуда не телепортируется:
не выполняются ни режим `mode`, ни команды `finish.commands` (часто это телепорт),
ни страховочный вынос за пределы региона. `stop-commands` и награды при этом
выполняются. Полезно, если игроки уходят с арены сами.

**Награды** (команды, `asConsole!` и `asPlayer!`):
```yaml
arena:
  rounds:
    rewards-enabled: true
    rewards:                              # общая награда за раунд
      - "asConsole! minecraft:give %player_name% gold 1"
    rewards-by-round:                    # отдельно по раундам
      1:
        - "asConsole! minecraft:give %player_name% iron 1"
      3:
        - "asConsole! minecraft:give %player_name% diamond 1"
  finish:
    rewards-enabled: true
    rewards:
      winner:
        - "asConsole! minecraft:give %player_name% diamond 1"
      losers:
        - "asConsole! minecraft:give %player_name% iron 1"
```

Награда за раунд выдаётся **в конце раунда** и только тем, кто досидел
`reward-min-presence-percent` (по умолчанию 70 % времени раунда). Это и защита от
«зашёл-вышёл-зашёл» ради наград.

**Инвентарь на арене:** `arena.InventoryDrop: true` — при смерти вещи падают на землю,
**даже днём при `keepInventory = true`**, и не остаются в инвентаре (без дюпа).

**Летуны:** `arena.push-out` — влетевшие на элитрах или телепортированные внутрь
не попадают на арену: их выносит за пределы региона в ближайшее безопасное место
(ищется твёрдая поверхность с двумя блоками воздуха, чтобы не застрять).

**Бой:** комбат-тег (`combat.tag-seconds`), блокировка выхода (`block-move-exit`,
`block-teleport-exit`), `on-exit: KILL | TELEPORT_BACK`, наказание за релог
(`combat.logout`), список заблокированных команд (`combat.blocked-commands`).

**Границы арены:**
- PvP на арене — только между игроками **одного региона**: с арены наружу и
  снаружи внутрь бить нельзя (иначе можно было бы убить игрока за пределами
  арены днём и выиграть, оставаясь в безопасности);
- боевой тег ставят и **снаряды** (стрелы, «питомцы») — бой только стрелами
  тоже продлевает запрет выхода;
- убийство засчитывается, только если жертва **на той же арене** и идёт
  **активный раунд**;
- респавн на арене (`respawn-in-arena`) — только если игрок умер **на арене**
  (умер где-то ещё — обычный респавн);
- выход с сервера = выход с арены (игрок не занимает место участника);
- заблокированные команды проверяются и **по подкоманде**: «/cmi home»
  блокируется по «home», но «/cmi msg go home» — нет;
- ограничение новичка (`ServerProtection`) на арене **не снимается**
  (WorldGuard на арене перекрывается — арена это зона PvP).

---

## PvP-зоны (флаг WorldGuard)

Флаг `pvp-phase` (имя меняется в `pvp-regions.flag`) разрешает PvP круглосуточно.
После установки плагина добавь флаг в нужный регион WorldGuard:

```
/rg flags add spawn-pvp pvp-phase -g
```

Вход и выход из зоны показывают сообщения (`pvp-regions.entry/exit`).

---

## Защита новичков (ServerProtection)

`ServerProtection.Enabled: true` — новые игроки получают ограничения на
`RequiredMinutes` минут. Ограничения (`Restrict`): `BREAK`, `PLACE`, `ATTACK_PLAYERS`,
`BUCKETS`, `IGNITE`. Режим игры (`Mode`), боссбар, команды при входе и выходе
(`StartCommands` / `EndCommands`). Освободить игрока — право `qqshield.protection.bypass`
(точная проверка: оператор и wildcard не освобождают автоматически).

---

## Заполнители (PlaceholderAPI)

Расширение `qqshield`. Работают и без PlaceholderAPI — внутри плагина и в сообщениях.

**Фазы**
```
%qqshield_phase%                    %qqshield_phase_localized%
%qqshield_forced%                   %qqshield_is_managed%
%qqshield_next_phase%               %qqshield_next_change%
%qqshield_next_change_seconds%      %qqshield_phase_alert%
```
Суффикс мира: `%qqshield_phase_world%`, `%qqshield_next_change_world_nether%` и т. п.

**Голосование**
```
%qqshield_vote_active%      %qqshield_vote_votes%       %qqshield_vote_needed%
%qqshield_vote_remaining%   %qqshield_vote_percent%     %qqshield_vote_state%
%qqshield_vote_has_voted%   %qqshield_vote_left%        %qqshield_night_skip_progress%
```

**Защита новичков**
```
%qqshield_protection_active%  %qqshield_protection_left%  %qqshield_protection_left_seconds%
%qqshield_protection_left_minutes%  %qqshield_protection_played%  %qqshield_protection_required%
%qqshield_protection_percent%  %qqshield_protection_exempt%
```

**Арена**
```
%qqshield_arena_combat%        %qqshield_arena_opponent%      %qqshield_arena_time_left%
%qqshield_arena_damage_dealt%  %qqshield_arena_damage_taken%  %qqshield_arena_tag%
%qqshield_arena_in_arena%      %qqshield_arena_region%        %qqshield_arena_in_pvp_region%
%qqshield_arena_round%         %qqshield_arena_round_total%   %qqshield_arena_kills%
%qqshield_arena_is_participant%  %qqshield_arena_phase%       %qqshield_arena_players%
%qqshield_arena_round_time_left%  %qqshield_arena_players_list%
%qqshield_arena_x%             %qqshield_arena_y%             %qqshield_arena_z%
%qqshield_arena_spawn_x%       %qqshield_arena_spawn_y%       %qqshield_arena_spawn_z%
%qqshield_arena_winner_x%      %qqshield_arena_winner_y%      %qqshield_arena_winner_z%
%qqshield_arena_loser_x%       %qqshield_arena_loser_y%       %qqshield_arena_loser_z%
%qqshield_arena_finish_mode%   %qqshield_arena_min_players%  %qqshield_arena_max_players%
```

**Таймеры**
```
%qqshield_timer_<таймер>%              %qqshield_timer_<таймер>_dd:hh:mm%
%qqshield_timer_<таймер>_mm%           %qqshield_timer_<ник>_<таймер>%
```

Пример для боссбара или скорборда:
```
⚔ Бой с %qqshield_arena_opponent% | Урон: %qqshield_arena_damage_dealt% | Выход через %qqshield_arena_time_left%с
```

---

## Каналы вывода

Любое сообщение (в `lang.yml` и в `config.yml`) может уходить не только в чат:

| Формат | Куда |
|---|---|
| `обычный текст` | чат |
| `actionbar! текст` | экшнбар (5 с) |
| `actionbar:10! текст` | экшнбар на 10 с |
| `bossbar! текст` | временный боссбар (5 с) |
| `bossbar:10! текст` | временный боссбар на 10 с |
| `title! текст` | титул (тайминг по умолчанию) |
| `title:10:40:10! текст` | титул (вход:стойка:уход в тиках) |

У титула **вторая строка** (после `\n`) идёт в **сабтайтл**:

```yaml
entry: 'title:10:40:10! &c&lАрена\n&7Здесь разрешено сражаться!'
```

`\n` можно писать прямо в YAML (плагин сам превратит его в перенос строки) —
работает и в одинарных кавычках, и в двойных.

---

## Диагностика

```
/qqshield diag [мир]     время мира, фаза, режим, skipping, флаг PVP, состояние голосования
/qqshield diag vote      кто учитывается в пороге, кто проголосовал, кто не участвует и почему
/qqshield arena debug     состояние арены: включена, регионы, WorldGuard, фаза, участники
```

При старте и после `/qqshield reload` плагин пишет в консоль состояние арены
и предупреждение, если WorldGuard недоступен.

---

## Обновление

1. Замените jar в `plugins/`.
2. Скопируйте новые ключи из `config.yml` (из репозитория или из
   `server-config\config.yml`) в свой серверный конфиг — **значения не трогаются**,
   `config-version` остаётся `2`, файл не перезаписывается.
3. Перезапустите сервер или `/qqshield reload`.

---

© AllF1RE0 · QQShield
