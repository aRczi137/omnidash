# Audyt wizualny OmniDash (demo 0.2.4)

Narzędzia: skill `avoid-ai-design` (funboy322, katalog 93 tells) + `superdesign` (superdesigndev).
Zakres: zrzuty ekranu z emulatora (Home, Sklep, Kolejka, Gry, Pliki, Ustawienia, kreator) i kod UI w Blood.
Tryb: tylko audyt, bez zmian w wyglądzie.

## Najważniejsze wnioski (wg katalogu avoid-ai-design)

| ID | Poziom | Co widać w OmniDash | Dlaczego to czyta się jak AI | Kierunek poprawki |
|---|---|---|---|---|
| SD2 | P1 | Tło #161616 i jeden kwasowozielony akcent na wszystkim | Klasyczny „dark + neon green” drugiego rzędu. Częściowo uzasadniony stylem Omni360, ale w demo dominuje. | Ciemny motyw zostaje, ale zieleń tylko dla stanu (online, postęp, OK). Powierzchnie i akcenty z prawdziwej palety Omni360, nie jeden neon. |
| SD4 / T5 | P1 | Nagłówki ALL CAPS z odstępami: LANGUAGE, REFRESH, CONSOLE FTP, DOWNLOAD QUEUE, NOW ON CONSOLE, TEMPERATURES; kropki środkowe w „192.168.1.50 • Omni360 0.23.9 • protocol 2” | Szablonowy „chrome”: wielkie litery i kropki zamiast hierarchii | Zdania normalną wielkością liter, bez kropek, tylko gdy niosą informację |
| T1 / T2 | P0/P1 | Inter + Space Grotesk wszędzie | Domyślna „smakowita” para AI; w Omni360 uzasadniona, więc zostaje, ale trzeba jej dać role (np. dane techniczne osobno) | Zostaw fonty, ustaw kontrast: nagłówki ekranów, dane liczbowe, opisy |
| K6 | P1 | Ikona w przyciemnionym kwadracie: każda gra, folder, temperatura, przyciski w nagłówku | Fabryczny „feature icon chip” | Ikony bez tła lub bez chipa; jeden system ikon |
| K9 / K11 | P1/P2 | Karta na wszystko, karty w kartach (temperatury w karcie Online, 4 kafle statystyk) | Pudełka zamiast hierarchii | Jeden poziom kontenera; odstęp i typografia zamiast ramek |
| A5 | P1 | Rząd 4 kafelków KPI na Home i w Kolejce | Stockowy dashboard; w Kolejce „Downloading” łamie się na „Downloadin / g” | Mniej liczb, pokazane jako jedna linia stanu lub pasek |
| A1 | P2 | Kreator 1/3 z ikonkami w kwadratach, duży nagłówek, jeden CTA | Standardowy onboarding AI | Zostawić, bo wymagany, ale uprościć listę funkcji i ikony |
| K12 | P2 | Ciągłe chipy: Keys OK, Demo, In PC queue, Xbox downloading, Queued, Ready on PC, Completed | Chipy jako dekoracja, nie stan | Zostawić tylko stany, które coś znaczą |
| C10 | P1 | Cała paleta w jednym odcieniu zieleni | Jednobarwność | Neutralne szarości + zieleń jako sygnał, drugi kolor tylko dla ostrzeżeń |

## Uwagi użyteczności (z zrzutów)

- Poziome rzędy filtrów są ucięte („USB2” w Gry, „Arcade” w Sklepie) bez wyraźnej wskazówki, że można przesuwać.
- Etykieta „Downloading” nie mieści się w kafelku w Kolejce.
- Pliki: cztery kwadratowe przyciski w nagłówku (+, wgraj, odśwież, ustawienia) mają różne znaczenie, a wyglądają tak samo.
- Kreator: lista funkcji w jednym pudełku, każda z ikoną w zielonym kwadracie; wygląda szablonowo.

## Co daje superdesign

- CLI zainstalowane (`npx @superdesign/cli@latest`, v0.14.0), ale kanwa wymaga logowania (`superdesign login`). Drafty na kanwie nie były generowane.
- Z lokalnych wskazówek: przy otwartym briefie trzeba pokazać 3 naprawdę różne kierunki, a nie 3 warianty jednego. Propozycje pod OmniDash:
  1. **Konsola w pokoju**: ciepły grafit, zieleń tylko dla stanu, duży pasek statusu zamiast siatki kart, nawiązanie do języka Xbox 360 Guide.
  2. **Panel serwisowy**: gęste, tabelaryczne odczyty temperatur i pamięci, mniej zaokrągleń, jeden akcent na stan.
  3. **Pilot w kieszeni**: jeden duży przycisk akcji na ekran, lista zamiast kart, duże cele dotyku.

## Ograniczenia

- OmniDash to Blood, nie HTML/React, więc skaner `detect.mjs` nie ma tu zastosowania. Ocena opiera się na zrzutach i katalogu tells.
- Nie testowano na prawdziwym telefonie.
