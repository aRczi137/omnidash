# OmniDash Dev: kierunek redesignu

Dokument na podstawie audytu `DESIGN-AUDIT.md`, katalogu avoid-ai-design, wskazówek superdesign i biblioteki Kinetics (kinetics.colorion.co). Obowiązuje wersję Dev (`org.omnidash.demo`, `DEMO_BUILD`). Produkcyjnego `0.2.4` nie zmieniamy.

## Kierunek: panel konsoli, nie dashboard z kafelkami

Telefon ma być pilotem do konsoli Xbox 360, którą widzisz w pokoju. Ekran pokazuje przede wszystkim to, co konsola robi teraz, a resztę chowa w spokojną listę. Marka Omni360 zostaje: ciemne tło i zieleń Xbox. Zieleń przestaje być tłem i ozdobą, zaczyna znaczyć stan. W wersji Dev typografia to IBM Plex Sans (tekst) i IBM Plex Mono (dane techniczne). Inter i Space Grotesk zostają tylko w wersji produkcyjnej.

## Zasady widoczne na ekranie

1. Zieleń tylko dla stanu: online, postęp, gotowe. Przyciski główne są jasne (kremowe na grafitcie), zielone zostają dla statusu.
2. Jeden poziom kontenera. Karta nie leży w karcie. Temperatury, pamięć i stan kolejki są częściami jednego pasa statusu.
3. Bez ALL CAPS i bez kropek środkowych w etykietach. Nagłówki sekcji zdaniami, małe etykiety tylko tam, gdzie coś znaczą.
4. Bez kafelków ikon. Ikona stoi sama, w jednym rozmiarze i jednej grubości linii (Solar Linear z icons.d2studio.dev).
5. Ikony akcji w nagłówku mają podpis albo są schowane w jednym menu. Cztery identyczne kwadraty w Plikach znikają.
6. Liczby, które coś znaczą, pokazujemy raz i w kontekście. Rząd czterech kafelków KPI (Home, Kolejka) zastępuje jedna linia stanu.
7. Poziome filtry mają widoczną krawędź następnego elementu i podpowiedź przewijania, a etykiety nie łamią się w środku wyrazu.
8. Typografia: IBM Plex Sans na cały tekst (tytuły Bold, śródtytuły SemiBold, opisy Regular), IBM Plex Mono Medium na dane liczbowe: temperatury, pamięć, rozmiary, procenty i liczniki.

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
- Karty gier w sklepie: 14. Wiersze list: 14. Chipy filtrów: 10, nie pigułki.
- Squircle tylko na logo i awatarze, nie na każdej karcie.
- Odstępy w rytmie 4/8/12/16/24/32, z większym światłem między sekcjami niż wewnątrz.

## Ruch z Kinetics (tylko tam, gdzie komunikuje)

Biblioteka Kinetics daje 162 wzorce ruchu. Bierzemy cztery, nie wszystkie:

| Wzorzec z Kinetics | Gdzie w OmniDash | Wartości |
|---|---|---|
| Push Button | przyciski główne i „Dodaj do kolejki” | dół o 4 px przy wciśnięciu, 60 ms, krawędź znika |
| Tab Pill Glide | dolna nawigacja i filtry | podświetlenie przesuwa się między zakładkami, cubic-bezier(0.65, 0, 0.35, 1), 0.4 s |
| Toast Overshoot | potwierdzenia „Dodano do kolejki” | wysuwa się z dołu z lekkim przestrzeleniem, cubic-bezier(0.18, 1.25, 0.4, 1), 0.55 s |
| Number Counter | postęp pobierania, temperatura | cyfra podskakuje o 1.2 przy zmianie, tylko gdy wartość naprawdę się zmienia |

- Panel, który się rozwija, używa cubic-bezier(0.16, 1, 0.3, 1) 0.45 s, bez sprężyny.
- `reduce_motion` wyłącza podskoki i overshoot, zostaje zwykłe przejście.
- Zakaz: falowanie tekstu, obracające się kostki, magnetyczne przyciski, animowane tła.

## Ekran po ekranie

**Home**
- Na górze pasek: nazwa, a obok po prawej przełącznik konsoli (Online/Demo) i zębatka.
- Główny bohater to jedna karta stanu: duża nazwa gry na konsoli, pod nią linia pamięci i cztery odczyty temperatur jedno obok drugiego, bez czterech kafelków.
- Pod nią pasek kolejki: „Castle Crashers 40%” z kreskowym postępem i przyciskiem Otwórz.
- Liczniki Ready/W trakcie/Oczekuje/Błędy jako jedna linia tekstu, nie cztery karty.

**Sklep**
- Nagłówek z licznikiem gier i sortowaniem jako zwykły tekst po prawej.
- Wyszukiwanie i filtry platform w jednym rzędzie z widocznym przewijaniem.
- Karta gry: mała okładka po lewej, nazwa, platforma i rozmiar, akcja po prawej. Bez chipa „In PC queue” w każdym wierszu, tylko zielona kropka przy kolejce.

**Kolejka**
- Liczniki jako jedna linia pod tytułem.
- Każde zadanie to wiersz: nazwa, pasek postępu, stan tekstem, menu trzech kropek. Przyciski „Usuń z kolejki” schowane w menu, nie w każdym wierszu.
- Aktywny transfer jako pierwszy wiersz z większym paskiem.

**Gry**
- Lista wierszy: ikona gry bez tła, nazwa, typ i ID, folder po prawej. Bez kwadratowych chipów.
- Pasek filtrów naprawiony: pełna nazwa, przewijanie z podpowiedzią.

**Pliki**
- Nagłówek: tytuł, ścieżka, potem jeden przycisk „Dodaj” z menu (folder, upload). Odświeżanie w menu. Zębatka zostaje jedna.
- Wiersze folderów i plików bez przyciemnionych kwadratów, tylko ikona i tekst.

**Ustawienia**
- Języki jako lista z nazwą języka i kodem, zaznaczony wiersz z zieloną kreską z lewej.
- Karty tylko dla trzech grup: Język, Aplikacja, Połączenie. Nagłówki normalnymi zdaniami.

**Kreator**
- Bez trzech slajdów z ikonkami w kwadratach. Jeden ekran powitalny: logo, zdanie, co robi aplikacja jako krótka lista, przycisk. Krok języka i QR zostają.

## Kolejność wdrożenia w Dev

1. Tokeny w `theme.blood`: paleta, promienie, typografia, brak squircle na kartach.
2. Home i dolna nawigacja (Tab Pill Glide, Push Button).
3. Sklep, Kolejka, Gry, Pliki: wiersze zamiast kart, naprawa filtrów i łamania tekstu.
4. Ustawienia i kreator.
5. Zrzuty PL i EN z emulatora, `blood check --all-errors`, `blood test --engine vm`, porównanie z audytem.

## Czego nie robimy

- Nie kopiujemy kolorów ani animacji z Kinetics jeden do jednego, bierzemy tylko wzorce ruchu pasujące do pilota.
- Nie zmieniamy logiki, danych demo ani działania przycisków.
- Nie ruszamy produkcyjnej wersji `0.2.4` ani wydań na GitHubie.
