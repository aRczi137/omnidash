# OmniDash

Aplikacja na Androida w języku Blood (0.0.23) do zarządzania konsolą Xbox 360 z Omni360 przez helper na PC. Ma 11 języków interfejsu (dokładnie tych samych co dashboard Omni360), domyślny angielski przy pierwszym uruchomieniu, łączenie kodem QR z ekranu PC, współdzielone z konsolą i helperem klucze archive.org oraz animowane potwierdzenia i błędy. Styl graficzny jest zgodny z Omni360 (ciemne tło `#161616`, zieleń Xbox, karty squircle, fonty Inter i Space Grotesk, ikony Phosphor).

## Gotowy pakiet do uruchomienia

W katalogu `screenshots/` są zrzuty z finalnej wersji zrobione na emulatorze API 34:

- `01_wizard_welcome.png` — ekran powitalny kreatora (angielski domyślny);
- `02_languages_en_default.png` — wybór języka z 11 pozycjami i zaznaczonym `English (Canada)`;
- `03_qr_pair_step.png` — krok skanowania kodu QR;
- `04_pair_success_overlay.png` — klatka animowanego ekranu sukcesu połączenia;
- `05_home_en.png` — ekran główny po przejściu z kreatora;
- `06_store_en_keys_ok.png` — Sklep po angielsku z zieloną odznaką `Keys OK` (klucze wzięte z konsoli, bez wpisywania na telefonie);
- `07_camera_scanner.png` — natywny skaner QR Camera2 z ramką i animowaną linią;
- `08_error_feedback.png` — przykład czerwonej ramki błędnego tokenu i czerwonego toasta z błędem HTTP 401.

Katalog `dist/` zawiera komplet do uruchomienia:

- `OmniDash.apk` — pakiet aplikacji podpisany kluczem debug (w środku m.in. ZXing core 3.5.3 i licencja Apache-2.0 w `assets/licenses/zxing.txt`).
- `Omni360Helper.exe` — rozszerzony helper na Windows z trasami `/api/dash/*`, stroną kodu QR na loopbacku i współdzieleniem kluczy archive.org. Stockowy helper z oficjalnych wydań nie ma tych rozszerzeń; uruchom ten plik zamiast stockowego.
- `START-TUTAJ.txt` — skrócona instrukcja krok po kroku po polsku (UTF-8 z BOM, czytelna w Notatniku Windows).

Szybkie uruchomienie:

1. Zamknij dotychczasowy helper w zasobniku systemowym (**Quit**), żeby zwolnił port 36061.
2. Uruchom `dist/Omni360Helper.exe`. Domyślny folder danych to `%LOCALAPPDATA%\Omni360Helper` — jeśli stockowy helper używał tego samego folderu, zachowają się parowanie z konsolą (`pairing.json`), kolejka PC i dotychczasowe klucze (`archiveorg.json`).
3. W menu zasobnika odznacz **Install updates automatically** (albo wpisz `"manual_updates": true` w `settings.json` w folderze danych helpera), żeby automatyczna aktualizacja nie podmieniła tego buildu stockowym wydaniem. Gdy Windows zapyta o zaporę, zezwól na sieciach prywatnych (przy profilu sieci **Publiczny** zezwól aplikacji w zaporze lub zmień profil sieci domowej na prywatny).
4. Zainstaluj `OmniDash.apk` na telefonie w tej samej sieci Wi-Fi co PC (`adb install -r OmniDash.apk` lub otwarcie pliku APK na telefonie). Po pierwszej animacji przejdź kreator: **Get started → język → Continue → Scan QR code** i zeskanuj kod z menu zasobnika helpera (**Connect phone with QR…**) albo zielony przycisk **Connect phone with QR…** na stronie **Download games on this PC**. Telefon sam wpisze adres i token, sprawdzi połączenie i przejdzie do ekranu głównego.
5. Dla zakładek Pliki i Gry na konsoli włącz FTP: **Settings → General → FTP → Yes** (w Omni360 domyślnie wyłączony; port 21, konto `xboxftp` / `xboxftp`).

## Pierwsze uruchomienie i łączenie bez wpisywania danych

- **Kreator pierwszego uruchomienia** (`wizard.blood`, flaga `onboarded` w ustawieniach):
  1. Ekran powitalny z logo i opisem możliwości, przycisk **Get started** (`OnboardNext`).
  2. Wybór języka — domyślnie zaznaczony jest `English (Canada)`, tak jak w dashboardzie. Zmiana działa natychmiast (`SetLang`).
  3. Krok kodu QR z instrukcją, przyciskiem aparatu **Scan QR code**, przyciskiem **Pick QR from image** i opcją ręczną **Enter address and token manually**, która otwiera zwykły ekran Ustawień (dzięki temu pola hosta i tokenu korzystają z jednych, stałych ścieżek FQN).
  - Aplikacja **nie przechodzi do Home przed potwierdzeniem połączenia**: po otrzymaniu kodu (skaner, obrazek lub deep link) ustawia stan `pair_state = "connecting"`, pokazuje spinner łączenia i uruchamia `/api/dash/status`.
  - Przy HTTP 200 użytkownik ląduje na Home z pełnoekranową kartą animowanego checka (`uc_success_overlay`, ~1,65 s), a `onboarded = true` oraz host, token i język zapisują się na telefonie.
  - Przy błędzie (np. 401 albo brak odpowiedzi) użytkownik zostaje na kroku QR i widzi kartę błędu z animowanym czerwonym krzyżykiem, wstrząsem i lokalizowanym powodem (`pair_err_ms`). Back zamyka oczekiwanie na połączenie lub cofa o jeden krok kreatora; na pierwszym kroku kreatora zamyka aplikację.
  - **Nieudane połączenie nie nadpisuje zapisanej konfiguracji na dysku.** Flaga `pair_save_on_success` powoduje, że adres i token trafiają do `omnidash_settings.json` dopiero po odpowiedzi 200. Przycisk „Sprawdź bez zapisywania” (`Check`) ustawia `pair_save_on_success = false`, więc nawet po udanym teście nie nadpisuje zapisanego pliku.
- **Trzy drogi kodu QR i linków:**
  1. Skaner w aplikacji (`QrScanner.java`): natywna nakładka Camera2 nad `BloodView` (`TextureView` z obrotem i skalowaniem do wypełnienia ekranu bez rozciągania, `ImageReader` `YUV_420_888` odczytywany z płaszczyzny Y, dekodowanie `QRCodeReader` z ZXing na osobnym `HandlerThread` co najmniej 140 ms między próbkami). Ramka rysowana przez `FinderView` z linią poruszającą się sinusoidalnie tam i z powrotem (bez skoków przy zapętleniu). Wymaga uprawnienia `CAMERA` pytanego w czasie działania; po odmowie apka pokazuje lokalizowany toast `qr_perm_denied` i pozwala korzystać z obrazka. Przycisk w nakładce **Z obrazka / From image** zamyka aparat i otwiera galerię.
  2. Kod QR z obrazka z galerii (`ACTION_OPEN_DOCUMENT` `image/*`): dekodowanie bitmapy bez aparatu (`BitmapFactory` z `inSampleSize` do maks. ok. 1600 px, ZXing `RGBLuminanceSource`, wariant odwróconych kolorów i obroty 90°/180°/270°). Nie wymaga uprawnienia `CAMERA` — sprawdzone również przy cofniętym uprawnieniu aparatu.
  3. Zwykły aparat / Google Lens / przeglądarka: kod z helpera to głęboki link `omnidash://pair?h=<host:port>&k=<dash token>`. W `AndroidManifest.xml` jest `intent-filter` dla schematu `omnidash`, hosta `pair`, kategorii `BROWSABLE`, a aktywność ma `launchMode="singleTask"`. Na ciepło link trafia do `onNewIntent` i od razu do Blood (`postEvent(25, uri)`); na zimno z `onCreate` jest wysyłany po 650 ms opóźnienia przez `mainHandler`, żeby natywny uchwyt `BloodView` był już gotowy. Parser (`pair.blood`, `parse_pair_payload`) akceptuje również JSON `{"host":...,"token":...}` (lub `h`/`k`) i sprawdza IPv4/port oraz dozwolone znaki tokenu; odrzuca kody bez tokenu lub z obcym adresem komunikatem `qr_bad_code`.
- **Bezpieczeństwo strony QR na PC** (`dash_pair.go`):
  - `/qr`, `/qr.png` i `/api/pair-info` są rejestrowane **wyłącznie na serwerze loopback** `127.0.0.1` w `startPcPage`, za losowym tokenem per uruchomienie (`?k=…`, porównanie `subtle.ConstantTimeCompare`). Na głównym muxie LAN nie ma tych tras, więc nikt z sieci bez uprawnień nie pobierze tokenu.
  - `/qr` nie zawiera tokenu w kodzie HTML — strona pobiera go z `/api/pair-info` po loopbacku i podstawia do obrazka `/qr.png` i linku. Nagłówki: `Cache-Control: no-store`, `Referrer-Policy: no-referrer`, `X-Content-Type-Options: nosniff`, restrykcyjny `Content-Security-Policy`.
  - Adres IP w kodzie QR pochodzi z domyślnego interfejsu trasowania PC albo z listy lokalnych adresów IPv4 PC (lista `lanIPv4Candidates`: pierwsze prywatne LAN, potem pozostałe, na końcu CGNAT/Tailscale `100.64.0.0/10`; `pickDashPairIP` odrzuca obce adresy spoza listy poza `127.0.0.1` przeznaczonym dla `adb reverse`). Strona ma listę wyboru interfejsu, żeby przy kilku kartach sieciowych wybrać właściwą.
- **Wyszukiwanie helpera w Wi-Fi bez adresu IP (opcjonalnie):** przycisk „Szukaj helpera w Wi-Fi” (`disc_find_btn`, flaga `discover_ms` na 9 s) odpytuje co 800 ms gniazdo UDP w `omnidash_platform.c` (`omnidash_udp_discover`, port `36060`, `SO_REUSEADDR`, `O_NONBLOCK`, `poll` z timeoutem 0 ms). Helper sam rozgłasza co 3 s pakiet `OMNI360-HELPER <proto> <port> <id> <name>` (`main.go`, `announce`). Po odebraniu pakietu aplikacja uzupełnia pole hosta adresem nadawcy i portem (token nadal wymagany — najprościej zeskanować QR). Ręczna edycja pola hosta natychmiast kończy skanowanie; po upływie okna bez wyniku pokazuje się toast z podpowiedzią użycia QR.

## Języki i tłumaczenia

Obsługiwane są wszystkie 11 języków z katalogu `Languages/` repozytorium Omni360, w dokładnej kolejności i z dokładnymi nazwami `@name` (`lang_native_name_at`):

| Kod | Nazwa w aplikacji (`@name`) |
|---|---|
| `en-ca` | English (Canada) — domyślny |
| `pl` | Polski |
| `de` | Deutsch |
| `es` | Español |
| `fr` | Français |
| `hu` | Magyar |
| `it` | Italiano |
| `pt-br` | Português (Brasil) |
| `ru` | Русский |
| `tr` | Türkçe |
| `zh-cn` | 简体中文 (Chinese) |

- Katalog ma **278 kluczy** dla każdego z 11 języków (razem 3058 tłumaczonych wpisów). `i18n.blood` udostępnia `tr(lang, key)`, `tr1`/`tr2`/`tr3` (placeholdery `{1}`, `{2}`, `{3}` jak w plikach `Languages/*.txt` Omni360) oraz `count_games_text` z odmianami dla polskiego (`1 gra`, `3 gry`, `12 gier`) i rosyjskiego (`1 игра`, `3 игры`, `5 игр`, `21 игра`), a dla języków bez odmiany po liczebniku (turecki, węgierski, chiński) używa formy nieodmienionej.
- Operacje na stringach w `replace_token` i `count_tok` porównują **bajty** przez `s.byte(k)` i sklejają `Bytes` (`push_byte`/`push_str`), bez wycinania `s[a..b]` na dowolnych offsetach — dzięki temu chiński i znaki diakrytyczne nigdy nie trafiają na środek znaku UTF-8 (`utf8_boundary`). Zmiana języka natychmiast odświeża także `placeholder` wszystkich pól `ui.android.Editor` (`sync_editor_placeholders` — natywny hint bierze się z pola `Editor.placeholder`, nie z argumentu `declare`) oraz buforowane opisy stanu helpera/konsoli i komunikaty FTP o znanych kodach błędu.
- Język zapisuje się w `omnidash_settings.json` polem `lang` (atomowo, `0600`). Plik ustawień może mieć pusty host (zmiana języka przed sparowaniem też się zapisuje); starszy plik bez pól `lang` i `onboarded` dekoduje się z domyślnymi wartościami.
- Polskie i rosyjskie/cyryliczne oraz chińskie znaki w Blood rysują się przez Androidowy `Paint`/`Typeface` (`android/host/text_android.c`) — podgląd fontu zasobu APK z automatycznym fallbackiem systemowym Androida (Noto Sans), co zostało potwierdzone zrzutami ekranu dla cyrylicy i CJK.

## Co potrafi aplikacja po sparowaniu

- **Start:** karta konsoli (Online / Konsola nieaktywna / Niesparowana, meldunek i adres konsoli, aktywny tytuł z XBDM gdy dostępny, wolna pamięć RAM i temperatury wyłącznie wtedy, gdy konsola je przysyła — bez danych temperatur sekcja się nie renderuje), liczniki kolejki, podgląd bieżącego pobierania i karta helpera na PC. Gdy helper jest niedostępny lub przy pierwszym uruchomieniu po pominięciu kreatora, karta pokazuje duży przycisk skanowania QR, ponawianie połączenia, Ustawienia i przycisk szukania w Wi-Fi.
- **Sklep:** katalog 6781 gier z helpera, wyszukiwanie na żywo z debounce 350 ms (bez zatrzymywania się debounce na bezczynności, bo `app_tick_pump` utrzymuje klatki dla `store_dirty_q`), filtry platform, sortowanie po nazwie/rozmiarze, stronicowanie, okładki 16:9 skalowane na PC i dekodowane do puli 64 tekstur, odznaka gry w kolejce PC. Stan kluczy widać na zielonym/pomarańczowym przycisku **Klucze OK / Keys OK**.
- **Kolejka:** pełna kolejka pobierania PC ze wszystkimi stanami, paskami postępu i woluminami, ponawianie błędów i usuwanie z modalem potwierdzenia oraz animacją przesunięcia kart (FLIP).
- **Klucze archive.org — wspólne i bez ponownego wpisywania:**
  - Na PC wszystko korzysta z jednego pliku `archiveorg.json` w folderze danych helpera: strona **Download games on this PC** (`saveUserKeys`), aplikacja (`POST /api/dash/keys` → `saveUserKeys`) oraz klucze używane przez konsolę (`learnAuthHeader`).
  - `learnAuthHeader` (w `pcfirst.go`, wołane z tras `/fetch` i `/file/` w `serve.go`, które są już chronione tokenem sparowanej konsoli `p.requireToken`) przechwytuje nagłówek `Authorization: LOW <access>:<secret>`, waliduje obie części przez `validKeyPart` (brak spacji, dwukropka, znaków kontrolnych, limit 128 znaków) i zapisuje go do `archiveorg.json` z blokadą `keysSaveMu` i atomowym zapisem przez plik `.tmp` + `rename`. Zapis jest inicjowany przy zmianie kluczy (nie przy każdym pobieraniu), nie loguje wartości kluczy i nie czyści błędnych zadań przy niezmienionych kluczach; przy nowych kluczach budzi kolejkę na ponowną próbę zadań ze stanem błędu.
  - Klucze wpisane ręcznie (PC lub telefon) nadal są sprawdzane z archive.org przez `checkKeys` (`saveUserKeys`), gdy archive.org odpowiada; klucze przejęte od sparowanej konsoli pochodzą z działającego już zestawu na konsoli, więc zapisywane są od razu bez dodatkowego wywołania do archive.org.
  - Żaden endpoint nigdy nie zwraca kluczy (sprawdzone asercjami w testach Go i `pcfirst_test.go`); telefon zwraca/pokazuje tylko flagę `keys_saved` (dostępną także w `/api/dash/status`). Jeśli klucze są już zapisane, modal kluczy informuje o tym i zamknięcie go z pustymi polami nie nadpisuje kluczy. Z telefonu klucze lecą wyłącznie w treści POST po LAN do helpera — telefon nigdy ich nie zapisuje na dysku.
- **Gry na konsoli i Pliki (FTP przez helpera):** bez zmian funkcjonalnych względem poprzedniego etapu (biblioteka `Library.cache` formatu `OLC2` lub skan FTP, ikony RGBA 128×128 po center-cropie po stronie helpera, filtrowanie na żywo i przejście z karty gry do folderu w Plikach; Pliki z przeglądaniem, `+` nowy folder, wysyłką przez SAF z paskiem postępu i **Anuluj**, pobieraniem do `Download/OmniDash` przez MediaStore, zmianą nazwy i usuwaniem z menu pod trzema kropkami i potwierdzeniem). Wszystkie teksty tych ekranów i modali są teraz w katalogu tłumaczeń.

## Animacje i informacja zwrotna (sukces / błąd / ładowanie)

Nowy moduł `fx.blood` rysuje wektorowe ikony i pierścienie na `ui.canvas.Ctx` (linie, łuki i wachlarze trójkątów, poniżej limitu `CTX_TRIS = 128` na canvas) i oddziela czystą matematykę ruchu od rysowania:

- **Toasty (`uc_toast_overlay` w `ui_common.blood`):** trzy rodzaje animowanej ikony w kapsułce (zielony check rysowany wzdłuż łamanej po sprężystym wyskoku tarczy i z rozbłyskiem halo; czerwony krzyżyk dwóch rysowanych sekwencyjnie kresek i wstrząs tłumioną sinusoidą `fx_shake_px`; obracający się łuk spinnera dla tostów „trwa ładowanie/sprawdzanie” `toast_busy`). Toast wjeżdża i zanika z fade, szerokość tekstu jest mierzona rzeczywistym fontem (`v.measure_text`) i ograniczana do szerokości ekranu, więc długie teksty niemieckie lub 2–3-znakowe słowa chińskie nie rozciągają pigułki. Przy błędach czas pokazu jest dłuższy (4,4 s), przy sukcesach 3,4 s. `c.set_alpha(alpha)` jest wołane jawnie w canvasie, bo `ui.canvas` nie dziedziczy `Style.opacity` rodzica.
- **Hero na Starcie:** dla stanu łączenia animowany spinner, dla błędów rysowany krzyżyk i krótki wstrząs całej karty (przesunięcie `hero_wrap` przy stałej szerokości karty, więc w spoczynku karty są równo z resztą listy) i czerwony obrys, dla stanu online/idle tarcza z poświatą. Po zmianie stanu helpera podmieniany jest tylko czas animacji (`conn_fx_ms`), a klatki Choreographora są zamawiane tylko na czas aktywnych animacji i podczas `H_CHECKING` (puls kropki zatrzymuje się po ok. 2,4 s, żeby nie mielić klatek non stop na baterii).
- **Błędy pól w Ustawieniach:** po błędnej próbie zapisania połączenia (`settings_fx_ms` pierwsze 3 s) błędne pole (składnia lub 401 / błędny adres / offline dla hosta) dostaje czerwony obrys (`ts_field_err`), a treść Ustawień przesuwa się w poziomie wstrząsem; aplikacja wraca do Ustawień z otwartymi polami zamiast zamykać ekran na zły adres.
- **Wibracje:** każdy nowy toast oraz wynik parowania wywołuje `performHapticFeedback` (`CONFIRM` dla sukcesu, `REJECT` dla błędu na Androidzie 11+; `VIRTUAL_KEY`/`LONG_PRESS` na starszych), z poszanowaniem systemowego ustawienia wibracji.
- **Ograniczenie ruchu:** flaga `reduce_motion` z hosta Blood jest zapisywana do modelu — przy niej intro jest pomijane, a wstrząsy i sprężyste przeskoki skali wyłączone (ikony rysują się od razu w stanie końcowym, toast ma tylko delikatny fade).

## Sieć i architektura bez blokowania UI

- Wątek UI Blood nie uruchamia wątków roboczych. `android/host/omnidash_platform.c` udostępnia sockety TCP `O_NONBLOCK`, atomowy zapis/odczyt plików `0600` (`rename` z `.tmp`), nasłuch UDP 0 ms dla odkrywania i funkcje JNI do aktywności (picker plików, zapis MediaStore, start/stop skanera, picker obrazka QR, wibracje, `finish_activity`). Wszystko jest linkowane do `libomnidash.so` (`package.blood` eksportuje `omnidash_*`) i wołane przez `extern service` (`net.blood`).
- HTTP/1.0 (`Connection: close`) działa krokowo w `android_event` z budżetem bajtów na klatkę (`net.blood`), dzięki czemu ekrany i animacje nie stają podczas pobierania katalogu, okładek, FTP czy zapytań akcji.
- Skaner aparatu w Javie używa własnego `HandlerThread` tylko na czas otwartej nakładki aparatu i jest zamykany przy wyniku, anulowaniu, Back, wyjściu z aktywności lub błędzie. Wszystkie błędy tworzenia podglądu i sesji są łapane (`try/catch` + `failScanner` → toast w Blood, nigdy wyjątek zamykający aplikację).
- Natywny Back ma jedną ścieżkę: `OmnidashActivity.onBackAction` najpierw zamyka otwartą nakładkę skanera (bez wysyłania zdarzenia cofnięcia nawigacji Blood), a w pozostałych przypadkach wysyła `postEvent(31)` do `handle_back_nav` w Blood, z 300 ms debounce (i ścieżką `finishFromNative`, gdy nie ma czego cofać).

## Endpointy i format linków

LAN (port 36061, `?k=<dash token>`, zła metoda 405 / zły token 401):

```
GET  /api/dash/status?k=TOKEN                      -> ok, helper, console, queue, keys_saved
GET  /api/dash/catalog?k=TOKEN&q=&p=&sort=name|size_desc&off=0&limit=40
GET  /api/dash/cover?k=TOKEN&id=N                  (surowe RGBA 256x144)
GET  /api/dash/queue?k=TOKEN
POST /api/dash/queue/add?k=TOKEN                   {"id": N}
POST /api/dash/queue/retry?k=TOKEN                 {"item": "...", "file": "..."}
POST /api/dash/queue/remove?k=TOKEN                {"item": "...", "file": "..."}
POST /api/dash/keys?k=TOKEN                        {"access": "...", "secret": "..."}
GET  /api/dash/games?k=TOKEN[&refresh=1]
GET  /api/dash/game_icon?k=TOKEN&idx=N[&tid=TID]   (surowe RGBA 128x128)
GET  /api/dash/ftp/list?k=TOKEN&path=P
GET  /api/dash/ftp/download?k=TOKEN&path=P         (limit 64 MB)
POST /api/dash/ftp/upload?k=TOKEN&path=P           (body = plik, limit 128 MB)
POST /api/dash/ftp/mkdir?k=TOKEN                   {"path": "..."}
POST /api/dash/ftp/rename?k=TOKEN                  {"from": "...", "to": "..."}
POST /api/dash/ftp/delete?k=TOKEN                  {"path": "...", "dir": true|false}
```

Loopback only (`127.0.0.1`, losowy port serwera `startPcPage`, osobny losowy token `k` per uruchomienie procesu, nie ten sam co `dash_token`):

```
GET /?k=<loopback token>          strona pobierania na PC (page.html) z przyciskiem "Connect phone with QR…"
GET /qr?k=<loopback token>        strona z kodem QR OmniDash
GET /qr.png?k=<loopback token>&ip=<IP z listy>   PNG 360x360 kodu omnidash://pair?h=...&k=...
GET /api/pair-info?k=<loopback token>&ip=<IP>    JSON: ip, ips, port, hostport, uri, token
```

Deep link akceptowany przez aplikację (również treść kodu QR):

```
omnidash://pair?h=192.168.1.20%3A36061&k=<dash_token>
omnidash://pair?h=192.168.1.20&k=<dash_token>&p=36061
{"host":"192.168.1.20:36061","token":"..."}
```

Flagi helpera (`main.go`): `-dash-token`, `-ftp-host`, `-ftp-port` (21), `-ftp-user` (`xboxftp`), `-ftp-pass` (`xboxftp`), `-port`, `-data`, `-cache`, `-connections`, `-cache-gb`.

## Budowa, zależności i testy

Wymagania: Blood 0.0.23, Android SDK platform 34, build-tools 34.0.0, NDK 30 (`android-arm64`), JDK 17, Go 1.22+.

Biblioteki zewnętrzne dodane w tym etapie (poza tym standardowe biblioteki Blood i Go):

- **Kod QR po stronie helpera:** `github.com/skip2/go-qrcode` w wersji `v0.0.0-20200617195104-da1b6568686e` (MIT), wpisane do `helper/go.mod` i `go.sum` (`go mod tidy` wykonane). Kompilowane do binarki helpera — działa bez internetu.
- **Dekodowanie QR na Androidzie:** ZXing core `3.5.3` jako czysta Javą biblioteka w `android/libs/zxing-core-3.5.3.jar`, pobrana z oficjalnego Maven Central i zweryfikowana sumą SHA-1 `ca1349214a356cd7958651b2d5a0e1f3811a9c4b`. Licencja Apache-2.0 jest w `android/libs/zxing-LICENSE.txt` i w środku APK pod `assets/licenses/zxing.txt` (`android/assets/licenses/zxing.txt`). `scripts/package-apk.ps1` dodaje wszystkie `android/libs/*.jar` do classpath `javac` i jako wejścia `d8` oraz pakuje wszystkie pliki `classes*.dex` do APK.

Helper Go (katalog `tmp-issue157/repo/helper`):

```powershell
go vet .
go test . -count=1
go build -o Omni360Helper.exe .
```

Aplikacja Blood (katalog `work/blood-omnidash`):

```powershell
blood check --all-errors
blood test --engine vm
blood build omnidash.main --emit cdylib --target android-arm64 -o libomnidash.so
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
powershell -NoProfile -File scripts\package-apk.ps1
```

Skrypt `package-apk.ps1` kompiluje zasoby przez `aapt2`, Javę przez `javac` (z jar-ami z `android/libs`) i `d8`, pakuje `libomnidash.so` (`arm64-v8a`), zasoby `assets/` (fonty, licencja ZXing), wyrównuje `zipalign` i podpisuje `apksigner` kluczem debug. Wypisuje `APK ready: ...` (w PowerShellu z `2>&1` potrafi zwrócić kod 1 przez ostrzeżenia na stderr — sprawdzać tekst `APK ready` i kod `blood build`). Kopiowane do `dist/OmniDash.apk`.

Testy jednostkowe:

- **Blood:** `blood check --all-errors` i `blood test --engine vm` — **35/35 testów** (28 wcześniejszych + nowe `i18n_tests.blood` i `pair_tests.blood`: kompletność 278 kluczy we wszystkich 11 językach, zgodność liczb `{1}/{2}/{3}`, odmiany liczby mnogiej PL/RU/TR, `url_decode` i `query_param`, parser `omnidash://pair` i JSON oraz odrzucanie błędnych danych, parser rozgłoszenia UDP, matematyka `fx_*` i `reduce_motion`, przejścia kreatora i `pair_result_transition` dla sukcesu i błędu). Testy istniejących komunikatów polskich ustawiają `m.lang = "pl"` na modelu testowym, bo domyślny język modelu to angielski.
- **Go:** `go vet .` i `go test . -count=1` — wszystkie przechodzą, w tym nowy `dash_pair_test.go`:
  - sparowane `/fetch` z tokenem konsoli i nagłówkiem `Authorization: LOW …` zapisuje klucze do `archiveorg.json` (z poprawnymi uprawnieniami `0600` poza Windows), `newPcQueue` odczytuje je po restarcie, `/api/dash/status` pokazuje `"keys_saved":true` i nie zawiera wartości kluczy; niesparowane `/fetch` nie może podstawić kluczy; złe lub puste nagłówki nie nadpisują poprawnych kluczy; rotacja kluczy się zapisuje.
  - `/qr`, `/qr.png` i `/api/pair-info` wymagają loopbackowego tokenu (403 bez niego), strona ma CSP i nie zawiera tokenu w HTML, `/qr.png` zwraca poprawny PNG 360×360, `uri` w JSON ma schemat `omnidash`, parametry `h` i `k` zgodne z wejściem, a obcy adres IP (np. `203.0.113.99`) nie jest przyjmowany jako host QR.
- `python tools/check_doc_links.py` w repo Omni360 przechodzi dla wszystkich 27 plików Markdown.

## Co sprawdziłem na emulatorze, a czego nie

Sprawdzone na emulatorze `omnidash-pc` (Android 14, API 34, 1080×2400, `emulator-5554`) z rozszerzonym helperem Go uruchomionym na Windows na porcie 36061 (`-dash-token devtok123`, izolowany katalog danych w `%TEMP%`):

- **Kreator i języki:**
  - czysty stan po `pm clear` → powitanie w domyślnym angielskim (`English (Canada)` zaznaczony na kroku języka), przejście na krok QR;
  - szybkie przełączanie języka w kreatorze oraz w Ustawieniach (polski, angielski, rosyjski, chiński, portugalski i turecki oglądane na zrzutach — poprawne znaki cyrylicy i CJK, diakrytyki, brak ucięć etykiet i przycisków), natychmiastowa zmiana placeholdera wyszukiwarki Sklepu na „Szukaj gier…” po zmianie na polski i na angielski z powrotem;
  - Back w kreatorze cofa po jednym kroku (QR → język → powitanie → wyjście).
- **Parowanie QR i linkami:**
  - zły token w prawdziwym kodzie QR (`go-qrcode`, wybrany z galerii przez SAF) zdekodowany przez ZXing w aplikacji → helper odpowiedział 401 → kreator pokazał czerwony krzyżyk i polski komunikat o odrzuceniu tokenu i został na kroku QR (i nie uznawał kreatora za zakończony);
  - dobry kod QR z galerii → sparowanie, ekran sukcesu z animowanym zielonym checkiem i przesłoną tła, automatyczne otwarcie Home z `PC helper` i danymi helpera; po `force-stop` i zimnym starcie aplikacja wchodzi prosto na Home bez kreatora (język, adres i token trwałe);
  - deep link przez `intent-filter` (`VIEW` + `BROWSABLE`) na zimno (po opóźnieniu dostarczenia) i na ciepło przez `onNewIntent` (`singleTask`, w `dumpsys` jedna instancja aktywności) — oba prowadzą do Home z tostem sukcesu; link do prawdziwego adresu IPv4 LAN komputera (`192.168.100.15:36061`) połączył się z helperem z emulatora;
  - kod QR / link bez tokenu (link z uciętym przez powłokę `&k=`) został odrzucony komunikatem `qr_bad_code` bez zmiany zapisanych pól.
- **Skaner aparatu i uprawnienia:**
  - otwarcie aparatu z karty QR na Ustawieniach pokazuje żywy podgląd sceny wirtualnego aparatu emulatora (ikona aparatu w pasku statusu, ramka i polskie napisy, płynnie przemieszczająca się zielona linia skanowania — widać ją w różnych miejscach kadru na kolejnych zrzutach), przyciski natywne **Z obrazka** i **Anuluj**;
  - Back na nakładce aparatu zamyka tylko nakładkę i zostawia Ustawienia; przycisk **Z obrazka** wewnątrz nakładki zamyka aparat, otwiera galerię i po wybraniu kodu paruje telefon z zielonym tostem sukcesu na Home;
  - po odmowie na systemowym dialogu uprawnienia (`Don’t allow`) aplikacja zostaje na wierzchu i pokazuje lokalizowany czerwony toast `qr_perm_denied` z czerwonym krzyżykiem; przy pozbawionym uprawnienia aparacie opcja galerii nadal otwiera picker i paruje telefon z obrazka.
- **Klucze archive.org i zachowanie błędów:**
  - wysłanie żądania `/fetch` z tokenem sparowanej konsoli i nagłówkiem `Authorization: LOW <access>:<secret>` (adres od archive.org w teście był atraponowy, pobieranie zwróciło błąd HTTP, ale klucze są zapisywane przed pobieraniem) zapisało klucze do `archiveorg.json` na PC, ustawiło `keys_saved: true` i zmieniło odznakę w Sklepie telefonu na zieloną **Klucze OK** bez wpisywania czegokolwiek na telefonie;
  - ręczne wpisanie złego tokenu i kliknięcie Zapisz i połącz w Ustawieniach → sprawdzenie, czerwony toast z krzyżykiem (`Helper odrzucił token (HTTP 401)…`), powrót do Ustawień, czerwony obrys pola tokenu przez 3 s (zrzut z potwierdzonymi pikselami czerwonego obrysu); po `force-stop` i zimnym restarcie aplikacja użyła poprzedniego, poprawnego tokenu zapisanego na dysku (nieudany zapis go nie nadpisał);
  - animacje sprawdzone na seriach klatek robionych lokalnie pętlą `screencap` na urządzeniu: między kolejnymi klatkami są różnice pikseli w oknach ikon/tostów/kart i zbiegają one do 0 po zakończeniu animacji; błędny wybór podglądu w galerii (klik w `Preview the file…` zamiast w wiersz pliku) był błędem sterowania testem, nie aplikacji.
  - W finalnych przebiegach **0 wpisów FATAL / SIGSEGV** w logcat. Podczas prac złapany i naprawiony został jeden crash Javy przy pierwszym otwarciu aparatu (`NullPointerException` na `labels` wyzerowanym przez `close(false)` w `openOverlayAndCamera` — naprawione zachowaniem `labels` przy resecie i dodatkowym `try/catch` zamieniającym błędy aparatu na toast).

Nie sprawdzone (do Twoich testów na sprzęcie):

- **Prawdziwy Xbox 360 z Omni360 i prawdziwe klucze archive.org:** nie pobierano prawdziwych gier z archive.org prawdziwymi kluczami i nie testowano na żywej konsoli meldunku, XBDM (port 730), FTP z `settings.txt` konsoli ani instalacji z `/pc/queue` (ten kod działa po stronie konsoli i nie był tu budowany XDK-iem). Przejęcie kluczy z konsoli sprawdzono na lokalnym wywołaniu `/fetch` z tokenem sparowania konsoli i nagłówkiem `Authorization: LOW` — sam format nagłówka jest identyczny z tym, co wysyła konsola w `main.cpp`/`DownloadQueue.cpp`, ale na konsoli potwierdź, że po pierwszym pobraniu przez helpera Sklep na telefonie pokazuje „Klucze OK” bez proszenia o klucze.
- **Fizyczny telefon i ostrość prawdziwej kamery:** skanowanie kodu z ekranu monitora prawdziwą kamerą telefonu (światło, odbicia, autofokus, odległość) nie było możliwe do sprawdzenia na emulatorze — na emulatorze sprawdzono cały potok aparatu i osobno dekodowanie prawdziwych PNG z `go-qrcode` w `QrScanner` oraz linki `omnidash://pair`. Jeśli auto-skanner na Twoim telefonie miałby problem z ostrością, jest opcja zrzutu ekranu kodu i „Pick QR from image” (dekodowanie z pliku jest deterministyczne i przeszło testy), albo zeskanowanie zwykłym aparatem telefonu przez link `omnidash://pair`. Na innym Androidzie (12 lub starszym) i innej gęstości DPI sprawdź też odstępy kreatora i modali.
- **Odkrywanie helpera rozgłoszeniowe UDP na żywym Wi-Fi:** parser i nieblokujący odczyt są napisane i nie zawieszają wątku UI, ale emulator Androida (NAT `10.0.2.x`) nie dostarcza pakietów broadcast z sieci LAN komputera do gościa, więc przycisk „Szukaj helpera w Wi-Fi” nie znalazł by na emulatorze helpera drogą broadcastu — na prawdziwym telefonie w tej samej sieci Wi-Fi sprawdź go jako dodatek do QR (sieci gościnne z izolacją klientów i tak blokują broadcasty i połączenia LAN).
- **Zapora Windows przy profilu Publicznym na fizycznym telefonie:** emulator łączył się z PC także przez adres `192.168.100.15` (ruch NAT wychodzi z samego PC), natomiast ruch z fizycznego telefonu w Wi-Fi do PC z siecią ustawioną jako Publiczna może zostać zablokowany przez zaporę Windows — wtedy zezwól `Omni360Helper.exe` na sieciach prywatnych w oknie zapory lub zmień profil domowej sieci Ethernet/Wi-Fi na Prywatny.
- **Podpis debug APK:** jeśli na telefonie jest wcześniejsza kopia podpisana innym kluczem, trzeba ją najpierw odinstalować. Wymiana helpera na `dist/Omni360Helper.exe` wymaga wyłączenia automatycznych aktualizacji w trayu, żeby oficjalny kanał wydań nie nadpisał go stockowym buildem bez `/api/dash/*` i QR.

## Struktura kodu (najważniejsze pliki)

W `work/blood-omnidash` (wszystkie w namespace `omnidash`, bez `priv` dla symboli współdzielonych między plikami):

- `main.blood` — `Model`, `Msg`, `draw` (kreator gdy `!s.onboarded`, inaczej Ustawienia lub zakładki, modale, overlaye toasta/sukcesu/transferu/intro), intro i jego zegar, parser statusu (`DashReply` z `keys_saved`), `android_event` (kolejność `receive_editor` → `route`, zdarzenia `EV_EXTERNAL`: `1`, `3`, `11`, `12`, `21`, `22`, `24` wynik QR, `25` deep link, `26`–`29` błędy skanera/pickera jako toasty, `31` Back) i `force_frame` z `REQ_WANTS_FRAME` oraz `invalidate()` przed `present`.
- `i18n.blood` (generowany katalog 278 kluczy × 11 języków, `tr`/`tr1`/`tr2`/`tr3`, `replace_token` bajtowe, `count_games_text`, listy kodów i nazw), `i18n_tests.blood`.
- `pair.blood` — czysty parser linków `omnidash://pair` i JSON, `url_decode`, `query_param`, parser rozgłoszenia UDP, `qr_labels_text` dla etykiet nakładki aparatu. `pair_tests.blood` — testy parserów, fx i maszyny kreatora.
- `fx.blood` — czysta matematyka animacji (`fx_pop_scale`, `fx_shake_px`, `fx_check_p`, `fx_ease_out`, `fx_ease_out_back`), rysowanie wektorowych badge'y (`fx_draw_badge`, `fx_draw_home_indicator`), lekkie `fx_round_rect`/`fx_corner_fan` (oszczędność budżetu `CTX_TRIS`) i ilustracja QR.
- `wizard.blood` — trzy kroki kreatora z zachowaniem braku dodatkowych pól edytorów na ścieżkach FQN (ręczny tryb otwiera istniejący ekran Ustawień).
- `ui_common.blood` — kolorowe pigułki, karty, dolna nawigacja z tłumaczonymi etykietami, animowany toast (`uc_toast_overlay`), ekran sukcesu (`uc_success_overlay`), `ts_field_err`, overlay transferu.
- `ui_dash.blood`, `ui_store.blood`, `ui_queue.blood`, `ui_games.blood`, `ui_files.blood`, `ui_settings.blood`, `ui_modals.blood` — ekrany i modale na `tr*`; w Ustawieniach pola `host_ed` i `token_ed` muszą zostać bezpośrednimi dziećmi `set_card` w `set_scroll` (`root.app.screen.set_scroll.set_card.host` i `.token`), bez dodatkowych kontenerów wokół `declare`.
- `editors.blood` — stałe FQN 8 pól `ui.android.Editor`; `ed_receive_all` wołane przed `ui.android.route` i wyłączające aktywne odkrywanie UDP przy ręcznej edycji hosta.
- `actions.blood`, `actions_msg.blood` — czyste formatowanie i komunikaty błędów przez `tr*` (`friendly_api_error` dopasowuje nadal po angielskich wzorcach z helpera `msg`, ale zwraca lokalizowane komunikaty), `set_toast`/`set_busy_toast`/`clear_busy_toast`, `sync_editor_placeholders`, `refresh_helper_detail`, `compute_console_detail`, `apply_pair_text`, `handle_back_nav` z obsługą kreatora i reducer `app_on_message` (ustawia flagi `req_kind`/`qr_start_req`/`qr_pick_req`/`discover_ms`/`prefs_dirty`, nie woła efektów sieciowych).
- `net.blood`, `net_jobs.blood`, `pump.blood` — non-blocking HTTP/1.0, externy `DashNet`/`DashFiles`/`DashBridgeUI`, persystencja `SavedSettings` (`host`, `token`, `auto_refresh`, `lang`, `onboarded`), `start_status_job`, czyste `pair_result_transition` + `finish_pair_status` (zapis pliku dopiero po sukcesie, gdy `pair_save_on_success`), `close_status_jobs` przed świeżym pairingiem (`pair_force_new_status`), `timers_step` dla zegarów animacji i odkrywania, odpytywanie UDP co 800 ms, wywołania `qr_start`/`qr_pick` i wibracje na nowy toast.
- `android/java/org/bloodlang/ui/OmnidashActivity.java` — aktywność (paski `#161616`, splash exit, pojedyncza ścieżka Back z obsługą otwartego skanera, `singleTask` deep linki `onCreate`/`onNewIntent`, `postToBlood` i haptic JNI static helpers, MediaStore, SAF upload i SAF obrazka QR z dekodowaniem na osobnym wątku Javy).
- `android/java/org/bloodlang/ui/QrScanner.java` — Camera2 + ZXing, nakładka `FrameLayout` z `TextureView`, `FinderView` i natywnymi przyciskami galerii/anuluj, dekodowanie obrazków z galerii (rotacje + inwersja).
- `android/host/omnidash_platform.c` — sockety TCP, pliki `0600`, JNI bridge (w tym `omnidash_qr_start`, `omnidash_qr_stop`, `omnidash_qr_pick`, `omnidash_haptic`, `omnidash_udp_discover`).
- `android/libs/zxing-core-3.5.3.jar`, `android/libs/zxing-LICENSE.txt`, `android/assets/licenses/zxing.txt` — ZXing core 3.5.3 i licencja; `scripts/package-apk.ps1` — pakowanie z jarami z `android/libs`.

W `tmp-issue157/repo/helper`:

- `dash_pair.go` — format URI, kandydaci IP LAN, allowlist adresu QR, trasy loopback `/qr`, `/qr.png`, `/api/pair-info` oraz HTML/CSS/JS strony QR; `dash_pair_test.go` — testy powyżej.
- `pcfirst.go` — `pcQueue` z `keysSaveMu`, atomowy `saveKeys`, `learnAuthHeader` (współdzielenie kluczy z konsolą), `newPcMuxWithDash` (rejestracja loopbackowych tras QR; `newPcMux(q, token)` pozostaje wrapperem dla istniejących testów).
- `serve.go` — wywołania `q.learnAuthHeader` w chronionych przez `p.requireToken` `/fetch` i `/file/`; `dash.go` — pole `keys_saved` w `dashStatus` (liczone z jednego `snapshot()` kolejki); `main.go` — `app.pcQRURL`, `startPcPage(a, dashToken)` tworzy link do `/qr` i przekazuje `dashToken` do loopbackowego muxa; `tray.go` — pozycja **Connect phone with QR…** otwierająca `a.pcQRURL`; `page.html` — zielony przycisk **Connect phone with QR…** i uzupełniony opis kluczy.

Repozytoria `tmp-issue157` i `work/blood-omnidash` pozostają niecommitowane (brak `git checkout`, `reset`, `stash` ani `commit`).
