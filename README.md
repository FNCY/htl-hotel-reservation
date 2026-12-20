# HTL: System rezerwacji hotelu

Aplikacja webowa do rezerwacji pokoi hotelowych online i cyfrowej obsługi recepcji. Wersja MVP (v1.0.0) obejmuje historyjki US01–US12 z projektu HTL w Jira.

Stan repozytorium (20.12.2026): dokumentacja techniczna projektu. Kod aplikacji trafi tu zgodnie z przepływem opisanym w sekcji 7; polecenia z sekcji 5 i 6 dotyczą docelowej struktury projektu.

## 1. Przeznaczenie

| Rola | Co robi w systemie |
| --- | --- |
| Klient | Wyszukuje wolne pokoje, zakłada konto, rezerwuje pokój, anuluje rezerwację do 48 h przed zameldowaniem |
| Recepcjonista | Melduje i wymeldowuje gości, przyjmuje płatność na miejscu, zmienia statusy pokoi i rezerwacje |
| Administrator | Zarządza pokojami, cenami bazowymi i kontami personelu |

Poza zakresem MVP: płatności online, raporty obłożenia, powiadomienia SMS, aplikacje mobilne.

## 2. Architektura

```
Przeglądarka → SPA → Nginx (HTTPS, TLS 1.3) → API Spring Boot → PostgreSQL 16
```

Backend dzieli się na 4 konteksty (pakiety):

| Pakiet | Kontekst | Główne klasy |
| --- | --- | --- |
| `pl.htl.accounts` | Konta i role | `UserAccount`, `AuthController`, `AuthService`, `Argon2PasswordService`, `PasswordPolicy` |
| `pl.htl.offer` | Oferta pokoi | `Room`, `Money`, `RoomController`, `AvailabilityService` |
| `pl.htl.reservations` | Rezerwacje | `Reservation`, `DateRange`, `ReservationService`, `NotificationService` |
| `pl.htl.stay` | Pobyt i recepcja | `Stay`, `ReceptionController`, `CheckInService` |

Wspólne elementy: `GlobalExceptionHandler` (mapowanie wyjątków domenowych na kody HTTP 400, 401, 403, 409), konfiguracja Spring Security (JWT, role KLIENT, RECEPCJONISTA, ADMINISTRATOR).

Reguła spójności: dwa aktywne okresy `DateRange` tego samego pokoju nie mogą się nakładać. Zapis rezerwacji wykonuje się w transakcji z blokadą `SELECT ... FOR UPDATE`.

## 3. Technologie

| Obszar | Narzędzie |
| --- | --- |
| Język, framework | Java 21, Spring Boot 3, Spring Security, Spring Data JPA |
| Baza danych | PostgreSQL 16, migracje Flyway w `src/main/resources/db/migration` |
| Bezpieczeństwo | Argon2id (hasła), JWT ważny 60 min, blokada konta po 5 błędnych logowaniach na 15 min |
| Testy | JUnit 5, Mockito, Spring Boot Test, Selenium WebDriver 4, JMeter |
| Jakość | Checkstyle, SpotBugs, JaCoCo, OWASP Dependency-Check, Dependabot |
| Uruchomienie | Docker, Docker Compose, Nginx |
| CI/CD | GitHub Actions (`.github/workflows/ci-cd.yml`) |
| Monitoring | Spring Boot Actuator, Micrometer, Prometheus, Grafana, Alertmanager, Loki |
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
| `JWT_SECRET` | Klucz podpisu tokenów JWT, co najmniej 32 znaki |
| `SMTP_HOST`, `SMTP_PORT` | Serwer poczty; na DEV `localhost` i `1025` (MailHog) |
| `APP_TIMEZONE` | Strefa czasowa reguł biznesowych, `Europe/Warsaw` |

Wzór znajduje się w pliku `.env.example`. Plik `.env` jest w `.gitignore`.

## 5. Instalacja i uruchomienie

```bash
git clone https://github.com/FNCY/htl-hotel-reservation.git
cd htl-hotel-reservation
cp .env.example .env          # uzupełnij wartości
docker compose up -d db mailhog
mvn spring-boot:run
```

Po starcie:

- API: `http://localhost:8080/api`
- Dokumentacja API (OpenAPI): `http://localhost:8080/swagger-ui.html`
- Stan aplikacji: `http://localhost:8080/actuator/health`
- Skrzynka MailHog: `http://localhost:8025`

Pełny stos w kontenerach (API, baza, MailHog, frontend):

```bash
docker compose up -d
```

## 6. Testy

```bash
mvn test                      # testy jednostkowe
mvn verify                    # jednostkowe, integracyjne, JaCoCo, Checkstyle, SpotBugs
mvn verify -Pe2e -Dbase.url=https://qa.htl.example   # Selenium na wskazanym środowisku
```

Raport pokrycia: `target/site/jacoco/index.html`. Próg: 80% logiki biznesowej; niższe pokrycie przerywa build.

Testy integracyjne uruchamiają PostgreSQL 16 w kontenerze. Testy reguł czasowych (np. próg 48 h przy anulowaniu) używają `java.time.Clock` ustawionego w teście, więc wynik nie zależy od strefy czasowej maszyny.

## 7. Proces CI/CD

| Etap | Co robi | Zatrzymuje potok, gdy |
| --- | --- | --- |
| Build | `mvn -B package` na Java 21 | Błąd kompilacji |
| Testy | JUnit 5, Spring Boot Test, JaCoCo | Test nieudany, pokrycie poniżej 80% |
| Bramka jakości | Checkstyle, SpotBugs, OWASP Dependency-Check | Naruszenie standardu, błąd wysokiej wagi, podatność CVSS 7 lub wyżej |
| Code review | Ochrona gałęzi: 1 zatwierdzenie | Brak zatwierdzenia |
| Artefakt | Obraz Docker `htl-api:X.Y.Z` | Błąd budowy obrazu |
| DEV | Automatycznie po merge do `develop` | Nieudany test dymny |
| QA | Automatycznie po tagu `release-X.Y.Z`, testy Selenium | Nieudany test Selenium |
| PROD | Tag `vX.Y.Z` i ręczne zatwierdzenie | Brak zgody PO |

Joby wdrożeniowe mają `needs: build-test-quality`: bez zielonych testów i bramki jakości wdrożenie nie startuje.

Model gałęzi: `main` (PROD), `develop` (integracja, DEV), `feature/HTL-XX-opis`, `release/X.Y.Z` (QA), `hotfix/HTL-XX`. Gałęzie `main` i `develop` przyjmują zmiany tylko przez Pull Request.

## 8. Standardy jakości

- Commit w formacie Conventional Commits z kluczem Jira: `feat(HTL-27): dodaj rejestracje uzytkownika`.
- Pull Request zawiera link do zgłoszenia w Jira, opis zakresu i wynik testów; scalenie po review drugiej osoby.
- Checkstyle bez naruszeń, złożoność cyklomatyczna metody do 10, metoda do 25 linii.
- Pokrycie logiki biznesowej co najmniej 80%.
- Brak haseł, kluczy i danych osobowych w kodzie i logach.
- Kwoty jako `BigDecimal`, daty i godziny ze strefą `Europe/Warsaw`.
- Każda zmiana API aktualizuje kontrakt OpenAPI, każda zmiana schematu ma migrację Flyway.

## 9. Znane ograniczenia

- Brak płatności online, raportów i powiadomień SMS (poza MVP, historyjki US13–US15).
- Brak pola uwag specjalnych dla recepcji (US16, następna wersja).
- Pierwsze wydanie v1.0.0 nie ma wcześniejszej wersji do rollbacku; plan awaryjny to odtworzenie bazy z kopii i obsługa telefoniczna.

## 10. Zespół

| Osoba | Rola |
| --- | --- |
| Radosław Snarski | Product Owner, backend, baza danych, DevOps |
| Patryk Stańczuk | Scrum Master, analiza, frontend, testy |

Zadania i harmonogram: Jira, projekt HTL (stanczuq.atlassian.net).
