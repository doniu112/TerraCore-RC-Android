# TerraCore-RC

Aplikacja Android (Kotlin + Jetpack Compose + Material 3) do sterowania modelami RC oraz podglądu telemetrii w czasie rzeczywistym przez Bluetooth i Wi-Fi, zaprojektowana z dedykowanymi interfejsami dla pojazdów użytkowych i maszyn ciężkich.

![Android](https://img.shields.io/badge/Android-Min%20SDK%2024%20%7C%20Target%2037-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Material 3](https://img.shields.io/badge/UI-Material%203-0061A4)

## Główne funkcje

### 14 klas pojazdów
Obsługa profili dla: `TRUCK`, `TRUCK_TRAILER`, `UNIMOG`, `DUMP_TRUCK`, `ARTICULATED_HAULER`, `TRACTOR`, `FORKLIFT`, `EXCAVATOR`, `LOADER`, `SNOWCAT`, `CRAWLER`, `BUGGY`, `ROVER`, `TRACKED`.

### Dedykowany kokpit ratraka — PistenBully 600 iTerminal HMI (`SNOWCAT`)
- **Widok górny (alpine grid):** izometryczny model czerwonego ratraka z ruchomym lemieszem, opcją wyciągarki (`ActiveWinch`), frezem (`AlpineFlexTiller`) oraz śladem świeżo wyratrakowanego śniegu.
- **Zegar i słupki:** okrągły wskaźnik obrotów i prędkości z pochyłami oraz 4 interaktywne słupki pionowe przeciągane palcem (lemiesz, obroty frezu, docisk frezu, naciąg wyciągarki).
- **SmartPad:** interaktywna mapa oświetlenia kabiny i wysięgnika z 3 scenami świetlnymi oraz panele sterowania lemieszem, frezem, wyciągarką i asystentami `(S)` / `(A)`.
- **Telemetria:** schemat diagnostyczny modułów magistrali (`BLADE`, `ECU`, `LINK`, `TILLER`), wskaźniki przechyłów i parametrów zasilania.

### Dedykowany kokpit Unimog — UNI-TOUCH (`UNIMOG`)
- Stylizowany kokpit, SmartPad i telemetria inspirowane systemem **Unimog UNI-TOUCH**.
- Obsługa wymiennego osprzętu roboczego (pług śnieżny, solarka, zamiatarka, żuraw itp.) oraz gotowy preset zgodny z projektem **MOG 1:7.4**.

### Konfigurowalny SmartPad i przyciski `F1–F6`
- Dowolne przypisywanie funkcji do 6 przycisków szybkiego dostępu `F1–F6` osobno dla każdego pojazdu.
- Edycja przez długie przytrzymanie przycisku, ikonę edycji obok `F6` lub zakładkę **F1–F6** w edytorze SmartPada.
- Pełna serializacja ustawień z zachowaniem wstecznej kompatybilności.

### Łączność i telemetria
- **Obsługiwane protokoły:**
  - Bluetooth Classic (`BT_SPP`)
  - Bluetooth Low Energy GATT UART (`BT_BLE`)
  - Wi-Fi WebSocket (`WIFI_WS`, domyślnie port `81`)
  - Wi-Fi TCP (`WIFI_TCP`, domyślnie port `4210`)
  - Wi-Fi UDP (`WIFI_UDP`, domyślnie port `4211`)
  - **Bench Test** (`BENCH_TEST`) — wbudowany symulator do testowania aplikacji bez odbiornika
- Automatyczne pobieranie konfiguracji po połączeniu z odbiornikiem.
- Konfigurowalna pojemność pakietu akumulatora (`batteryCapacityMah`) zapisywana lokalnie w bazie Room (`v6`).
- Rejestracja logów przejazdów, alarmy telemetrii oraz pełna obsługa 5 języków: **EN, PL, DE, FR, IT**.

## Struktura projektu

```text
app/src/main/java/com/example/
├── data/          # Baza Room, migracje, repozytoria i ustawienia
├── domain/        # Modele pojazdów, kodek telemetrii, presety
├── i18n/          # Tłumaczenia (EN, PL, DE, FR, IT)
├── transport/     # Implementacje BT SPP, BLE, Wi-Fi WS/TCP/UDP
├── ui/
│   ├── components/  # Wspólne wskaźniki i elementy kokpitu
│   ├── screens/     # Kokpit, SmartPad, Telemetria (w tym Unimog i Snowcat iTerminal)
│   └── theme/       # Paleta kolorów, typografia i kształty Material 3
└── viewmodel/     # Stan aplikacji i logika sterowania
```

## Wymagania i budowanie

- **Android Studio** (najnowsza wersja wspierająca AGP z Kotlinem)
- **JDK 11** lub nowszy
- `minSdk = 24`, `targetSdk = 37`

### Budowanie projektu (debug APK)
```bash
./gradlew :app:assembleDebug
```

### Uruchomienie testów jednostkowych
```bash
./gradlew :app:testDebugUnitTest
```

> **Uwaga:** klucze API i poufne zmienne środowiskowe nie są przechowywane w kodzie źródłowym — projekt korzysta z pliku `.env.example` i wtyczki Gradle Secrets. Nie należy dodawać do repozytorium prywatnych plików `.env` ani kluczy podpisu.
