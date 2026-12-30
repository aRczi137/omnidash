# OmniDash: system wizualny

Opis kierunku i zasad wizualnych aktualnej aplikacji, zarówno w wersji demo, jak i produkcyjnej (`0.2.17`). Powstał na podstawie audytu wyglądu, katalogu avoid-ai-design, wskazówek superdesign i biblioteki Kinetics (kinetics.colorion.co).

## Kierunek: panel konsoli, nie dashboard z kafelkami

Telefon ma być pilotem do konsoli Xbox 360, którą widzisz w pokoju. Ekran pokazuje przede wszystkim to, co konsola robi teraz, a resztę chowa w spokojną listę. Marka Omni360 zostaje: ciemne tło i zieleń Xbox. Zieleń przestaje być tłem i ozdobą, zaczyna znaczyć stan. Typografia to IBM Plex Sans (tekst) i IBM Plex Mono (dane techniczne). Ikony pochodzą z Solar Linear (`icons.d2studio.dev`).

## Zasady widoczne na ekranie

1. Zieleń tylko dla stanu: online, postęp, gotowe. Przyciski główne są jasne (kremowe na grafitcie), zielone zostają dla statusu.
2. Jeden poziom kontenera. Karta nie leży w karcie. Temperatury, pamięć i stan kolejki są częściami jednego pasa statusu.
3. Bez ALL CAPS i bez kropek środkowych w etykietach. Nagłówki sekcji zdaniami, małe etykiety tylko tam, gdzie coś znaczą.
4. Bez kafelków ikon. Ikona stoi sama, w jednym rozmiarze i jednej grubości linii (Solar Linear z icons.d2studio.dev).
5. Ikony akcji w nagłówku mają podpis albo są schowane w jednym menu. Cztery identyczne kwadraty w Plikach znikają.
6. Liczby, które coś znaczą, pokazujemy raz i w kontekście. Rząd czterech kafelków KPI (Home, Kolejka) zastępuje jedna linia stanu.
7. Poziome filtry mają widoczną krawędź następnego elementu i podpowiedź przewijania, a etykiety nie łamią się w środku wyrazu.
8. Typografia: IBM Plex Sans na cały tekst (tytuły Bold, śródtytuły SemiBold, opisy Regular), IBM Plex Mono Medium na dane liczbowe: temperatury, pamięć, rozmiary, procenty i liczniki.
9. Filtry, przyciski i małe akcje wyglądają jak smukłe pastylki z pełnym zaokrągleniem, bez białej obwódki po naciśnięciu lub na fokusie.

## Paleta (propozycja tokenów)

| Rola | HEX | Użycie |
|---|---|---|
| Grafit | #161616 | tło aplikacji |
| Panel | #1D1E1C | jeden poziom powierzchni |
| Linia | #2F322E | delikatny podział zamiast ramek kart |
| Tekst | #F2F1EC | główny, ciepła biel zamiast czystej |
| Tekst drugi | #C4C3BC | opisy |
| Przygaszony | #8E8F88 | podpisy, jednostki |
| Zieleń stanu | #74D874 | online, postęp, OK |
| Zieleń akcji | #107C10 | tylko wypełnienie głównego przycisku |
| Oliwka | #B8C4A0 | drugi akcent dla danych technicznych, np. temperatur |
| Ostrzeżenie | #F0BE12 | oczekiwanie |
| Błąd | #FF7066 | błąd |

Neutralne szarości są lekko ciepłe i zielonkawe, żeby pasowały do grafitu, a nie wyglądały jak domyślny „zinc” z biblioteki.

## Promienie i odstępy

- Duże powierzchnie: 18, a nie 20 z cieniem i squircle na wszystkim.
- Karty gier w sklepie: 14. Wiersze list: 14.
- Filtry, przyciski i małe akcje: pełny pill i smuklejsza wysokość, spójna z dolną nawigacją.
- Squircle tylko na logo i awatarze, nie na każdej karcie.
- Odstępy w rytmie 4/8/12/16/24/32, z większym światłem między sekcjami niż wewnątrz.

## Ruch

Z Kinetics bierzemy tylko wzorce, które komunikują zmianę stanu:

| Wzorzec | Gdzie w OmniDash | Wartości |
|---|---|---|
| Push Button | przyciski główne i „Dodaj do kolejki” | dół o 4 px przy wciśnięciu, 60 ms, krawędź znika |
| Tab Pill Glide | dolna nawigacja i filtry | pływająca kapsuła z aktywną ikoną i etykietą przesuwa się między zakładkami, 0,4 s |
| Notification Slide-in | powiadomienia | wjeżdżają z górnej krawędzi i sprężyście osiadają |
| Toast Overshoot | potwierdzenia „Dodano do kolejki” | wysuwa się z dołu z lekkim przestrzeleniem, 0,55 s |
| Swipe to Reveal | tablety zadań w Kolejce | przesunięcie w lewo odsłania „Usuń”, a dla błędu także „Ponów”; próg 50%, jedno otwarte zadanie, dotknięcie przełącza, usunięcie wymaga potwierdzenia Tak/Nie |
| Number Counter | postęp pobierania, temperatura | cyfra podskakuje o 1,2 przy zmianie, tylko gdy wartość naprawdę się zmienia |

- Panel, który się rozwija, używa cubic-bezier(0.16, 1, 0.3, 1) 0.45 s, bez sprężyny.
- Aktywna ikona w dolnym menu lekko rośnie przy przełączeniu zakładki.
- `reduce_motion` wyłącza podskoki, overshoot i animacje ikon, zostaje zwykłe przejście.
- Zakaz: falowanie tekstu, obracające się kostki, magnetyczne przyciski, animowane tła.

## Ekran po ekranie

**Home (Start)**
- Na górze pasek: wordmark OmniDash z czystym znakiem logo, a obok po prawej pigułka stanu konsoli (Online/Demo) i jedna ikona zębatki.
- Główna karta stanu: duża nazwa tytułu (nazwa gry z biblioteki albo Ekran główny zamiast ścieżki `\Device\...`), pod nią blok Guide live z tytułem ID, czasem sesji, łącznym czasem i liczbą startów (gdy play-time jest włączone) oraz czterema odczytami temperatur CPU/GPU/pamięć/obudowa obok siebie.
- Sekcja „Sterowanie konsolą” w tej samej karcie: przyciski Restart i Wyłącz obok siebie oraz przycisk zrzutu ekranu pod nimi. Działają w grze oraz na pulpicie (przy wtyczce z `home_power`); bez wymaganej telemetrii lub wtyczki pojawia się krótki tekst z powodem.
- Pod kartą statusu pasek kolejki z liczbami w jednej linii i przyciskiem otwierania Kolejki (albo podsumowaniem aktywnego pobierania).

**Sklep**
- Nagłówek z licznikiem gier i sortowaniem jako zwykły tekst po prawej.
- Wyszukiwanie i filtry platform w jednym rzędzie z widocznym przewijaniem.
- Karta gry: mała okładka po lewej, nazwa, platforma i rozmiar, akcja po prawej. Bez chipa „In PC queue” w każdym wierszu, tylko zielona kropka przy kolejce.

**Kolejka**
- Liczniki jako jedna linia pod tytułem.
- Każde zadanie to osobna, zaokrąglona tabletka: nazwa, pasek postępu i stan tekstem. Bez pierścieni postępu i bez menu trzech kropek.
- Przesunięcie tabletki w lewo odsłania „Usuń” (84 dp). Zadanie z błędem odsłania „Ponów” i „Usuń” (168 dp). Po wybraniu „Usuń” pojawia się potwierdzenie Tak/Nie.
- Failed/missing jobs also show a "Check reason" button in a separate non-draggable row below the card so single taps are not claimed by swipe-to-reveal.
- Aktywny transfer jako pierwsza tabletka z większym paskiem.

**Gry**
- List rows show bare game icon, name, kind, ID, optional Favourite/Hidden badges and a visual folder icon on the right. Tapping a row opens game options; opening the folder in Files is an explicit button inside the modal.
- Drive chips stay above a measured, wrapped chip strip (All, Favourites, Hidden, collections) inside a bounded scroll strip, with a Library diagnostics button below. A pending-marks banner above the list opens the Omni360 reload confirmation.

**Pliki**
- Nagłówek: tytuł, ścieżka ze strzałką w górę, potem jeden przycisk „Dodaj” z menu (folder, upload) i zębatka; żeton dysków w poziomie pod ścieżką.
- Wiersze folderów i plików z samą ikoną i tekstem. Foldery o nazwie znanego Title ID pokazują nazwę gry dużą czcionką, a pod nią ID i typ wpisu.
- Błąd FTP pokazuje porady o włączeniu FTP tylko przy braku połączenia, błędzie logowania lub offline konsoli. Brak folderu ma własny tytuł i krótką treść, a podczas gry dokłada notkę, że FTP wróci na pulpicie.

**Ustawienia**
- Języki jako lista z nazwą języka i kodem, zaznaczony wiersz z zieloną kreską z lewej.
- Karty tylko dla trzech grup: Język, Aplikacja, Połączenie. Nagłówki normalnymi zdaniami.

**Kreator**
- Powitanie z logo, wyśrodkowanym tekstem i przyciskiem „Get started” przypiętym do dołu.
- Domyślny język to English. Krok QR ma ikonę `qr-code` Line Duotone z icons.d2studio.dev, powiększoną do 108.
- Ręczne wpisanie adresu i tokenu otwiera połączenie w kreatorze, a strzałka wstecz wraca do kroku QR.

## Stan i granice

- Zasady są wdrożone w aktualnej aplikacji. Nowe ekrany i poprawki powinny ich przestrzegać.
- Nie kopiujemy kolorów ani animacji z Kinetics jeden do jednego, bierzemy tylko wzorce ruchu pasujące do pilota.
- Zmiany logiki, dane demo i działanie przycisków opisują kod i testy, nie ten dokument.
