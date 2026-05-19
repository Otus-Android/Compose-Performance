# Compose Performance Workshop

Воркшоп по производительности Compose

## Baseline Profiles

Baseline Profile — это список «горячих» классов и методов, которые ART компилирует AOT при установке приложения. Это ускоряет первый старт и первые кадры экранов.

### Как сгенерировать

1. Запустите эмулятор (или подключите устройство). Проверить можно так:
   ```bash
   adb devices
   ```

2. Запустите Gradle-таску:
   ```bash
   ./gradlew :app:generateReleaseBaselineProfile
   ```

   Что произойдёт:
   - Соберутся два APK: `:app` в варианте `nonMinifiedRelease` и `:measure` (тестовый APK с макробенчмарками).
   - Оба APK установятся на устройство.
   - Запустится тест `BaselineProfileGenerator#generateBaselineProfiles` (см. `measure/src/main/java/ru/otus/compose/perf/measure/baselineprofiles/BaselineProfileGenerator.kt`). UI Automator пройдёт по сценариям приложения 3 раза.
   - Профиль будет снят с устройства, отфильтрован и сохранён в исходники.

   Чтобы пересобрать профиль принудительно (без кеша Gradle):
   ```bash
   ./gradlew :app:generateReleaseBaselineProfile --rerun-tasks
   ```

### Где лежит результат

```
app/src/release/generated/baselineProfiles/
├── baseline-prof.txt   # основной профиль (методы для AOT-компиляции)
└── startup-prof.txt    # стартовый профиль (используется для оптимизации запуска)
```

Эти файлы коммитятся в репозиторий — так релизные сборки и CI не зависят от запуска макробенчмарков.

### Конфигурация устройств

В `measure/build.gradle.kts` блок `baselineProfile { ... }`:

- `useConnectedDevices = true` — генерация идёт на уже подключённом устройстве/эмуляторе (вы видите, как UI Automator кликает по приложению).
- `managedDevices += "pixel6Api33"` — альтернативный путь: Gradle сам поднимет headless-эмулятор Pixel 6 API 33, прогонит профиль и выключит его. Полезно для CI.

### Как профиль попадает в Google Play

При сборке релиза:

```bash
./gradlew :app:bundleRelease
```

Плагин `androidx.baselineprofile` автоматически:
1. Читает `baseline-prof.txt` из `generated/baselineProfiles/`.
2. Компилирует его в бинарный формат `profgen` (`baseline.prof` + `baseline.profm`).
3. Кладёт в AAB по пути `BUNDLE-METADATA/com.android.tools.build.profiles/`.

Проверить, что профиль попал в AAB:

```bash
unzip -l app/build/outputs/bundle/release/app-release.aab | grep prof
```

Google Play раздаёт скомпилированный профиль вместе с APK на устройства пользователей, и ART использует его при установке.

## Macrobenchmarks

Макробенчмарки измеряют реальные пользовательские сценарии: время старта приложения, плавность скролла, длительность кастомных трейс-секций. Запускаются через `androidx.benchmark.macro` поверх UI Automator на отдельной тестовой APK.

Бенчмарки в проекте лежат в `measure/src/main/java/ru/otus/compose/perf/measure/`, например `MenuScreenBenchmark.kt`.

### Какой эмулятор использовать

Официально макробенчмарки **должны запускаться на реальном устройстве** — цифры с эмулятора нерепрезентативны и эмулятор может крашиться под нагрузкой. Для учебных целей в проекте включён флаг `androidx.benchmark.suppressErrors = "EMULATOR"`, который разрешает запуск на AVD.

Проверенная стабильная конфигурация AVD:
- **Device:** Pixel 6
- **System image:** API 33 (Tiramisu), AOSP
- **RAM:** 4 GB+, Internal storage: 6 GB+

Pixel 8 / API 35 AVD имеет известные проблемы со стабильностью под макробенчмарк-нагрузкой (adbd может отвалиться во время выкачки трейса с устройства).

### Как запустить

В Android Studio: открыть нужный бенчмарк-класс и нажать ▶ рядом с тестом.

Из терминала:

```bash
./gradlew :measure:connectedBenchmarkReleaseAndroidTest \
  --tests "ru.otus.compose.perf.measure.MenuScreenBenchmark.accelerateHeavyScreenCompilationFull"
```

Что произойдёт:
1. Соберётся `:app` в варианте `benchmarkRelease` (релизная конфигурация с включённым R8, но с `profileable` манифестом — чтобы трейсы были читаемыми).
2. Соберётся `:measure` (тестовый APK с бенчмарками).
3. Оба APK установятся на подключённое устройство.
4. Запустится тест. Macrobenchmark несколько раз (`iterations`) повторит сценарий, замерит метрики и снимет Perfetto-трейс на каждой итерации.
5. Результаты будут выгружены с устройства на хост.

### Где лежат результаты

```
measure/build/outputs/connected_android_test_additional_output/benchmarkRelease/connected/<Имя AVD>/
├── <TestClass>_<test>_iter000_<timestamp>.perfetto-trace   # системный трейс итерации
├── <TestClass>_<test>_iter001_<timestamp>.perfetto-trace
└── ru.otus.compose.perf.measure-benchmarkData.json         # числовые метрики
```

Удобная точка входа — HTML-отчёт:

```
measure/build/reports/androidTests/connected/benchmarkRelease/index.html
```

В нём по каждому тесту видны метрики (`frameDurationCpuMs` P50/P90/P95/P99, длительности `TraceSectionMetric`-секций) и есть прямые ссылки на Perfetto-трейсы.

### Как смотреть Perfetto-трейс

- **[ui.perfetto.dev](https://ui.perfetto.dev)** — перетащить файл `.perfetto-trace` в браузер. Видна полная таймлайн-картина: кадры, CPU, ваши `TraceSectionMetric`-секции (например, `ImagePlaceholder`, `ItemIngredient`), скролл-жесты, GC.
- **Android Studio** — двойной клик по `.perfetto-trace` открывает встроенный вьюер.

В папке [`trace-examples/`](trace-examples/) лежит пример трейса с прогона `MenuScreenBenchmark` — можно открыть и посмотреть, как выглядит результат, не запуская бенчмарк самому.

### Метрики

В `MenuScreenBenchmark` собираются:
- `FrameTimingMetric` — длительности отрисовки кадров (поиск джанков).
- `TraceSectionMetric("ImagePlaceholder", Sum)` и др. — суммарная длительность пользовательских `trace("…") { … }` секций. Полезно для измерения «своих» участков кода.

`CompilationMode.Full()` в тесте принудительно AOT-компилирует всё приложение перед замером — это даёт верхнюю границу производительности. Для измерения эффекта baseline profile используйте `CompilationMode.Partial(BaselineProfileMode.Require)`.

### Если эмулятор отваливается во время теста

Симптомы: `SyncException: Writing local file failed!` в `onAfterEach`, затем `device offline`. Это значит эмулятор зависал/упал во время выгрузки трейса. Что делать:

1. Переключиться на Pixel 6 API 33 AVD (см. выше).
2. Cold Boot + Wipe Data текущего AVD.
3. Перезапустить adb: `adb kill-server && adb start-server`.
4. Уменьшить размер выгружаемых данных: временно отключить `androidx.benchmark.fullTracing.enable` в `measure/build.gradle.kts`.