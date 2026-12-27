# OmniDash

Aplikacja na Androida w języku Blood (0.0.23) do zarządzania konsolą Xbox 360 z Omni360 przez helper na PC. Ma 11 języków interfejsu (dokładnie tych samych co dashboard Omni360), domyślny angielski przy pierwszym uruchomieniu, łączenie kodem QR z ekranu PC, współdzielone z konsolą i helperem klucze archive.org, **automatyczne aktualizowanie aplikacji i helpera z GitHub Releases przez PC helper** (`aRczi137/omnidash`) oraz animowane potwierdzenia i błędy. Styl graficzny jest zgodny z Omni360 (ciemne tło `#161616`, zieleń Xbox, karty squircle, fonty Inter i Space Grotesk, ikony Phosphor).

## Gotowy pakiet do uruchomienia

W katalogu `screenshots/` są zrzuty zrobione na emulatorze API 34 (część z wersji parowania/QR, `09`–`13` z finalnych testów aktualizacji na GitHubie, a `14`–`15` z poprawionego UI w `0.2.3`, a `16` z powiększonej ikony QR w `0.2.4`):

- `01_wizard_welcome.png` — ekran powitalny kreatora (angielski domyślny);
- `02_languages_en_default.png` — wybór języka z 11 pozycjami i zaznaczonym `English (Canada)`;
- `03_qr_pair_step.png` — krok skanowania kodu QR;
- `04_pair_success_overlay.png` — klatka animowanego ekranu sukcesu połączenia;
- `05_home_en.png` — ekran główny po przejściu z kreatora;
- `06_store_en_keys_ok.png` — Sklep po angielsku z zieloną odznaką `Keys OK` (klucze wzięte z konsoli, bez wpisywania na telefonie);
- `07_camera_scanner.png` — natywny skaner QR Camera2 z ramką i animowaną linią;
- `08_error_feedback.png` — przykład czerwonej ramki błędnego tokenu i czerwonego toasta z błędem HTTP 401;
- `09_updates_card_pl.png` — polska karta aktualizacji po aktualizacji w miejscu do `0.2.2` (`Masz najnowszą wersję (0.2.2).`, `PC 1.3.1`);
- `10_home_update_banner_pl.png` — banner na Home `Aktualizacja 0.2.2 gotowa do instalacji` po automatycznym pobraniu z helpera;
- `11_install_dialog_android.png` — systemowy dialog Androida `Do you want to update this app?` otwarty przez aplikację;
- `12_playprotect_install_without_scanning.png` — ekran Google Play Protect z rozwiniętym linkiem `Install without scanning`;
- `13_update_offline_error_pl.png` — czerwony komunikat błędu ręcznego sprawdzania przy wyłączonym helperze;
- `14_languages_pl.png` — polski wybór języka w `0.2.3` z nazwami dokładnie na środku przycisków;
- `15_qr_pair_pl.png` — polski krok QR w `0.2.3` z nową ikoną Phosphor w zielonym kafelku;
- `16_qr_pair_024_en.png` — krok QR w `0.2.4`: duża zielona ikona QR bezpośrednio na karcie, bez kafelka.

Katalog `dist/` zawiera komplet do uruchomienia (aktualnie wersja **0.2.4**, `versionCode=6`, helper **1.3.1**, protokół 2):

- `OmniDash.apk` — pakiet aplikacji **podpisany stałym kluczem wydawcy (release)** (w środku m.in. ZXing core 3.5.3 i licencja Apache-2.0 w `assets/licenses/zxing.txt`). Bajt w bajt zgodny z plikiem w GitHub Release `v0.2.4`.
- `OmniDash-Demo.apk` — osobna, offline'owa wersja demonstracyjna (`org.omnidash.demo`, na liście aplikacji jako **OmniDash Demo**). Szczegóły w sekcji niżej.
- `Omni360Helper.exe` — rozszerzony helper na Windows (`1.3.1`) z trasami `/api/dash/*` (w tym aktualizacji), stroną kodu QR na loopbacku, współdzieleniem kluczy archive.org i updaterem przekierowanym na `aRczi137/omnidash`. Stockowy helper z wydań JustGillin nie ma tych rozszerzeń — uruchom ten plik zamiast stockowego.
- `START-TUTAJ.txt` — instrukcja krok po kroku po polsku (UTF-8 z BOM i CRLF, pełne diakrytyki, czytelna w Notatniku Windows).

Szybkie uruchomienie:

1. Zamknij dotychczasowy helper w zasobniku systemowym (**Quit**), żeby zwolnił port 36061.
2. Uruchom `dist/Omni360Helper.exe`. Domyślny folder danych to `%LOCALAPPDATA%\Omni360Helper` — zachowują się parowanie z konsolą (`pairing.json`), kolejka PC, `dash_token` i klucze (`archiveorg.json`).
3. **Aktualizacje helpera są teraz bezpieczne włączyć:** updater tego helpera celuje w `aRczi137/omnidash` i przyjmuje wyłącznie paczki podpisane kluczem ECDSA OmniDash (`updatekey.go`), więc stockowe wydania JustGillin go już nie nadpiszą. Pozycja **Install updates automatically** w zasobniku może zostać włączona (albo można ją wyłączyć i aktualizować helper przyciskiem **Zaktualizuj helper na PC do …** w aplikacji, gdy pojawi się nowa wersja helpera). Przy zapleczu zapory Windows zezwól na sieciach prywatnych (przy profilu **Publiczny** zezwól aplikacji w zaporze lub zmień profil sieci domowej na Prywatny).
4. Zainstaluj `OmniDash.apk` na telefonie w tej samej sieci Wi-Fi co PC. **Uwaga przy przejściu z wcześniejszej kopii podpisanej kluczem debug:** `0.2.x` używa nowego stałego klucza release, więc Android jednorazowo wymaga odinstalowania starej kopii (`adb uninstall org.omnidash.app`, co czyści dane apki) i zwykłej instalacji (`adb install OmniDash.apk`) oraz jednego ponownego skanowania kodu QR. Wszystkie kolejne aktualizacje `0.2.x → nowszy` instalują się już **w miejscu** bez reinstalacji i z zachowaniem ustawień.
5. Po pierwszej animacji przejdź kreator: **Get started → język → Continue → Scan QR code** (albo **Pick QR from image**) i zeskanuj kod z menu zasobnika helpera (**Connect phone with QR…**) albo zielony przycisk **Connect phone with QR…** na stronie **Download games on this PC**.
6. Dla zakładek Pliki i Gry na konsoli włącz FTP: **Settings → General → FTP → Yes** (w Omni360 domyślnie wyłączony; port 21, konto `xboxftp` / `xboxftp`).

## Wersja demo (offline, bez helpera)

`dist/OmniDash-Demo.apk` to osobna aplikacja do pokazania interfejsu bez PC, konsoli i internetu:

- osobny pakiet `org.omnidash.demo` i nazwa **OmniDash Demo**, więc instaluje się obok zwykłego OmniDash i nie odbiera jego automatycznych aktualizacji;
- po starcie od razu otwiera Home (bez kreatora i QR) z przykładowymi danymi: status konsoli, temperatury, sklep z 9 pozycjami, kolejka pobierania, biblioteka gier, pliki na FTP;
- można klikać: dodawać gry do kolejki, filtrować i sortować sklep, wchodzić w foldery, tworzyć/zmieniać nazwy/usuwać pliki i foldery, zmieniać język oraz ustawienia;
- build demo ma wyłączoną sieć, helper, skaner QR, pobieranie okładek i automatyczne aktualizacje; żadne dane nie są nigdzie wysyłane.

Budowa (źródła produkcyjne są przywracane po zakończeniu):

```
python scripts/build_demo.py
```

Skrypt na czas budowy przestawia `DEMO_BUILD` w `demo.blood` oraz pakiet i nazwę w `android/AndroidManifest.xml`, potem przywraca pliki. Przykładowe dane i lokalny reducer wiadomości są w `demo.blood` (testy w `demo_tests.blood`).

## Automatyczne aktualizacje (GitHub Releases + pobieranie przez PC helper)

Źródłem wydań jest publiczne repozytorium **https://github.com/aRczi137/omnidash** (zakładka [Releases](https://github.com/aRczi137/omnidash/releases)). Telefon **nie pobiera plików prosto z GitHuba** (warstwa sieciowa Blood w apce mówi zwykłym HTTP po LAN z helperem), tylko przez helpera na PC po Wi-Fi. Repo `JustGillin/omni360` nie jest używane do żadnych naszych wydań ani aktualizacji (i pozostaje nietknięte, także `src/UpdateKey.h` konsoli).

Każdy release na `aRczi137/omnidash` ma tag `v<wersja>` i dokładnie 6 plików:
- `OmniDash.apk` i `OmniDash.apk.sig`,
- `Omni360Helper.exe` i `Omni360Helper.exe.sig`,
- `Omni360Helper-version.txt` (wersja helpera, np. `1.3.1` — wymagana przez istniejący mechanizm `update.go`),
- `omnidash-release.json` (manifest: `app_version_name`, `app_version_code`, `helper_version`, `apk_file`, `apk_size`, `apk_sha256`).

Podpisy `.sig` to **ECDSA na krzywej P-256** w formacie DER nad skrótem SHA-256 pliku (dokładnie format sprawdzany przez `verifySignature` w `update.go`). Prywatny klucz podpisu wydań **nigdy nie trafia na GitHub ani do APK ani do helpera jako plik** — leży wyłącznie na komputerze wydawcy; w helperze jest wbudowany tylko klucz publiczny (`helper/updatekey.go`). Odcisk klucza publicznego ECDSA (SHA-256 punktu) to `961c40ba142479415c7c6fdc74e69b118fbf56b5684646443624b519c83687cc`, a SHA-256 certyfikatu podpisu APK release to `8b92bf56fc65d6f1ef385958a522d28ae257aa54204c8662172ea53b6575e9c9`.

### Ścieżka aktualizacji telefonu (krok po kroku)

1. **Helper w tle pobiera i weryfikuje paczkę na PC (`dash_update.go`, `dashUpdater`):**
   - Sprawdza `https://api.github.com/repos/aRczi137/omnidash/releases/latest` bez tokenu GitHuba (publiczne repo). Zapytania do API są pamiętane i limitowane: świeżość automatyczna 10 min (`dashAutoMetaMaxAge`), minimalny odstęp dla wymuszonego `check=1` to 30 s (`dashForceMetaMinGap`) — limity GitHuba (60 zapytań/h bez logowania) nie są wyczerpywane przez telefon.
   - Pobieranie jest **asynchroniczne względem telefonu**: `GET /api/dash/update` zwraca odpowiedź od razu, a telefon odpytuje co ok. 1,2 s, gdy stan to `checking` lub `pc_downloading` (fazy `checking_meta` / `apk_downloading`).
   - Helper pobiera `OmniDash.apk` i `.sig` do `dataDir/dash_updates/OmniDash-<versionCode>.apk.part`, sprawdza **podpis ECDSA `.sig`** (`verifySignature` z `update.go`), rozmiar i **SHA-256** z `omnidash-release.json`, zmienia nazwę na `.apk` i zapisuje `ready.json` (plik `.tmp` + `rename`). Przy starcie helpera `newDashUpdater` ponownie przelicza SHA-256 zapisanego na dysku APK — uszkodzony plik jest usuwany i nigdy nie jest serwowany.
   - Starsze pliki `OmniDash-<stary>.apk` są sprzątane (`cleanupOldApksLocked`). Jeśli helper był kiedyś połączony z GitHubem, pobrany i zweryfikowany APK działa nawet przy późniejszym braku internetu na PC (telefon dostaje go z dysku PC po LAN).
   - Gdy nowe wydanie na GitHubie ma inne `versionCode` niż to na PC, helper nie raportuje `apk_ready: true`, dopóki na dysku nie będzie dokładnie pliku dla bieżącego `version_code`.
2. **Telefon decyduje o pobraniu (`update_jobs.blood`, `ui_update.blood`):**
   - W Ustawieniach jest karta **Aktualizacje** (pomiędzy odświeżaniem a sekcją FTP), a na Home pojawia się banner, gdy dostępna jest nowa wersja (`update_banner_visible`).
   - Przełącznik **Automatycznie pobieraj nowe wersje** (`Model.auto_update`, domyślnie `true`) zapisuje się w `omnidash_settings.json` (`SavedSettings.auto_update`, domyślnie `true` także dla starszych plików bez tego pola). Razem z nim zapisywany jest `update_skip_tag` (wersja odłożona przyciskiem **Później** na bannerze — banner dla tego taga się nie pokazuje, ale karta w Ustawieniach działa nadal).
   - Sprawdzanie w tle uruchamia się automatycznie, gdy helper jest online (przy starcie procesu aplikacji i co 6 godzin, gdy `auto_update` jest włączone). Przycisk **Sprawdź aktualizacje** wymusza świeże zapytanie do GitHuba (`check=1`) i pobranie APK na PC (`fetch=1`).
   - Gdy `r.version_code > APP_VERSION_CODE` (`APP_VERSION_CODE` i `APP_VERSION_NAME` pochodzą z generowanego `version.blood` z `version.json`), porównanie jest liczbowe po `versionCode` — starsza lub równa wersja nigdy nie jest oferowana jako aktualizacja.
   - Telefon pobiera APK z helpera z `http://<host:port>/api/dash/update/apk?k=<token>` przez `ApkUpdater.java` (`HttpURLConnection` na osobnym wątku Javy, do pliku `cache/dash_update/OmniDash-<ts>.apk.part`, bufor 64 KB, timeouty 15 s / 30 s). Podczas pobierania liczy SHA-256 strumienia i porównuje z `sha256` przekazanym z manifestu na PC; po zgodności zmienia nazwę na `.apk`. Plik `.part` przy błędzie lub anulowaniu jest kasowany.
   - Postęp i wyniki trafiają do Blood przez `EV_EXTERNAL`: `32` postęp procentowy (`0..100`), `33` pobrano i zweryfikowano (ścieżka pliku), `34` błąd (`http`, `io`, `sha`, `cancel`, `install`) oraz `35` pakiet został właśnie zastąpiony w miejscu.
   - **Zabezpieczenia stanu (czyste funkcje testowane na VM):**
     - Telefon zapamiętuje `update_local_code` (wersję pobranego na telefon pliku). Gdy w międzyczasie na GitHubie pojawi się nowsze wydanie z innym `version_code`, stary pobrany plik na telefonie jest porzucany i telefon pobiera aktualny.
     - Gdy helper odpowie starą zapamiętaną metadaną z `checking_meta: true` albo `apk_downloading: true`, telefon zostaje w fazie `checking` i pyta dalej, zamiast przedwcześnie wyświetlić „Masz najnowszą wersję”. Gdy ręczne sprawdzenie zakończy się błędem GitHuba (`meta_error_code`), pokazuje czerwony błąd zamiast fałszywego komunikatu o aktualności.
     - Pojedyncze przejściowe błędy odpowiedzi HTTP w tle nie przerywają pobierania na PC — próg to 3 kolejne nieudane odpowiedzi. Przycisk **Anuluj** podczas pobierania na telefonie wysyła `cancel` i wraca do stanu dostępnej aktualizacji bez czerwonego błędu.
3. **Instalacja na Androidzie (`ApkUpdater.java`, `ApkProvider.java`, `AndroidManifest.xml`):**
   - W manifeście jest uprawnienie `REQUEST_INSTALL_PACKAGES` i własny, tylko-do-odczytu `ContentProvider` `org.bloodlang.ui.ApkProvider` (`android:authorities="org.omnidash.app.apkprovider"`, `exported="false"`, `grantUriPermissions="true"`), bez zależności AndroidX. Udostępnia wyłącznie pliki `.apk` z kanonicznej ścieżki wewnątrz `cache/dash_update` (sprawdzanie `getCanonicalPath()` i prostych nazw plików; odczyt z zewnątrz przez `adb shell content read` daje `SecurityException`).
   - Przycisk **Zainstaluj X.Y.Z** (z bannera na Home lub z karty w Ustawieniach) albo zakończenie pobierania po przycisku **Pobierz i zainstaluj X.Y.Z** otwiera instalator:
     - Gdy użytkownik nie nadał jeszcze prawa „Instalowanie nieznanych aplikacji” dla OmniDash (`canRequestPackageInstalls() == false`), aplikacja otwiera dokładny ekran systemowych ustawień `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` dla pakietu `org.omnidash.app` i zapamiętuje ścieżkę. Po powrocie (`onResume`), jeśli zezwolenie zostało nadane, instalator otwiera się **automatycznie**.
     - Sam instalator dostaje `Intent.ACTION_VIEW` z `content://` Uri, typem `application/vnd.android.package-archive`, flagami `FLAG_GRANT_READ_URI_PERMISSION | FLAG_ACTIVITY_NEW_TASK` oraz `ClipData` z tym samym Uri.
   - **Android zawsze pokazuje swój systemowy ekran potwierdzenia** (`Do you want to update this app?` / `Czy chcesz zaktualizować tę aplikację?` z przyciskiem **Update / Zainstaluj**). Całkowicie cichej instalacji bez potwierdzenia zwykła aplikacja spoza Sklepu Google Play wykonać nie może (poza rootem, trybem właściciela urządzenia lub sklepem systemowym).
   - Aktualizacja w miejscu zachowuje dane aplikacji (`omnidash_settings.json` z `host`, `token`, `lang`, `onboarded`, `auto_update`), więc po ponownym otwarciu aplikacja wchodzi prosto na Home w wybranym języku, bez kreatora, i sama łączy się z helperem. Na telefonach z Google Play usługami może dodatkowo pokazać się okno **Google Play Protect** (`App scan recommended`) — wystarczy wybrać **Więcej szczegółów / More details → Install without scanning** albo **Skanuj aplikację** (opisane w `START-TUTAJ.txt`).

### Aktualizacja samego helpera na PC (dwie drogi)

- **Z poziomu telefonu:** gdy `helper_latest` z manifestu wydania jest wyższy niż uruchomiony `helper_version` (`version_is_newer` po polach liczbowych `MAJOR.MINOR.PATCH`) i helper jest online, karta w Ustawieniach pokazuje przycisk **Zaktualizuj helper na PC do X.Y.Z**. Wysyła on `POST /api/dash/update/helper?k=<token>` (`dashGuard` wymaga metody POST i tokenu; przy już trwającej aktualizacji odpowiada `{"ok":true,"started":false}`).
- Helper w tle uruchamia istniejące `u.check()` i `u.install(a)` z `update.go`: pobiera `Omni360Helper.exe` oraz `.sig` z `aRczi137/omnidash`, sprawdza podpis ECDSA naszym kluczem z `updatekey.go`, przenosi bieżący plik do `.exe.old`, wstawia nowy i restartuje się z tymi samymi argumentami (`replaceProgram`, `a.restart` przeniesiony na zmienną `restartImpl` wyłącznie dla testów — zachowanie produkcyjne bez zmian). Przy nowym starcie `removeOldProgram()` kasuje `.old`. Telefon sam odnajduje helpera po restarcie (patrz niżej o naprawie uśpienia pętli klatek).
- **Automatyczna w zasobniku:** `latestReleaseURL` w `helper/update.go` wskazuje teraz `https://api.github.com/repos/aRczi137/omnidash/releases/latest` (a nie `JustGillin/omni360`), a `helper/updatekey.go` zawiera klucz publiczny ECDSA OmniDash zamiast klucza JustGillin. W efekcie pozycja zasobnika **Install updates automatically** (domyślnie włączona; `manual_updates` w `settings.json`) instaluje po okresie bez pobierania (10 min bezczynności) wyłącznie podpisane wydania OmniDash i **nie nadpisuje już rozszerzonego helpera stockowym buildem**.

### Ważna naprawa regresji: ponowne łączenie i auto-odświeżanie na stojącym ekranie

W trakcie testów E2E wyszło na jaw istniejące wcześniej ograniczenie pętli Blood (`BloodView`): gdy ekran nie ma animacji i sieć chwilowo stoi, `BloodView` kończy żądania klatek Choreographora (`FRAME`). Liczniki odpytywania (`status_auto_ms` itd.) rosły wyłącznie w klatkach i do tego `timers_step` ucinał pojedynczą deltę do 200 ms — w efekcie po zniknięciu helpera na dłużej niż czas ostatniego toasta telefon potrafił przestać odpytywać i nie wznowić połączenia bez dotknięcia ekranu. Poprawione w dwóch miejscach:
- `timers_step` liczy liczniki sieciowe (`status_auto_ms`, `queue_auto_ms`, `update_auto_ms`, `update_poll_ms`) z **realnego upływu czasu `raw_ms`** (zegar zdarzenia), a nie ucinanego `dt` przeznaczonego dla animacji;
- `OmnidashActivity` ma lekkie pobudzenie **co 2 s wyłącznie gdy aktywność jest na pierwszym planie** (`Runnable bgHeartbeat` startowany w `onResume` i usuwany w `onPause` i `onDestroy`), wysyłające `postEvent(37, null)`. Zdarzenie `EV_EXTERNAL` kod `37` nie zmienia modelu, ale dzięki istniejącemu `force_frame` dla `EV_EXTERNAL` wywołuje jedną klatkę Blood (`TICK` z `app_tick_pump`), w której działają timery sieciowe i odświeżenie. W tle aplikacja nie odpytuje i nie zużywa baterii.

### Skrypty wydawcze i klucze (poza repozytoriami)

Repozytorium `aRczi137/omnidash` zawiera źródła aplikacji Blood/Android i skrypty z tego katalogu (`work/blood-omnidash`). Kod helpera Go jest budowany z lokalnego drzewa roboczego rozszerzenia Omni360 (`tmp-issue157/repo/helper` — ścieżka domyślna w `release_dash.py`, można nadpisać zmienną środowiskową `OMNIDASH_HELPER_DIR`); lokalne drzewo `tmp-issue157` pozostaje bez commitów. Tagi wydań `v0.2.0`–`v0.2.3` wskazują commity kodu, z których zbudowano załączone paczki, a kolejne commity poprawiające samą dokumentację trafiają na `main` bez ruszania tagów i plików Release.

- **Klucze i hasła nie leżą w repozytorium:** `scripts/release_keys.py` tworzy (raz, idempotentnie) w `%LOCALAPPDATA%\OmniDashRelease\`:
  - `release-signing-key.pem` — prywatny klucz ECDSA P-256 do `.sig`,
  - `omnidash-release.keystore` (PKCS12, RSA 4096, ważność 30 lat, alias `omnidash`), `keystore.properties` i `keystore-pass.txt`,
  - pliki publiczne do kontroli: `cert-sha256.txt` i `public-point.hex`.
  Folder ma odebrane dziedziczenie ACL i uprawnienia tylko dla bieżącego użytkownika, SYSTEM i Administrators (`icacls` z SID-ami, działa także na polskiej lokalizacji Windows). Skrypt zapisuje też kopię zapasową (bez nadpisywania różniących się plików — w razie rozjazdu zatrzymuje się błędem) w **`%USERPROFILE%\Documents\OmniDashReleaseBackup\`** wraz z polskim `README-BACKUP.txt`. Warto skopiować ten folder na pendrive lub do menedżera haseł.
- `scripts/package-apk.ps1` bierze `version_code` i `version_name` z `version.json` (dla `aapt2 link`, `AndroidManifest.xml` i generowanego `version.blood`), a przy przełączniku `-Release` podpisuje `keystore.properties` kluczem release. Bez `-Release` nadal używa `~/.android/debug.keystore` do szybkich buildów deweloperskich (uwaga: taki APK ma inny podpis i nie podmieni wersji release bez odinstalowania).
- **Pełne wydanie jednym poleceniem:** `scripts/release_dash.py --version X.Y.Z --version-code N [--helper-version A.B.C] --notes-file plik.md --publish`:
  1. Ustawia `version.json`, `version.blood`, `package.blood`, `AndroidManifest.xml` i `helper/version.go` (`helperVersion`, bez ruszania `protocol`), zachowując `helperVersion` bez zmian gdy flaga `--helper-version` nie jest podana.
  2. Sprawdza, że `helperVersion` i `updatekey.go`/`latestReleaseURL` zgadzają się z kluczem i naszym repo, i uruchamia testy Blood (`check`, `test --engine vm`) i Go (`vet`, `test -count=1`) — bez `--skip-tests`.
  3. Buduje `libomnidash.so` i APK release oraz `Omni360Helper.exe`, sprawdza `-version` helpera, podpis APK (`apksigner verify --print-certs` zgodny z certyfikatem release i `aapt2 dump badging` z `REQUEST_INSTALL_PACKAGES` oraz właściwym `versionCode`/`versionName`), tworzy i weryfikuje pliki `.sig` (`sign_file` w `release_keys.py` porównuje punkt klucza publicznego z `helper/updatekey.go` i weryfikuje podpis przez `openssl dgst -verify`).
  4. Zapisuje komplet w `build/release/<tag>/` i odświeża `dist/OmniDash.apk` oraz `dist/Omni360Helper.exe`.
  5. Przy `--publish` (bez niego tylko buduje lokalnie):
     - sprawdza przez `gh api` wydanie `latest` na GitHubie i wymaga `versionCode` większego niż opublikowany (`--overwrite` pozwala świadomie nadpisać pliki istniejącego testowego wydania),
     - odmawia nadpisania istniejącego taga (bez `--overwrite`) — opublikowane tagi są niezmienne i wskazują commit, z którego zbudowano paczki,
     - kopiuje czyste źródła `work/blood-omnidash` (bez `build/`, `dist/`, `.so`, `.apk`, `.exe`, keystore i kluczy; dodatkowa asercja odrzucająca pliki sekretów) do osobnego lokalnego lustra git `%LOCALAPPDATA%\OmniDashRelease\source-repo` i wykonuje `git commit` + zwykły `git push` na `main` repozytorium `aRczi137/omnidash` (bez force-push; lokalne foldery `work/blood-omnidash` i `tmp-issue157` nie są repo git i nie są ruszane),
     - tworzy GitHub Release przez `gh release create ... --target main --latest` z 6 plikami i weryfikuje przez `gh api .../releases/latest`, że tag, flagi i wszystkie 6 assetów są na miejscu.
  - `gh` na tym komputerze jest zalogowane na konto `aRczi137` (narzędzie do wydawania; sam helper i telefon nie używają tokenu GitHuba do publicznych Release).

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

- Katalog ma **307 kluczy** dla każdego z 11 języków (razem 3377 tłumaczonych wpisów). `i18n.blood` i `i18n_tests.blood` są generowane (tabele Python `i18n_part1`–`i18n_part4` składane generatorem Python). `i18n.blood` udostępnia `tr(lang, key)`, `tr1`/`tr2`/`tr3` (placeholdery `{1}`, `{2}`, `{3}` jak w plikach `Languages/*.txt` Omni360) oraz `count_games_text` z odmianami dla polskiego (`1 gra`, `3 gry`, `12 gier`) i rosyjskiego (`1 игра`, `3 игры`, `5 игр`, `21 игра`), a dla języków bez odmiany po liczebniku (turecki, węgierski, chiński) używa formy nieodmienionej.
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
GET  /api/dash/update?k=TOKEN&vc=N[&check=1][&fetch=1] -> stan wydania GitHub, wersje, postęp/błędy, apk_ready, sha256 (bez linków GitHub i tokenów)
GET  /api/dash/update/apk?k=TOKEN                  pobrany i zweryfikowany APK (409 gdy jeszcze niegotowy; Content-Type package-archive)
POST /api/dash/update/helper?k=TOKEN               asynchroniczne sprawdzenie i instalacja podpisanej aktualizacji samego helpera z restartem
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

Skrypt `package-apk.ps1` kompiluje zasoby przez `aapt2`, Javę przez `javac` (z jar-ami z `android/libs`) i `d8`, pakuje `libomnidash.so` (`arm64-v8a`), zasoby `assets/` (fonty, licencja ZXing), wyrównuje `zipalign` i podpisuje `apksigner` — kluczem debug domyślnie albo kluczem release z `keystore.properties` przy przełączniku `-Release`. Wersję (`versionCode`, `versionName` i stałe `version.blood`) bierze z `version.json`. Wypisuje `APK ready: ...` (w PowerShellu z `2>&1` potrafi zwrócić kod 1 przez ostrzeżenia na stderr — sprawdzać tekst `APK ready` i kod `blood build`). Do wydania używać `scripts/release_dash.py`, który robi pełny build, weryfikacje, podpis ECDSA `.sig` i publikację (sekcja wyżej).

Klucz release i klucz ECDSA tworzy się / aktualizuje komendą:

```powershell
python scripts/release_keys.py
```

Testy jednostkowe:

- **Blood:** `blood check --all-errors` i `blood test --engine vm` — **41/41 testów** (wcześniejsze testy kreatora, QR, kluczy, `fx`, parowania i `i18n` — teraz 307 kluczy × 11 języków — plus nowy `update_tests.blood` z 6 grupami testów aktualizacji: porównywanie `versionCode` i brak downgrade'ów, ręczne pobierz-i-zainstaluj z `install_after`, auto-pobieranie z tostem bez samoinstalowania, błędy ECDSA/SHA/GitHub i tolerancja 2 przejściowych błędów HTTP, wyścig ze starą zapamiętaną metadaną `checking_meta` oraz błędem `meta_error_code`, porzucanie nieaktualnego pobranego APK po wyjściu nowszego `version_code` i realny czas `timers_step` dla przesunięcia 20 s między klatkami, `version_is_newer` helpera i widoczność przycisku helpera oraz bezpieczeństwo podglądu release notes UTF-8 bez Markdown). Testy istniejących komunikatów polskich ustawiają `m.lang = "pl"`, bo domyślny język modelu to angielski.
- **Go:** `go vet .` i `go test . -count=1` — wszystkie przechodzą, w tym `dash_pair_test.go`, `dash_update_test.go` i `update_swap_test.go`:
  - sparowane `/fetch` z nagłówkiem `Authorization: LOW …` zapisuje klucze do `archiveorg.json` i przetrzymuje restart, bez ujawniania kluczy w API; niesparowane `/fetch` nie może podstawić kluczy; rotacja się zapisuje.
  - `/qr`, `/qr.png` i `/api/pair-info` tylko na loopbacku i za tokenem, CSP, poprawny PNG 360×360, allowlist IP dla hosta QR.
  - Aktualizacje APK w `dash_update_test.go` na lokalnym fałszywym serwerze GitHub (`httptest`): pobranie podpisanego testowym kluczem ECDSA APK, weryfikacja `.sig` i SHA-256, serwowanie bajtów z poprawnym `Content-Type`, `version_code` > telefon (`update_available` tylko dla mniejszego `vc` na telefonie), brak ponownego pobierania APK z sieci po restarcie helpera (odczyt z dysku `ready.json` + weryfikacja SHA), limity częstotliwości zapytań API GitHub, odrzucenie zmienionych bajtów przy tej samej długości (`sig`) i zgodnego podpisu przy złym SHA-256 w manifeście (`sha`) — nigdy nie serwuje niezweryfikowanego pliku (409); straże 401 dla złego/braku tokenu i 405 dla złej metody (w tym na `/api/dash/update/helper`).
  - Podmiana pliku helpera (`TestHelperSelfUpdateSwap` na Windows, proces potomny z kopią binarki `Omni360Helper.exe` w katalogu tymczasowym): prawdziwe `installFrom` pobiera nowy `.exe` i `.sig` z serwera testowego, przechodzi `verifySignature`, przenosi stary plik do `.old`, wstawia nowy, woła `restart` (przechwycone przez `restartImpl`) i po wyjściu procesu `removeOldProgram` kasuje `.old`, zostawiając nową binarkę na dysku.
  - Test regresji `TestDashUpdateNeverTouchesStockJustGillinRepo` pilnuje, że `latestReleaseURL` wskazuje `aRczi137/omnidash` i nigdy `JustGillin`.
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

### Nowe testy E2E aktualizacji (z prawdziwymi publicznymi Release na `aRczi137/omnidash` i emulatorzem)

Wydania testowe zostały opublikowane naprawdę na `https://github.com/aRczi137/omnidash` (`v0.2.0`, `v0.2.1`, `v0.2.2` z osobnymi commitami na `main`; `latest` to `v0.2.2` z `helperVersion=1.3.1` i `versionCode=4`):

- **Kontrole bezpieczeństwa na żywym helperze (`1.3.0`):** `/api/dash/update` bez tokenu i ze złym tokenem → 401, `POST` na GET-ową trasę → 405, `/api/dash/update/apk` przed pobraniem paczki → 409 `not_ready`, `POST /api/dash/update/helper` ze złym tokenem → 401. JSON aktualizacji nie zawiera tokenu helpera, linków `browser_download_url` GitHub ani pól kluczy archive.org. Helper sam pobrał z publicznego `api.github.com/repos/aRczi137/omnidash` manifest `0.2.0` bez błędu (`meta_error_code` puste).
- **Klucz release vs debug:** próba `adb install -r` release-signed `0.2.0` na starszej kopii debug dała oczekiwane `INSTALL_FAILED_UPDATE_INCOMPATIBLE` (podpisy różne), po jednorazowym odinstalowaniu czysta instalacja przeszła z `versionCode=2`, `versionName=0.2.0`.
- **Automatyczne pobieranie bez klikania:**
  - telefon `0.2.0` po zwykłym uruchomieniu ponownie z `auto_update=true` sam odpytał helpera, pobrał z niego zweryfikowane APK i wykazał banner na Home (`Aktualizacja 0.2.1 gotowa do instalacji` — **5,4 s** od startu), a przy kolejnym wydaniu już `Aktualizacja 0.2.2 gotowa do instalacji` (**4,9 s**);
  - helper przy przejściu na `v0.2.2` pobrał z GitHuba `OmniDash-4.apk` (4 568 934 B dla `0.2.1` i odpowiadający mu `0.2.2`), przeszedł podpis i SHA, zapisał `ready.json` i usunął starszy plik `OmniDash-3.apk` z katalogu `dash_updates`.
- **Aktualizacja helpera z poziomu telefonu (`1.3.0 → 1.3.1` na Windows):** kliknięcie na telefonie **Zaktualizuj helper na PC do 1.3.1** wywołało na żywym helperze na porcie 36061 sekwencję udokumentowaną w `run.log`: `Omni360 Helper 1.3.1 is out (v0.2.1) - this is 1.3.0` → `updating to 1.3.1 from https://github.com/aRczi137/omnidash/releases/download/v0.2.1/Omni360Helper.exe` → `the update's signature checks out` → `restarting`. Stary proces (PID 22448) zszedł, na tym samym porcie 36061 wstał nowy proces (PID 22416) z tymi samymi argumentami (`-data`, `-port`, `-dash-token`) i wersją `1.3.1` (potwierdzone przez `/api/dash/status` i `Omni360Helper.exe -version`), a `.exe.old` został sprzątnięty przy starcie.
- **Instalacja APK w miejscu (`0.2.0` → `0.2.2`, `versionCode` 2 → 4):**
  - kliknięcie przycisku instalacji na telefonie `0.2.0` otworzyło ekran Androida **Install unknown apps → OmniDash 0.2.0 → Allow from this source**; po włączeniu przełącznika i Back aplikacja sama otworzyła systemowy instalator z `onResume` (bez kolejnego klikania w apce);
  - system pokazał okno `Do you want to update this app?` z przyciskiem **Update**, a następnie ekran Google Play Protect `App scan recommended` (po rozwinięciu **More details** z linkiem **Install without scanning**); po wyborze instalacji pakiet zaktualizował się do **`versionCode=4` (`versionName=0.2.2`)**;
  - po ponownym uruchomieniu aplikacja weszła **prosto na Home** (bez kreatora), zachowała język polski, adres i token helpera, wszedła w kontakt z `helper 1.3.1` i w karcie Ustawień pokazała `Wersja aplikacji: 0.2.2`, `PC 1.3.1` oraz `Masz najnowszą wersję (0.2.2).` (zrzut `09_updates_card_pl.png` i Home `05`-podobny bez bannera). Banner aktualizacji zniknął, bo telefon jest już na najnowszej wersji.
- **Testy ponownego łączenia i błędów na `0.2.2`:**
  - po zabiciu helpera na PC i jego ponownym uruchomieniu, przy **całkowitym braku jakichkolwiek zdarzeń dotyku/gestów wysłanych do telefonu przez 35 s**, telefon sam wysłał do helpera 3 zapytania `/api/dash/status` i wrócił do stanu online (pilka `PC 1.3.1` na karcie wymaga `helper_state == H_ONLINE`);
  - ręczne **Sprawdź aktualizacje** przy działającym helperze poprawnie poczekało na GitHub i zakończyło się zielonym `Masz najnowszą wersję (0.2.2).` (asercja pikseli: zielone > 300, czerwonych 0);
  - ręczne **Sprawdź aktualizacje** przy zatrzymanym helperze pokazało czerwony komunikat `Nie udało się sprawdzić aktualizacji przez helpera na PC.` (`13_update_offline_error_pl.png`, >600 czerwonych pikseli, brak komunikatu o aktualności), a po ponownym uruchomieniu helpera telefon sam odzyskał połączenie (`PC 1.3.1`); po kolejnym ręcznym sprawdzeniu karta znowu wróciła do zielonego stanu;
  - zewnętrzny `adb shell content read --uri content://org.omnidash.app.apkprovider/anything.apk` został odrzucony przez Androida wyjątkiem `SecurityException` (provider `exported="false"`);
  - w finalnych przebiegach **0 wpisów FATAL EXCEPTION / SIGSEGV / Blood frame failed** w logcat; skale animacji systemowych pozostały `1.0`.

### Poprawki UI w `0.2.3` (`versionCode=5`)

- **Wyśrodkowanie nazw języków:** przyciski wyboru języka w kreatorze i siatce Ustawień dostały symetryczny padding pionowy i wysokość `.Hug` zamiast stałej wysokości z tekstem u góry. Sprawdzone na emulatorze (1080×2412): na kroku `2 / 3` wszystkie 11 pozycji ma tekst na środku, a w Ustawieniach siatka 2-kolumnowa również trzyma równy odstęp góra/dół.
- **Nowa ikona QR:** zamiast ręcznie rysowanego schematu QR (`draw_qr_illustration`, usunięty z `fx.blood`) krok `3 / 3` używa ikony Phosphor `qr-code` (`IC_QR = 0xe3e6`, sprawdzona w `phosphor_selection.json` i wbudowanym `Phosphor.ttf`) o rozmiarze 48 pt w zielonym kafelku 92×92 z zaokrągleniem 26 i delikatną ramką. Wygląd sprawdzony po polsku i angielsku.
- **Wydanie:** `v0.2.3` opublikowane na `aRczi137/omnidash` (helper pozostał `1.3.1` — bez potrzeby restartu na PC), `dist/OmniDash.apk` jest bajt w bajt zgodny z plikiem wydania; Blood `41/41`, `go vet`, `go test` i weryfikacja certyfikatu release przeszły. Test na emulatorze: instalacja `adb install -r` nad `0.2.2` przeszła bez odinstalowania (ten sam klucz release), a po wyczyszczeniu danych kreator i oba poprawione ekrany działają bez błędów w logcat.

Nie sprawdzone (do Twoich testów na sprzęcie):

- **Prawdziwy Xbox 360 z Omni360 i prawdziwe klucze archive.org:** nie pobierano prawdziwych gier z archive.org prawdziwymi kluczami i nie testowano na żywej konsoli meldunku, XBDM (port 730), FTP z `settings.txt` konsoli ani instalacji z `/pc/queue` (ten kod działa po stronie konsoli i nie był tu budowany XDK-iem). Przejęcie kluczy z konsoli sprawdzono na lokalnym wywołaniu `/fetch` z tokenem sparowania konsoli i nagłówkiem `Authorization: LOW` — sam format nagłówka jest identyczny z tym, co wysyła konsola w `main.cpp`/`DownloadQueue.cpp`, ale na konsoli potwierdź, że po pierwszym pobraniu przez helpera Sklep na telefonie pokazuje „Klucze OK” bez proszenia o klucze.
- **Fizyczny telefon i ostrość prawdziwej kamery:** skanowanie kodu z ekranu monitora prawdziwą kamerą telefonu (światło, odbicia, autofokus, odległość) nie było możliwe do sprawdzenia na emulatorze — na emulatorze sprawdzono cały potok aparatu i osobno dekodowanie prawdziwych PNG z `go-qrcode` w `QrScanner` oraz linki `omnidash://pair`. Jeśli auto-skanner na Twoim telefonie miałby problem z ostrością, jest opcja zrzutu ekranu kodu i „Pick QR from image” (dekodowanie z pliku jest deterministyczne i przeszło testy), albo zeskanowanie zwykłym aparatem telefonu przez link `omnidash://pair`. Na innym Androidzie (12 lub starszym) i innej gęstości DPI sprawdź też odstępy kreatora i modali.
- **Odkrywanie helpera rozgłoszeniowe UDP na żywym Wi-Fi:** parser i nieblokujący odczyt są napisane i nie zawieszają wątku UI, ale emulator Androida (NAT `10.0.2.x`) nie dostarcza pakietów broadcast z sieci LAN komputera do gościa, więc przycisk „Szukaj helpera w Wi-Fi” nie znalazł by na emulatorze helpera drogą broadcastu — na prawdziwym telefonie w tej samej sieci Wi-Fi sprawdź go jako dodatek do QR (sieci gościnne z izolacją klientów i tak blokują broadcasty i połączenia LAN).
- **Zapora Windows przy profilu Publicznym na fizycznym telefonie:** emulator łączył się z PC także przez adres `192.168.100.15` (ruch NAT wychodzi z samego PC), natomiast ruch z fizycznego telefonu w Wi-Fi do PC z siecią ustawioną jako Publiczna może zostać zablokowany przez zaporę Windows — wtedy zezwól `Omni360Helper.exe` na sieciach prywatnych w oknie zapory lub zmień profil domowej sieci Ethernet/Wi-Fi na Prywatny.
- **Jednorazowa zmiana podpisu APK na release:** obecny `dist/OmniDash.apk` jest podpisany stałym kluczem release, a wcześniejsza wersja testowa kluczem debug — Android nie pozwala zainstalować release nad debug bez odinstalowania. Przy kolejnych wydaniach z `release_dash.py` podpis pozostaje ten sam i aktualizacje instalują się w miejscu. Utrata kluczy z `%LOCALAPPDATA%\OmniDashRelease` (i z ich kopii w `Documents\OmniDashReleaseBackup`) oznacza, że przyszłe aktualizacje będą wymagały odinstalowania apki (helper nie przyjmie też wydań podpisanych nowym kluczem ECDSA bez ponownej kompilacji `updatekey.go` i jednorazowej aktualizacji helpera). Zrób kopię folderu `Documents\OmniDashReleaseBackup` w bezpiecznym miejscu poza tym komputerem.
- **Google Play Protect i zgoda na instalację na prawdziwym telefonie:** na emulatorze Play Protect pokazał `App scan recommended` z linkiem `Install without scanning` po rozwinięciu szczegółów. Na innym modelu telefonu lub zalogowanym koncie Google tekst/kolejność przycisków Play Protect może być inna — to systemowe okno Google, aplikacja nie może go ominąć. Sam ekran potwierdzenia instalatora Androida też zawsze zostaje. Na telefonie nie testowano tego na fizycznym urządzeniu (tylko emulator API 34).
- **Zapora dla fizycznego telefonu przy pobieraniu aktualizacji:** pobieranie aktualizacji telefonu odbywa się po LAN z portu 36061, więc przy sieci Ethernet ustawionej jako **Publiczna** na PC zapora Windows może blokować ruch z fizycznego telefonu — obowiązują te same zalecenia profilu Prywatnego co przy parowaniu.
- **Drobne kosmetyczne ograniczenie pliku `.exe`:** wbudowany zasób ikony/manifestu Windows w istniejącym pliku `rsrc_windows_amd64.syso` ma wpisany identyfikator wersji zasobu `1.2.0.0` (z `winres.json`), a narzędzie `winres` nie było zainstalowane, żeby go przebudować. Dlatego Windows w Właściwościach pliku w zakładce Szczegóły może pokazywać `1.2.0.0`, podczas gdy rzeczywista wersja programu w zasobniku, w `-version`, w `/health` i w aplikacji jest `1.3.1`.
- **Drobna uwaga UI po odzyskaniu sieci:** czerwony wynik ostatniej ręcznej próby aktualizacji pozostaje widoczny na karcie jako ostatni wynik, dopóki użytkownik nie kliknie ponownie **Sprawdź aktualizacje** (sam stan połączenia i zielona odznaka helpera wracają automatycznie).

## Struktura kodu (najważniejsze pliki)

W `work/blood-omnidash` (wszystkie w namespace `omnidash`, bez `priv` dla symboli współdzielonych między plikami):

- `main.blood` — `Model`, `Msg`, `draw` (kreator gdy `!s.onboarded`, inaczej Ustawienia lub zakładki, modale, overlaye toasta/sukcesu/transferu/intro), intro i jego zegar, parser statusu (`DashReply` z `keys_saved`), `android_event` (kolejność `receive_editor` → `route`, zdarzenia `EV_EXTERNAL`: `1`, `3`, `11`, `12`, `21`, `22`, `24` wynik QR, `25` deep link, `26`–`29` błędy skanera/pickera jako toasty, `31` Back, `32` postęp pobierania aktualizacji na telefon, `33` APK pobrane i zweryfikowane na telefonie, `34` błąd pobierania/instalatora, `35` pakiet zastąpiony w miejscu; `37` to pobudzenie heartbeat z Javy bez osobnej gałęzi) i `force_frame` z `REQ_WANTS_FRAME` oraz `invalidate()` przed `present`.
- `version.json` (jedyne źródło `version_name` i `version_code` dla APK) i generowany z niego `version.blood` (`APP_VERSION_NAME`, `APP_VERSION_CODE`).
- `i18n.blood` (generowany katalog 307 kluczy × 11 języków, `tr`/`tr1`/`tr2`/`tr3`, `replace_token` bajtowe, `count_games_text`, listy kodów i nazw), `i18n_tests.blood`.
- `pair.blood` — czysty parser linków `omnidash://pair` i JSON, `url_decode`, `query_param`, parser rozgłoszenia UDP, `qr_labels_text` dla etykiet nakładki aparatu. `pair_tests.blood` — testy parserów, fx i maszyny kreatora.
- `fx.blood` — czysta matematyka animacji (`fx_pop_scale`, `fx_shake_px`, `fx_check_p`, `fx_ease_out`, `fx_ease_out_back`), rysowanie wektorowych badge'y (`fx_draw_badge`, `fx_draw_home_indicator`), lekkie `fx_round_rect`/`fx_corner_fan` (oszczędność budżetu `CTX_TRIS`) i ilustracja QR.
- `wizard.blood` — trzy kroki kreatora z zachowaniem braku dodatkowych pól edytorów na ścieżkach FQN (ręczny tryb otwiera istniejący ekran Ustawień).
- `ui_common.blood` — kolorowe pigułki, karty, dolna nawigacja z tłumaczonymi etykietami, animowany toast (`uc_toast_overlay`), ekran sukcesu (`uc_success_overlay`), `ts_field_err`, overlay transferu.
- `ui_dash.blood`, `ui_store.blood`, `ui_queue.blood`, `ui_games.blood`, `ui_files.blood`, `ui_settings.blood`, `ui_modals.blood` — ekrany i modale na `tr*`; w Ustawieniach pola `host_ed` i `token_ed` muszą zostać bezpośrednimi dziećmi `set_card` w `set_scroll` (`root.app.screen.set_scroll.set_card.host` i `.token`), bez dodatkowych kontenerów wokół `declare`. Karta `update_card` (`draw_update_card` w `ui_update.blood`) i banner `update_banner` (`draw_update_banner`, wołany z `ui_dash.blood`) nie mają natywnych `Editor`ów.
- `editors.blood` — stałe FQN 8 pól `ui.android.Editor`; `ed_receive_all` wołane przed `ui.android.route` i wyłączające aktywne odkrywanie UDP przy ręcznej edycji hosta.
- `actions.blood`, `actions_msg.blood` — czyste formatowanie i komunikaty błędów przez `tr*` (`friendly_api_error` dopasowuje nadal po angielskich wzorcach z helpera `msg`, ale zwraca lokalizowane komunikaty), `set_toast`/`set_busy_toast`/`clear_busy_toast`, `sync_editor_placeholders`, `refresh_helper_detail`, `compute_console_detail`, `apply_pair_text`, `handle_back_nav` z obsługą kreatora i reducer `app_on_message` (ustawia flagi `req_kind`/`qr_start_req`/`qr_pick_req`/`discover_ms`/`prefs_dirty`, nie woła efektów sieciowych).
- `net.blood`, `net_jobs.blood`, `pump.blood` — non-blocking HTTP/1.0, externy `DashNet`/`DashFiles`/`DashBridgeUI` (w tym `update_start`, `update_cancel`, `update_install`), persystencja `SavedSettings` (`host`, `token`, `auto_refresh`, `lang`, `onboarded`, `auto_update`, `update_skip_tag`), `start_status_job`, czyste `pair_result_transition` + `finish_pair_status`, `close_status_jobs`, `timers_step` (liczniki sieciowe z `raw_ms`, animacje z `dt`), odpytywanie UDP, obsługa flag `update_*` i `helper_upd_req` oraz pobieranie `/api/dash/update` zadaniem `update_check`.
- `update_jobs.blood` + `update_tests.blood` — czysty model maszyny aktualizacji (`apply_update_status`, `apply_update_dl_progress`, `apply_update_dl_done`, `apply_update_dl_error`, `apply_update_replaced`, `version_is_newer`, `update_banner_visible`, `update_notes_preview`), `start_update_status_job`, `start_helper_self_update_job` i `start_phone_update_download`.
- `android/java/org/bloodlang/ui/OmnidashActivity.java` — aktywność (paski `#161616`, splash exit, pojedyncza ścieżka Back, `singleTask` deep linki, MediaStore, SAF, statyczne mosty JNI dla QR i aktualizacji oraz 2-sekundowe pobudzenie `bgHeartbeat` w `onResume`/`onPause`/`onDestroy`).
- `android/java/org/bloodlang/ui/ApkUpdater.java` — pobieranie APK z helpera w tle z paskiem postępu i strumieniowym SHA-256, anulowanie, otwieranie instalatora z `ApkProvider` (`content://`) i obsługa powrotu z ekranu uprawnień (`waitingInstallPermission`) oraz sprzątanie starych plików z cache po zastąpieniu pakietu.
- `android/java/org/bloodlang/ui/ApkProvider.java` — własny `ContentProvider` tylko do odczytu dla `cache/dash_update/*.apk` (`query` z `_display_name` i `_size`, `openFile` `MODE_READ_ONLY`, `getType` APK MIME), bez AndroidX.
- `scripts/release_keys.py` i `scripts/release_dash.py` — generowanie/backup kluczy ECDSA i keystore release oraz kompletny build, podpis i publikacja na `aRczi137/omnidash`.
- `android/java/org/bloodlang/ui/QrScanner.java` — Camera2 + ZXing, nakładka `FrameLayout` z `TextureView`, `FinderView` i natywnymi przyciskami galerii/anuluj, dekodowanie obrazków z galerii (rotacje + inwersja).
- `android/host/omnidash_platform.c` — sockety TCP, pliki `0600`, JNI bridge (w tym `omnidash_qr_start`, `omnidash_qr_stop`, `omnidash_qr_pick`, `omnidash_haptic`, `omnidash_udp_discover`).
- `android/libs/zxing-core-3.5.3.jar`, `android/libs/zxing-LICENSE.txt`, `android/assets/licenses/zxing.txt` — ZXing core 3.5.3 i licencja; `scripts/package-apk.ps1` — pakowanie z jarami z `android/libs`.

W `tmp-issue157/repo/helper`:

- `dash_pair.go` — format URI, kandydaci IP LAN, allowlist adresu QR, trasy loopback `/qr`, `/qr.png`, `/api/pair-info` oraz HTML/CSS/JS strony QR; `dash_pair_test.go` — testy powyżej.
- `dash_update.go` — `dashUpdater` (pamięć podręczna API GitHub, pobieranie i weryfikacja `.sig` + SHA-256 do `dataDir/dash_updates`, `ready.json` i odczyt po restarcie, sprzątanie starych plików) oraz trasy `/api/dash/update`, `/api/dash/update/apk` i `POST /api/dash/update/helper`; `dash_update_test.go` — testy tych tras, limitów API, odrzucania złego podpisu/hasha i trwałości po restarcie.
- `update.go` — `latestReleaseURL` przekierowany na `aRczi137/omnidash` (dalszy kod `verifySignature`, `newerVersion` i `replaceProgram` bez zmian logiki); `updatekey.go` — klucz publiczny ECDSA wydawcy OmniDash (generowany z klucza prywatnego przez `release_keys.py`); `version.go` — `helperVersion = "1.3.1"` (`protocol = 2` bez zmian); `main.go` — rejestracja `/api/dash/update/helper`, zmienną `restartImpl` dla testu podmiany i komentarz nagłówkowy tras; `update_swap_test.go` — test podmiany pliku `.exe` w procesie potomnym.
- `pcfirst.go` — `pcQueue` z `keysSaveMu`, atomowy `saveKeys`, `learnAuthHeader` (współdzielenie kluczy z konsolą), `newPcMuxWithDash` (rejestracja loopbackowych tras QR; `newPcMux(q, token)` pozostaje wrapperem dla istniejących testów).
- `serve.go` — wywołania `q.learnAuthHeader` w chronionych przez `p.requireToken` `/fetch` i `/file/`; `dash.go` — pole `keys_saved` w `dashStatus` (liczone z jednego `snapshot()` kolejki); `main.go` — `app.pcQRURL`, `startPcPage(a, dashToken)` tworzy link do `/qr` i przekazuje `dashToken` do loopbackowego muxa; `tray.go` — pozycja **Connect phone with QR…** otwierająca `a.pcQRURL`; `page.html` — zielony przycisk **Connect phone with QR…** i uzupełniony opis kluczy.

Lokalne foldery `tmp-issue157` i `work/blood-omnidash` nie były commitowane ani resetowane w git (brak `git checkout`, `reset`, `stash`, `commit` w tych katalogach). Na `aRczi137/omnidash` wypychany jest wyłącznie czysty snapshot źródeł `work/blood-omnidash` przez osobne lustro git w `%LOCALAPPDATA%\OmniDashRelease\source-repo` (`scripts/release_dash.py`); `tmp-issue157` pozostaje lokalną kopią roboczą helpera i dokumentacji Omni360.
