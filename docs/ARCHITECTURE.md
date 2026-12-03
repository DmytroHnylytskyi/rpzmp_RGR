# Архітектура застосунку AeroGrid

Документ описує архітектуру мобільного застосунку «AeroGrid — ВЕС Моніторинг», призначеного для оперативного моніторингу, інженерного аналізу та інформаційної підтримки диспетчера вітрової електростанції.

## 1. Призначення та межі системи

Застосунок є клієнтською частиною SCADA-контуру: він відображає оперативні показники вітропарку, накопичує історію телеметрії, формує прогнози, підтримує геопросторовий реєстр станцій, збирає дані сенсорів пристрою та інформує оператора про відхилення.

До складу системи входять:

- оперативна панель вітропарку та керування складом турбін;
- потокова телеметрія на Kotlin Coroutines і Flow;
- локальна база даних Room та аналітика;
- REST-клієнт із JWT-автентифікацією та RBAC;
- геопросторовий модуль (OpenStreetMap, GPS, формула Гаверсінуса);
- підсистема сенсорів і порогів;
- локальні інтерактивні сповіщення та WorkManager;
- графіки MPAndroidChart;
- користувацькі Compose-компоненти.

Система не є серверною SCADA: вона не керує фізичними приводами турбін, а працює з телеметрією, довідниками, прогнозами та користувацькими сценаріями. Для автономної демонстрації REST-обмін емулюється вбудованим інтерцептором.

## 2. Архітектурний патерн

Застосунок побудовано за MVVM з одностороннім потоком даних:

```
┌─────────────────────────────────────────────────────────────┐
│ UI: Jetpack Compose + Navigation                            │
│ екрани, компоненти, collectAsState, події користувача       │
└───────────────────────────┬─────────────────────────────────┘
                            │ стан (StateFlow) / події
┌───────────────────────────▼─────────────────────────────────┐
│ ViewModel: стан екрана, combine, stateIn, viewModelScope    │
│ ChartsViewModel, SensorPanelViewModel, WindForecastViewModel│
└───────────────────────────┬─────────────────────────────────┘
                            │ виклики репозиторіїв
┌───────────────────────────▼─────────────────────────────────┐
│ Repository: єдине джерело істини, кеш, агрегація, правила   │
│ WindStationRepository, WindForecastRepository,              │
│ SensorTelemetryRepository, DispatcherAuthRepository         │
└───────────────────────────┬─────────────────────────────────┘
                            │
┌───────────────────────────▼─────────────────────────────────┐
│ DataSource / Platform: Room, Retrofit, DataStore,           │
│ SensorManager, SharedPreferences, WorkManager               │
└─────────────────────────────────────────────────────────────┘
```

Ключові принципи:

1. **Односпрямований потік.** UI не звертається до Room або Retrofit напряму; усі дані надходять через ViewModel.
2. **Реактивність.** Стан описується `StateFlow`; складні екрани комбінують кілька потоків через `combine` і публікують єдиний незмінний `UiState`.
3. **Ізоляція платформи.** Чиста логіка (фізична модель, пороги, агрегація, протоколи) винесена в об'єкти без Android SDK і покрита JVM-тестами.
4. **Єдине джерело істини.** Для станцій, телеметрії, сенсорів і сповіщень існує один репозиторій; екрани не створюють власних копій бізнес-даних.
5. **Інверсія залежностей на рівні контейнера.** `AppContainer` створює єдині екземпляри бази, мережевого клієнта, репозиторіїв, сенсорів і сповіщень.

## 3. Структура пакетів

```
ua.kpi.windpower
├── MainActivity.kt              // Scaffold, нижня навігація, NavHost
├── navigation/Screen.kt         // Типізовані маршрути та аргументи
├── di/AppContainer.kt           // Service Locator
├── data/
│   ├── TurbineModel.kt          // Модель турбіни та статуси
│   ├── TurbineFleet.kt          // Оперативний склад парку (in-memory)
│   ├── WindParkModel.kt         // Фізична модель Cut-in/MPPT/Pitch/Cut-out
│   ├── WindPowerCalculator.kt   // Закон Беца
│   ├── Validators.kt            // Валідація форм, SHA-256
│   ├── auth/                    // JWT, DataStore, AuthInterceptor
│   ├── charts/                  // Часові ряди та агрегати
│   ├── datasource/              // Local/Remote джерела прогнозів
│   ├── db/                      // Room: entity, DAO, database, repository
│   ├── geo/                     // GPS-трекер, геометрія, геостанції
│   ├── network/                 // NetworkMonitor, ErrorHandler, ErrorLogger
│   ├── notifications/           // Канали, AlertNotifier, WorkManager
│   ├── remote/                  // Retrofit, DTO, mock backend
│   ├── repository/              // WindForecastRepository
│   ├── sensors/                 // Сенсори, пороги, CPS-модель
│   └── stream/                  // WindTelemetryFlowEngine
└── ui/
    ├── components/              // StatCard, StatusChip, SensorVectorDial, Sparkline
    ├── screens/                 // 14 екранів
    ├── theme/                   // Темна тема Eco-Tech
    └── viewmodels/              // 8 ViewModel
```

## 4. Функціональні модулі

### 4.1 Оперативний моніторинг і парк турбін

- `TurbineFleet` — спільне джерело даних парку; CRUD і розрахунок телеметрії.
- `WindParkModel` — чиста фізична модель: штиль, MPPT, Pitch-стабілізація, Cut-out.
- `WindPowerCalculator` — розрахунок за законом Беца.
- `DashboardScreen` — зведена потужність, Canvas-анімація ротора, метеопресети.
- `TurbineFleetScreen` — CRUD турбін із валідацією.

### 4.2 Потокова телеметрія

- `WindTelemetryFlowEngine` — холодні потоки давача й прогнозу, `map`, `filter`, `debounce`, `combine`, `zip`, `retryWhen`, `catch`, гарячі `SharedFlow`.
- `WindTelemetryViewModel` — стан потоку, поріг фільтрації, журнал подій.
- `TelemetryMvvmScreen` — діагностичний екран інженерних потоків.

### 4.3 Локальна база даних

- `WindStationDatabase` — Room v4 із шістьма entity та міграціями 1→2→3→4.
- `WindStationDao`, `WindDispatcherDao`, `WindForecastCacheDao` — CRUD, `Flow`-запити, `AVG`, транзакції.
- `WindStationRepository` — реактивні читання, перевірка унікальності, транзакційна вставка.
- `DispatcherAuthRepository` — локальна автентифікація за SHA-256.
- `DatabaseHistoryScreen` — історія, аналітика, пошук і сортування.

### 4.4 Мережа, REST і автентифікація

- `RetrofitClient` — OkHttp + Gson + `AuthInterceptor` + `MockWindBackendInterceptor`.
- `WindApiService` — станції, прогнози, статистика, генерація, login/register, RBAC-ендпоінти.
- `RemoteWindDataSource` — REST-джерело; `RoomLocalWindDataSource` — локальний кеш.
- `WindForecastRepository` — TTL-кеш, fallback, CRUD, сортування, агрегати.
- `AuthDataStore`, `JwtUtils`, `RemoteAuthRepository` — токен, роль, профіль.
- `NetworkErrorHandler`, `AndroidNetworkMonitor`, `FileErrorLogSink` — обробка збоїв.

### 4.5 Геопросторовий модуль

- `WindStationsMapViewModel` — `combine` живого списку ВЕС, пошуку, фільтрів і сортування.
- `AndroidLocationTracker` — `callbackFlow` над `LocationManager`, runtime-дозволи.
- `WindGeoStation`, `GeoDistanceCalculator` — відстань за формулою Гаверсінуса.
- `WindGeoMapView` — osmdroid або автономний Canvas-радар.
- `StationsMapScreen`, `StationDetailScreen` — список, карта, деталі.

### 4.6 Сенсори, пороги та сповіщення

- `PhoneSensorSource` — апаратні сенсори через `callbackFlow`.
- `CpsTelemetrySimulator` — температура генератора, струм, напруга 35 кВ.
- `SensorTelemetryRepository` — об'єднання потоків, історія, якість, журнал подій.
- `SensorThreshold`, `SensorThresholdEvaluator`, `SensorThresholdCodec` — пороги та їх збереження.
- `AlertNotifier`, `AlertActionReceiver`, `NotificationChannels` — локальні сповіщення з діями.
- `ScadaWorkScheduler`, `ScadaHealthWorker`, `AlertReminderWorker` — WorkManager.
- `SensorPanelScreen`, `NotificationsScreen` — панель сенсорів і центр сповіщень.

### 4.7 Графіки та кастомні компоненти

- `EnergySeriesBuilder` — детерміновані часові ряди й агрегати.
- `ChartsViewModel`, `ChartsScreen` — MPAndroidChart `CombinedChart` і `BarChart`.
- `SensorVectorDial` — Canvas-компонент із комасною шкалою, вектором і дугою.
- `Sparkline` — мініатюрні тренди.

## 5. Модель даних Room

| Таблиця | Призначення | Ключові поля |
|---|---|---|
| `wind_stations` | Довідник ВЕС | id, name, location, installedCapacityMw, turbinesCount, plantType, status, latitude, longitude, description |
| `wind_power_records` | Історія потужності | id, stationId → wind_stations.id, value |
| `wind_speed_records` | Історія швидкості вітру | id, stationId → wind_stations.id, value |
| `wind_voltage_records` | Історія напруги | id, stationId → wind_stations.id, value |
| `wind_dispatchers` | Облікові записи | id, login (unique), fullName, email, shift, sms_alerts, password_hash, role |
| `wind_forecasts_cache` | Кеш прогнозів | id, stationId, date, windSpeedMps, predictedPowerMw, temperatureC, turbulencePercent, notes |

Дочірні таблиці телеметрії пов'язані зі станцією зовнішнім ключем `ON DELETE CASCADE` та індексом `stationId`. Вставка станції разом із телеметрією виконується в `@Transaction`.

## 6. Основні потоки даних

### 6.1 Оперативна телеметрія

```
TurbineFleet → DashboardScreen
WindParkModel → TurbineFleet → DashboardScreen
WindPowerCalculator → TurbineFleet
```

### 6.2 Потокова телеметрія

```
WindTelemetryFlowEngine (cold flow) → map/filter/combine/zip
        → WindTelemetryViewModel (StateFlow/SharedFlow) → TelemetryMvvmScreen
```

### 6.3 Сенсори та сповіщення

```
SensorManager → PhoneSensorSource ─┐
CpsTelemetrySimulator ─────────────┴→ SensorTelemetryRepository
        → SensorThresholdEvaluator → AlertPolicy → Alerts StateFlow
        → AlertNotifier → NotificationManager
        → WorkManager (periodic/reminder)
        → SensorPanelScreen / NotificationsScreen
```

### 6.4 Прогноз і REST

```
WindForecastViewModel → WindForecastRepository
        → RoomLocalWindDataSource (cache) / RemoteWindDataSource
        → RetrofitClient → OkHttp → MockWindBackendInterceptor / real server
```

### 6.5 Карта та GPS

```
LocationManager → AndroidLocationTracker (callbackFlow)
        → WindStationsMapViewModel (combine з Room і фільтрами)
        → StationsMapScreen → WindGeoMapView (osmdroid/Canvas)
        → StationDetailScreen
```

## 7. Обробка помилок і крайових випадків

- Мережеві коди `400/401/403/404/500/503` централізовано перетворюються в зрозумілі повідомлення; для тимчасових збоїв виконується retry.
- Відсутність мережі активує fallback на локальний кеш Room.
- Для Flow-конвеєрів застосовано `retryWhen` і `catch`, щоб збій одного джерела не зупиняв екран.
- Для сенсорів відсутній давач позначається як `UNAVAILABLE`, а не як помилка застосунку.
- Для сповіщень використано гістерезис і правила `AlertPolicy`, щоб уникнути дублювання подій.
- Для форм — єдині валідатори та розмежовані повідомлення про помилки.

## 8. Відповідність вимогам РГР

| Вимога | Реалізація |
|---|---|
| MVVM + ViewModel | 8 ViewModel у `ui/viewmodels` |
| LiveData/StateFlow | `StateFlow`, `MutableStateFlow`, `combine`, `stateIn` |
| Room: Entity, DAO, Repository | `data/db/*`, 6 entity, 3 DAO, 2 repository |
| Retrofit REST API | `data/remote/*`, `RetrofitClient`, `WindApiService` |
| Jetpack Compose + Navigation | `ui/screens/*`, `navigation/Screen.kt`, `MainActivity` |
| Kotlin Flow | `WindTelemetryFlowEngine`, `SensorTelemetryRepository`, Room `Flow` |
| JUnit для ViewModel/Repository | `ChartsViewModelTest`, `ModulesTest`, repository-тести |
| minSdk 24, targetSdk ≥ 34 | minSdk 24, targetSdk 37 |
| Kotlin ≥ 1.9, Version Catalogs | Kotlin 2.2.10, `gradle/libs.versions.toml` |

## 9. Архітектурні компроміси

1. **Service Locator замість DI-фреймворку.** `AppContainer` простий і прозорий для навчального проєкту, але ускладнює юніт-тестування AndroidViewModel. Для РГР це задокументовано; чисті ViewModel і репозиторії тестуються напряму.
2. **Демонстраційний mock-backend.** Дозволяє повністю відтворити REST-контракт без сервера. У промисловій експлуатації JWT підписується на сервері.
3. **In-memory оперативний парк.** `TurbineFleet` відображає поточний стан парку; історія зберігається в Room. Для реальної SCADA потрібна синхронізація з польовим контролером.
4. **Частина ViewModel залежить від `Application`.** Це прийнятний компроміс для Android; критична бізнес-логіка винесена в чисті об'єкти й покрита тестами.

## 10. Напрямки розвитку

- Перехід від Service Locator до Hilt/Koin із конструкторним впровадженням.
- Серверна JWT-автентифікація та OAuth2/OpenID Connect.
- MQTT/WebSocket для реальної телеметрії замість симулятора.
- Зберігання журналу сповіщень у Room із міграціями.
- Розширення UI-тестів на всі критичні сценарії.
- Експорт звітів у PDF/CSV та інтеграція з корпоративними BI-системами.
