# Audyt jakości kodu HTL

Data audytu: 21.12.2026. Zakres: backend `htl-hotel-reservation` (Java 21, Spring Boot), 49 klas produkcyjnych, 3502 linie kodu produkcyjnego i 1215 linii testów.

Audyt ma dwa etapy. Etap „przed” mierzy kod w stanie z gałęzi `develop` po scaleniu funkcji. Etap „po” mierzy kod po poprawkach z gałęzi `fix/audyt-jakosci`. Oba pomiary wykonano tymi samymi narzędziami i regułami. Wyniki narzędzi są w katalogu [`docs/audyt`](audyt).

## Narzędzia i reguły

| Obszar | Narzędzie | Reguły |
|---|---|---|
| Styl i złożoność | Checkstyle 10.21 | `config/checkstyle.xml`: metoda do 25 linii, złożoność cyklomatyczna do 10, do 7 parametrów, zakaz liczb magicznych, Javadoc typów publicznych |
| Błędy i bezpieczeństwo | SpotBugs 4.8 | effort Max, próg Medium, wyjątki w `config/spotbugs-exclude.xml` (encje JPA i komponenty Spring) |
| Pokrycie testami | JaCoCo 0.8.12 | próg 80% linii dla klas logiki: serwisy, polityki, encje domenowe, powiadomienia |
| Testy | JUnit 5, MockMvc, H2 w trybie PostgreSQL | testy jednostkowe i integracyjne API z migracjami Flyway |
| Przegląd ręczny | przegląd kodu z testem potwierdzającym | współbieżność, uwierzytelnianie, obsługa błędów |
| Zależności | versions-maven-plugin | porównanie z najnowszymi wydaniami w Maven Central |

## Wyniki: przed i po

| Miara | Przed | Po |
|---|---|---|
| Testy (wszystkie zielone) | 62 | 70 |
| Naruszenia Checkstyle | 4 | 0 |
| Zgłoszenia SpotBugs | 11 | 0 |
| Pokrycie linii, cały kod | 94,9% (608/641) | 96,5% (633/656) |
| Pokrycie gałęzi, cały kod | 77,5% (110/142) | 83,1% (118/142) |
| Pokrycie linii, klasy logiki (próg 80%) | 94,0% (342/364) | 96,4% (346/359) |
| Pokrycie gałęzi, klasy logiki | 86,7% (78/90) | 93,3% (84/90) |
| Luki potwierdzone testem | 1 | 0 |
| Spring Boot | 3.4.1 (12.2024) | 3.5.16 |

## Znaleziska

| ID | Waga | Znalezisko | Dowód | Poprawka |
|---|---|---|---|---|
| A1 | Wysoka | Równoległe błędne logowania omijają blokadę po 5 próbach. Każda transakcja czyta licznik 0 i zapisuje 1, więc aktualizacje giną. Atakujący może zgadywać hasło bez limitu, wysyłając próby partiami. | `ParallelLoginIntegrationTest`: po 10 równoległych błędnych próbach licznik wynosił 1, konto pozostało odblokowane (3 z 3 przebiegów) | Logowanie czyta konto z blokadą `PESSIMISTIC_WRITE` (`UserRepository.findByEmailForUpdate`). Test przechodzi. |
| A2 | Wysoka | Kolumna `rooms.state` miała 20 znaków, a stan `WYMAGAJACY_SPRZATANIA` ma 21. Wymeldowanie i zmiana stanu pokoju kończyły się błędem 500. | Testy integracyjne recepcji w trakcie implementacji: `Value too long for column "state"` | `VARCHAR(30)` w migracji V1. Błąd wykryto przed pierwszym commitem, schemat nie był jeszcze wdrożony. |
| A3 | Średnia | Zależności z grudnia 2024: Spring Boot 3.4.1, BouncyCastle 1.79, springdoc 2.7.0. Od tego czasu wydano Spring Boot 3.4.2–3.4.13 i całą linię 3.5. | versions-maven-plugin | Spring Boot 3.5.16, BouncyCastle 1.87, springdoc 2.10.2. Migracja do Spring Boot 4.2 trafia do backlogu (zmiana wersji głównej). |
| A4 | Średnia | Konstruktor `ReservationService` miał 8 zależności (limit 7). | Checkstyle `ParameterNumber` | Publikacja zdarzeń e-mail wydzielona do `ReservationNotices`. |
| A5 | Niska | Liczba `60L` w dwóch miejscach przeliczała minuty na sekundy. | Checkstyle `MagicNumber` ×2 | `Duration.ofMinutes(...)` w `AuthService` i `JwtService`. |
| A6 | Niska | Rekordy `ApiError`, `RoomRequest`, `RoomCard` przechowywały i zwracały modyfikowalne listy. | SpotBugs `EI_EXPOSE_REP`, `EI_EXPOSE_REP2` ×10 | Kopie `List.copyOf` w konstruktorach rekordów. |
| A7 | Niska | `JwtService` rzuca wyjątek w konstruktorze przy za krótkim kluczu. Klasa nie była `final`. | SpotBugs `CT_CONSTRUCTOR_THROW` | Klasa `final`. Kontrola długości klucza zostaje: aplikacja nie startuje bez poprawnego `JWT_SECRET`. |
| A8 | Niska | Dwa równoległe zapisy tego samego numeru pokoju lub adresu e-mail kończyły się błędem 500 z naruszenia ograniczenia bazy. | Przegląd `GlobalExceptionHandler` | `DataIntegrityViolationException` daje 409 bez treści błędu bazy. |
| A9 | Niska | Wskaźnik zdrowia poczty oznaczał całą aplikację jako niedziałającą przy awarii SMTP, choć rezerwacje działają, a wiadomości czekają w kolejce. | Start kontekstu w testach | `management.health.mail.enabled: false`. |
| A10 | Średnia | Klient wchodzący do API administratora dostawał 401 zamiast 403. Odmowa dostępu przechodzi przez `/error`, gdzie filtr JWT już nie działa, więc żądanie wyglądało na niezalogowane. Frontend wylogowałby wtedy użytkownika zamiast pokazać brak uprawnień. Testy MockMvc tego nie wykrywały. | Ręczne uruchomienie aplikacji i scenariusz przez HTTP. `HttpRoleIsolationTest` na prawdziwym serwerze: bez poprawki 401, z poprawką 403 | Reguła `permitAll` dla `/error` w `SecurityConfig`. |
| C1 | Fałszywe zgłoszenie | Checkstyle zgłasza publiczny konstruktor klasy startowej `HtlApplication`. Spring musi utworzyć z niej bean. | Checkstyle `HideUtilityClassConstructor` | Wyjątek w `config/checkstyle-suppressions.xml` z uzasadnieniem. |

## Weryfikacja testu współbieżności TC-05

Test `tc05ConcurrentRequestsForSameRoomCreateOnlyOneReservation` wysyła dwa równoległe żądania rezerwacji tego samego pokoju i terminu. Oczekuje odpowiedzi 201 i 409.

Aby sprawdzić, czy test wykrywa błąd, blokadę wiersza pokoju usunięto na czas próby (`findByIdForUpdate` zastąpione `findById`). W 3 z 3 przebiegów oba żądania dostały 201 i powstały dwie rezerwacje tego samego pokoju. Po przywróceniu blokady test przechodzi. Test sprawdza więc to, co ma sprawdzać.

## Ryzyka zaakceptowane i backlog

| ID | Ryzyko | Decyzja |
|---|---|---|
| R1 | Kolejka e-mail działa w pamięci. Restart aplikacji gubi wiadomości czekające na ponowienie. | Backlog: tabela outbox w bazie. |
| R2 | Kod 423 dla zablokowanego konta ujawnia, że konto istnieje. | Akceptowane: wymaga tego TC-02. |
| R3 | Swagger UI jest publiczny. | Przed HTL-42 wyłączyć `springdoc` na PROD. |
| R4 | Testy działają na H2 w trybie PostgreSQL, nie na PostgreSQL 16. Środowisko audytu nie miało Dockera. | Backlog: Testcontainers z PostgreSQL 16 w potoku CI. |
| R5 | Brak automatycznego skanu CVE w potoku. | Dependabot włączony w repozytorium. Backlog: OWASP Dependency-Check z kluczem NVD. |
| R6 | Spring Boot 4.2 jest dostępny. | Backlog: osobne zadanie migracji. |

## Jak powtórzyć pomiar

```bash
mvn -B clean verify
```

Polecenie uruchamia testy, sprawdza próg JaCoCo, Checkstyle i SpotBugs. Każde naruszenie zatrzymuje budowanie. To samo polecenie wykonuje potok `.github/workflows/ci-cd.yml`.
