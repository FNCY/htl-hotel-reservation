# HTL: System rezerwacji hotelu

Aplikacja webowa do rezerwacji pokoi hotelowych online i cyfrowej obsługi recepcji. Wersja MVP (v1.0.0) obejmuje historyjki US01–US12 z projektu HTL w Jira.

Stan repozytorium (21.12.2026): backend REST API z testami, potok CI i audyt jakości ([`docs/AUDYT.md`](docs/AUDYT.md)). Frontend (SPA) nie jest częścią tego repozytorium. Zadania wdrożenia na serwery QA i PROD są przygotowane w potoku i wyłączone do czasu konfiguracji serwerów (HTL-42).

## 1. Przeznaczenie

| Rola | Co robi w systemie |
| --- | --- |
| Klient | Wyszukuje wolne pokoje, zakłada konto, rezerwuje pokój, anuluje rezerwację do 48 h przed zameldowaniem |
| Recepcjonista | Melduje i wymeldowuje gości, przyjmuje płatność na miejscu, zmienia stany pokoi i rezerwacje |
| Administrator | Zarządza pokojami, cenami bazowymi i kontami personelu |

Poza zakresem MVP: płatności online, raporty obłożenia, powiadomienia SMS, aplikacje mobilne.

## 2. Architektura

```
Przeglądarka → SPA → Nginx (HTTPS, TLS 1.3) → API Spring Boot → PostgreSQL 16
                                                   └→ SMTP (MailHog na DEV)
```

Backend dzieli się na pakiety według kontekstów:

| Pakiet | Kontekst | Główne klasy |
| --- | --- | --- |
| `pl.htl.accounts` | Konta i role (US01, US02, US04) | `UserAccount`, `PasswordPolicy`, `AuthService`, `StaffService`, `AdminBootstrap` |
| `pl.htl.security` | Uwierzytelnianie | `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig` |
| `pl.htl.offer` | Oferta pokoi (US03, US05, US06) | `Room`, `RoomService`, `RoomRepository`, `RoomController` |
| `pl.htl.reservations` | Rezerwacje (US07, US11) | `Reservation`, `DateRange`, `CancellationPolicy`, `ReservationService` |
| `pl.htl.reception` | Recepcja (US09, US10, US12) | `ReceptionService`, `ReceptionController` |
| `pl.htl.notifications` | Powiadomienia e-mail (US08) | `MailQueue`, `ReservationMailListener` |
| `pl.htl.common` | Wspólne | `GlobalExceptionHandler`, `DomainException`, `HtlProperties`, `ClockConfig` |

Reguły spójności:

- Dwie aktywne rezerwacje tego samego pokoju nie mogą mieć wspólnej nocy. Zapis rezerwacji blokuje wiersz pokoju (`SELECT ... FOR UPDATE`), więc równoległe żądania wykonują się kolejno, a drugie dostaje 409.
- Logowanie blokuje wiersz konta, więc równoległe błędne próby nie omijają limitu 5 prób.
- Wiadomość e-mail powstaje po zatwierdzeniu transakcji. Wycofana rezerwacja nie wysyła wiadomości.

## 3. Technologie

| Obszar | Narzędzie |
| --- | --- |
| Język, framework | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA |
| Baza danych | PostgreSQL 16, migracje Flyway w `src/main/resources/db/migration` |
| Bezpieczeństwo | Argon2id (hasła), JWT ważny 60 min, blokada konta po 5 błędnych logowaniach na 15 min |
| Testy | JUnit 5, Mockito, Spring Boot Test, MockMvc, H2 w trybie PostgreSQL |
| Jakość | Checkstyle, SpotBugs, JaCoCo, Dependabot |
| Uruchomienie | Docker, Docker Compose |
| CI/CD | GitHub Actions (`.github/workflows/ci-cd.yml`) |
| Monitoring | Spring Boot Actuator i Micrometer (`/actuator/health`, `/actuator/prometheus`); na PROD planowane Prometheus, Grafana i Uptime Kuma (HTL-43) |
| Poczta na DEV i QA | MailHog |

## 4. Wymagania środowiskowe

- JDK 21
- Maven 3.9 lub nowszy
- Docker i Docker Compose
- Git

Zmienne środowiskowe (nigdy w kodzie ani w repozytorium):

| Zmienna | Znaczenie |
| --- | --- |
| `DB_URL` | Adres bazy, np. `jdbc:postgresql://localhost:5432/htl` |
| `DB_USER` | Użytkownik bazy |
| `DB_PASSWORD` | Hasło bazy |
| `JWT_SECRET` | Klucz podpisu tokenów JWT, co najmniej 32 znaki; bez niego aplikacja nie startuje |
| `SMTP_HOST`, `SMTP_PORT` | Serwer poczty; na DEV `localhost` i `1025` (MailHog) |
| `APP_TIMEZONE` | Strefa czasowa reguł biznesowych, `Europe/Warsaw` |
| `HTL_ADMIN_EMAIL`, `HTL_ADMIN_PASSWORD` | Pierwsze konto administratora, tworzone tylko gdy w bazie nie ma administratora |

Wzór znajduje się w pliku `.env.example`. Plik `.env` jest w `.gitignore`.

## 5. Instalacja i uruchomienie

Pełny stos w kontenerach (API, PostgreSQL, MailHog):

```bash
git clone https://github.com/FNCY/htl-hotel-reservation.git
cd htl-hotel-reservation
cp .env.example .env          # uzupełnij wartości
docker compose up --build
```

Uruchomienie API z IDE lub Mavena, z bazą i pocztą w kontenerach:

```bash
docker compose up -d db mailhog
export $(grep -v '^#' .env | xargs)
export DB_URL=jdbc:postgresql://localhost:5432/htl SMTP_HOST=localhost
mvn spring-boot:run
```

Po starcie:

- API: `http://localhost:8080/api`
- Dokumentacja API (OpenAPI): `http://localhost:8080/swagger-ui.html`
- Stan aplikacji: `http://localhost:8080/actuator/health`
- Skrzynka MailHog: `http://localhost:8025`

Główne endpointy:

| Metoda i ścieżka | Rola | Historyjka |
| --- | --- | --- |
| `POST /api/auth/register`, `POST /api/auth/login` | publiczne | US01, US02 |
| `GET /api/rooms?checkIn&checkOut&guests`, `GET /api/rooms/{id}` | publiczne | US05, US06 |
| `POST /api/reservations`, `GET /api/reservations`, `POST /api/reservations/{id}/cancel` | KLIENT | US07, US11 |
| `POST /api/reception/reservations/{id}/check-in`, `.../check-out` | RECEPCJONISTA | US09 |
| `PUT /api/reception/rooms/{id}/state` | RECEPCJONISTA | US10 |
| `PUT /api/reception/reservations/{id}`, `GET .../history` | RECEPCJONISTA | US12 |
| `POST/PUT/DELETE /api/admin/rooms`, `POST /api/admin/staff` | ADMINISTRATOR | US03, US04 |

## 6. Testy

```bash
mvn test                      # testy jednostkowe i integracyjne
mvn verify                    # testy, próg JaCoCo, Checkstyle, SpotBugs
```

Raport pokrycia: `target/site/jacoco/index.html`. Próg: 80% linii klas logiki; niższe pokrycie przerywa build.

Testy integracyjne uruchamiają pełny kontekst Spring z migracjami Flyway na bazie H2 w trybie zgodności z PostgreSQL. Reguły czasowe (próg 48 h, blokada konta, ważność tokenu) używają zegara `java.time.Clock` ustawianego w teście, więc wynik nie zależy od strefy czasowej maszyny.

Mapowanie na plan testów:

| Przypadek | Test |
| --- | --- |
| TC-01, TC-02, TC-03, izolacja ról (HTTP 403) | `AuthIntegrationTest`, `ParallelLoginIntegrationTest` |
| TC-04, TC-05, TC-06, TC-08 | `ReservationIntegrationTest` |
| TC-07 | `ReceptionIntegrationTest` |
| TC-09 | `CancellationPolicyTest` |

Testy wydajności NF02 (JMeter) i testy E2E (Selenium) wymagają środowiska QA i nie są częścią tego repozytorium.

## 7. Proces CI/CD

| Zadanie potoku | Co robi | Zatrzymuje potok, gdy |
| --- | --- | --- |
| `build-test-quality` | `mvn -B verify` na Java 21: kompilacja, testy, JaCoCo, Checkstyle, SpotBugs; raporty jako artefakt | Błąd kompilacji, nieudany test, pokrycie poniżej 80%, naruszenie Checkstyle, zgłoszenie SpotBugs |
| `docker-image` | Budowa obrazu `htl-api` z `Dockerfile` | Błąd budowy obrazu |
| `deploy-qa` | Wdrożenie po zmianie na `develop` | Wyłączone do czasu konfiguracji serwera QA |
| `deploy-prod` | Wdrożenie po zmianie na `main`, środowisko `production` z zatwierdzeniem PO | Wyłączone do czasu konfiguracji serwera PROD |

Zadania wdrożeniowe mają `needs: docker-image`, a ono `needs: build-test-quality`: bez zielonych testów i bramki jakości wdrożenie nie startuje. Wdrożenia włącza zmienna repozytorium `DEPLOY_ENABLED=true` po dodaniu sekretów środowisk `qa` i `production`.

Model gałęzi: `main` (PROD), `develop` (integracja), `feature/HTL-XX-opis`, `fix/...`, `hotfix/HTL-XX`. Gałęzie `main` i `develop` przyjmują zmiany przez Pull Request z review drugiej osoby.

Dependabot co tydzień sprawdza zależności Maven i akcje GitHub.

## 8. Standardy jakości

- Commit w formacie Conventional Commits z kluczem Jira: `feat(HTL-27): rejestracja klienta`.
- Pull Request zawiera link do zgłoszenia w Jira, opis zakresu i wynik testów; scalenie po review drugiej osoby.
- Checkstyle bez naruszeń, złożoność cyklomatyczna metody do 10, metoda do 25 linii, do 7 parametrów.
- Pokrycie logiki biznesowej co najmniej 80%.
- Brak haseł, kluczy i danych osobowych w kodzie i logach.
- Kwoty jako `BigDecimal`, daty i godziny ze strefą `Europe/Warsaw`.
- Każda zmiana API aktualizuje kontrakt OpenAPI, każda zmiana schematu ma migrację Flyway.

## 9. Znane ograniczenia

- Kolejka e-mail działa w pamięci: restart aplikacji gubi wiadomości czekające na ponowienie (backlog: tabela outbox).
- Testy integracyjne działają na H2, nie na PostgreSQL 16 (backlog: Testcontainers).
- Brak płatności online, raportów i powiadomień SMS (poza MVP, historyjki US13–US15).
- Brak pola uwag specjalnych dla recepcji (US16, następna wersja).
- Pierwsze wydanie v1.0.0 nie ma wcześniejszej wersji do rollbacku; plan awaryjny to odtworzenie bazy z kopii i obsługa telefoniczna.

Pełna lista ryzyk z audytu: [`docs/AUDYT.md`](docs/AUDYT.md).

## 10. Zespół

| Osoba | Rola |
| --- | --- |
| Radosław Snarski | Product Owner, backend, baza danych, DevOps |
| Patryk Stańczuk | Scrum Master, analiza, frontend, testy |

Zadania i harmonogram: Jira, projekt HTL (stanczuq.atlassian.net).

Kod backendu powstał przy wsparciu asystenta AI (Claude); commity z jego udziałem mają stopkę `Co-authored-by`.
