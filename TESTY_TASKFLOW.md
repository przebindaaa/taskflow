
# Dokumentacja testów aplikacji taskflow

**Data aktualizacji:** 14.12.2026

**Projekt:** TaskFlow to aplikacja webowa wspierająca
zarządzanie zadaniami w zespole projektowym

**Rodzaj dokumentu:** Raport testów funkcjonalnych,automatycznych i
bezpieczeństwa

## 1. Cel testowania
Celem testowania aplikacji było sprawdzenie
poprawności działania podstawowych funkcjonalności
systemu, trwałości danych, mechanizmów
uwierzytelniania i autoryzacji.

Weryfikacji poddano w szczególności:

- zarządzanie projektami
- zarządzanie zadaniami
- tablicę Kanban
- przypisywanie zadań do projektów i użytkowników
- zarządzanie członkami zespołów projektowych
- logowanie i wylogowanie
- ograniczanie dostępu do danych
- uprawnienia administratora
- role projektowe OWNER i MEMBER
- ochronę operacji przed żądaniami bez tokenu CSRF

Zastosowano testowanie ręczne i automatyczne.

## 2. Środowisko testowe

### 2.1. Backend

- Java 17
- Spring Boot 4.1.1
- Spring MVC
- Spring Security
- Spring Data JPA
- Maven

### 2.2. Frontend

- HTML
- CSS
- JavaScript
- Fetch API

### 2.3. Baza danych

- PostgreSQL
- JPA/Hibernate

### 2.4. Narzędzia testowe

- IntelliJ IDEA
- JUnit 5
- Mockito
- MockMvc
- Spring Security Test
- Maven Surefire
- Firefox
- pgAdmin

### 2.5. Środowisko uruchomieniowe

Aplikacja była testowana lokalnie.

Adres aplikacji:

http://localhost:8080/

Działanie aplikacji sprawdzano z wykorzystaniem
danych testowych przechowywanych w PostgreSQL.

Testy jednostkowe oraz testy warstwy HTTP
z atrapami zależności nie wymagały modyfikowania
rzeczywistych rekordów w bazie.


## 3. Rodzaje przeprowadzonych testów

### 3.1. Testy funkcjonalne

Testy funkcjonalne wykonywano ręcznie,
korzystając z interfejsu przeglądarkowego TaskFlow.

Sprawdzano zgodność zachowania aplikacji
z założonymi funkcjonalnościami.

### 3.2. Testy trwałości danych

Weryfikowano, czy zmiany wprowadzone
w aplikacji pozostają zapisane po:

- odświeżeniu strony
- ponownym uruchomieniu aplikacji
- ponownym pobraniu danych

### 3.3. Testy bezpieczeństwa

Testowano kontrolę dostępu na poziomie
interfejsu użytkownika oraz backendu.

Sprawdzano role:

- ADMIN - administrator aplikacji;
- OWNER - właściciel projektu;
- MEMBER - członek projektu.

ADMIN i OWNER oznaczają niezależne uprawnienia.
Administrator nie uzyskuje automatycznie
uprawnień właściciela każdego projektu.

### 3.4. Testy automatyczne

Wykorzystano JUnit, Mockito i MockMvc.

Testy obejmowały:

- logikę sprawdzania uprawnień administratora
- tworzenie odpowiedzi zawierających role
- odpowiedzi JSON endpointu uprawnień
- kontrolę dostępu do wybranych endpointów
- ograniczenia operacji na członkach zespołu
- sprawdzenie uruchamiania kontekstu aplikacji


## 4. Ręczne testy funkcjonalne

| test                              | Oczekiwany rezultat                | Wynik     |
|-----------------------------------|------------------------------------|-----------|
| Utworzenie projektu               | Projekt pojawia się na liście      | Pozytywny |
| Edycja projektu                   | Zmiany zostają zapisane            | Pozytywny |
| Usunięcie projektu z powiązaniami | Operacja zostaje zablokowana       | Pozytywny |
| Utworzenie zadania                | Zadanie pojawia się w Kanban       | Pozytywny |
| Edycja zadania                    | Nowe dane są widoczne              | Pozytywny |
| Zmiana statusu zadania            | Zadanie zmienia kolumnę            | Pozytywny |
| Usunięcie zadania                 | Zadanie znika z systemu            | Pozytywny |
| Filtrowanie po projekcie          | Widoczne są właściwe zadania       | Pozytywny |
| Przypisanie zadania               | Zadanie otrzymuje wykonawcę        | Pozytywny |
| Dodanie użytkownika przez ADMIN   | Użytkownik pojawia się na liście   | Pozytywny |
| Edycja użytkownika przez ADMIN    | Dane zostają zaktualizowane        | Pozytywny |
| Usunięcie użytkownika testowego   | Użytkownik zostaje usunięty        | Pozytywny |
| Dodanie członka do projektu       | Członek pojawia się w zespole      | Pozytywny |
| Logowanie                         | Użytkownik uzyskuje dostęp         | Pozytywny |
| Wylogowanie                       | Sesja zostaje zakończona           | Pozytywny |
| Odświeżenie strony                | Zapisane dane pozostają dostępne   | Pozytywny |

Testy wykonywano na lokalnej wersji aplikacji.


## 5. Ręczne testy bezpieczeństwa

### 5.1. Dostęp do cudzego projektu

**Identyfikator:** SEC-01

**Warunek:** użytkownik nie należy do projektu.

**Operacja:** próba odczytania zespołu
cudzego projektu przez API.

**Oczekiwany status:** HTTP 403.

**Uzyskany status:** HTTP 403.

**Wynik:** pozytywny.

### 5.2. Utworzenie zadania w cudzym projekcie

**Identyfikator:** SEC-02

**Warunek:** użytkownik nie należy do projektu.

**Operacja:** próba przesłania żądania POST
tworzącego zadanie w cudzym projekcie.

**Oczekiwany status:** HTTP 403.

**Uzyskany status:** HTTP 403.

**Wynik:** pozytywny.

### 5.3. Odczyt użytkowników bez ADMIN

**Identyfikator:** SEC-03

**Warunek:** użytkownik jest zalogowany,
ale nie posiada uprawnienia ADMIN.

**Operacja:** GET /api/users.

**Oczekiwany status:** HTTP 200.

**Uzyskany status:** HTTP 200.

**Wynik:** pozytywny.

### 5.4. Usuwanie użytkownika bez ADMIN

**Identyfikator:** SEC-04

**Warunek:** użytkownik nie posiada
uprawnienia ADMIN.

**Operacja:** DELETE /api/users/999999999.

**Oczekiwany status:** HTTP 403.

**Uzyskany status:** HTTP 403.

**Wynik:** pozytywny.

### 5.5. Edycja projektu przez MEMBER

**Identyfikator:** SEC-05

**Warunek:** użytkownik należy do projektu
z rolą MEMBER.

**Operacja:** próba aktualizacji projektu
przez HTTP PUT.

**Oczekiwany status:** HTTP 403.

**Uzyskany status:** HTTP 403.

**Wynik:** pozytywny.

### 5.6. Zarządzanie zespołem przez MEMBER

**Identyfikator:** SEC-06

**Warunek:** użytkownik ma rolę MEMBER.

**Operacja:** próba zmiany roli członka
zespołu przez API.

**Oczekiwany status:** HTTP 403.

**Uzyskany status:** HTTP 403.

**Wynik:** pozytywny.


## 6. Testy interfejsu zależnego od uprawnień

### 6.1. Administrator

Dla administratora sprawdzono:

- widoczność funkcji dodawania użytkownika
- widoczność funkcji edycji użytkownika
- widoczność funkcji usuwania użytkownika
- prawidłowe wyświetlenie statusu administratora

Wynik: pozytywny.

### 6.2. Użytkownik bez ADMIN

Dla użytkownika bez ADMIN sprawdzono:

- ukrycie przycisku dodawania użytkownika
- ukrycie przycisków edycji użytkowników
- ukrycie przycisków usuwania użytkowników
- zachowanie dostępu do listy użytkowników
- zachowanie uprawnień OWNER w projektach

Wynik: pozytywny.

### 6.3. Członek projektu MEMBER

Dla konta MEMBER sprawdzono:

- dostęp do przypisanego projektu
- brak przycisku edycji projektu
- brak przycisku usuwania projektu
- dostęp do podglądu zespołu
- brak funkcji zarządzania członkami
- możliwość tworzenia zadań
- poprawność wyświetlania tablicy Kanban

Wynik: pozytywny.

Ukrywanie przycisków nie stanowi samodzielnego
mechanizmu bezpieczeństwa.

Kontrolę dostępu realizuje również backend.


## 7. Testy automatyczne

### 7.1. AdminAccessServiceTest

Testy jednostkowe sprawdzają odrzucanie:

- braku uwierzytelnienia
- anonimowego użytkownika
- nieuwierzytelnionego konta
- pustego kontekstu bezpieczeństwa

### 7.2. CurrentPermissionsControllerTest

Testy weryfikują logikę odpowiedzi kontrolera
dla następujących przypadków:

- OWNER posiada uprawnienia projektowe
- MEMBER nie posiada uprawnień OWNER
- ADMIN może zarządzać użytkownikami
- zwykły użytkownik nie jest administratorem
- użytkownik może mieć różne role
  w różnych projektach
- użytkownik bez projektów otrzymuje pustą listę

### 7.3. CurrentPermissionsHttpTest

Testy MockMvc sprawdzają odpowiedzi HTTP
i JSON dla:

- właściciela projektu
- członka projektu
- administratora
- użytkownika bez przypisanych projektów

Testy te nie obejmują pełnego łańcucha
autoryzacji Spring Security.

### 7.4. SecurityHttpTest

Testy Spring Security sprawdzają:

- przekierowanie niezalogowanego użytkownika
- dostęp zalogowanego użytkownika
  do endpointu uprawnień
- odmowę usunięcia użytkownika bez ADMIN
- odmowę dodania użytkownika bez ADMIN

### 7.5. ProjectMembersSecurityTest

Przygotowano dziewięć testów dotyczących:

1. Odczytu zespołu przez OWNER.
2. Odczytu zespołu przez MEMBER.
3. Blokady odczytu przez osobę spoza projektu.
4. Blokady dodawania członków przez MEMBER.
5. Blokady zmiany roli przez MEMBER.
6. Zezwolenia OWNER na przejście kontroli dodawania.
7. Zezwolenia OWNER na zmianę roli innej osoby.
8. Blokady usunięcia samego siebie przez OWNER.
9. Blokady żądania POST bez tokenu CSRF.

Wykorzystano testowy kontroler pomocniczy
aktywowany wyłącznie w profilu
"taskflow-security-probe".

Testy weryfikują działanie filtrów bezpieczeństwa,
nie zapis członków zespołu w PostgreSQL.

### 7.6. Pozostałe klasy testowe

W projekcie występują również:

- LoginAccountServiceTest
- TaskflowApplicationTests

Testy LoginAccountService obejmują między innymi:

- tworzenie konta z hasłem zapisanym w postaci skrótu;
- odmowę utworzenia zduplikowanego konta;
- odrzucanie zbyt krótkiego hasła.

TaskflowApplicationTests sprawdza,
czy kontekst aplikacji może się uruchomić.


## 8. Uruchamianie testów

### 8.1. Testy wybranej klasy

Przykład:

    .\mvnw.cmd "-Dtest=ProjectMembersSecurityTest" test

### 8.2. Wszystkie testy

    .\mvnw.cmd test

### 8.3. Czysta kompilacja i testy

    .\mvnw.cmd clean test

### 8.4. Kryterium zaliczenia

Wynik uznaje się za pozytywny, jeżeli Maven
wyświetli:

    BUILD SUCCESS

oraz nie zgłosi niepowodzeń testów.

### 8.5. Wynik ostatniej weryfikacji

Data: 14.12.2026

Polecenie:

    .\mvnw.cmd clean test

Rezultat:

    BUILD SUCCESS

Osobno potwierdzono poprawne wykonanie
dziewięciu testów ProjectMembersSecurityTest.

Nie zapisano tutaj łącznej liczby testów,
ponieważ należy ją odczytać z końcowego raportu
aktualnego uruchomienia Maven Surefire.


## 9. Ograniczenia testów

Przeprowadzone testy potwierdzają działanie
wybranych scenariuszy, ale nie oznaczają
pełnego pokrycia całej aplikacji.

Do ograniczeń należą:

- nie wszystkie endpointy mają testy automatyczne
- część testów wykorzystuje atrapy Mockito
- testy MockMvc nie zawsze uruchamiają
  pełny kontekst aplikacji
- testy autoryzacji zespołów nie wykonują
  rzeczywistych operacji na bazie danych
- nie wykonano jeszcze pomiarów wydajności
- nie przeprowadzono formalnej analizy
  pokrycia kodu testami
- konieczne są dalsze testy błędnych danych,
  wyjątków i przypadków brzegowych


## 10. Wnioski

Przeprowadzone testy ręczne potwierdziły
poprawność działania podstawowych
funkcjonalności aplikacji TaskFlow.
Sprawdzono zarządzanie projektami,
zadaniami i użytkownikami, obsługę ról
projektowych, trwałość danych i wybrane
mechanizmy bezpieczeństwa.
Testy automatyczne pozwoliły dodatkowo
zweryfikować logikę uprawnień,
strukturę odpowiedzi API i działanie
wybranych reguł Spring Security.
W końcowej weryfikacji polecenie
Maven clean test zakończyło się pomyślnie.
Uzyskane rezultaty wskazują na to, że
przetestowane funkcjonalności działają
zgodnie z wymaganiami.
Zakres testowania powinien
być nadal rozszerzany o kolejne scenariusze
integracyjne i przypadki brzegowe.

## 11. Testy przypisywania wykonawców

### 11.1. Cel testowania

Celem testów było sprawdzenie, czy zadania mogą
być przypisywane wyłącznie użytkownikom
należącym do zespołu właściwego projektu.

### 11.2. Zakres

Przygotowałam osiem testów automatycznych
w klasie TaskAssigneeServiceTest.

Sprawdziłam:

- utworzenie zadania bez wykonawcy
- przypisanie członka projektu
- odrzucenie nieistniejącego użytkownika
- odrzucenie użytkownika spoza zespołu
- zmianę wykonawcy na innego członka zespołu
- usunięcie przypisania
- blokadę zmiany wykonawcy na osobę spoza zespołu
- blokadę utworzenia zadania bez dostępu do projektu

### 11.3. Wyniki

Liczba wykonanych testów: 8

Wynik: pozytywny.

Testy wykonano przy użyciu JUnit i Mockito.
Nie modyfikowano rzeczywistej bazy PostgreSQL.

## 12. Testy statusów zadań Kanban

### 12.1. Cel testowania

Celem testów było sprawdzenie poprawności
zmiany statusu zadania oraz kontroli dostępu
do tej operacji.

### 12.2. Zakres

Przygotowałam dziesięć testów automatycznych
w klasie TaskStatusServiceTest.

Sprawdzono:

- ustawienie statusu todo
- ustawienie statusu progress
- ustawienie statusu done
- odrzucenie niepoprawnego statusu
- odrzucenie wartości null
- odrzucenie niepoprawnej wielkości liter
- obsługę nieistniejącego zadania
- blokadę zmiany bez dostępu do projektu
- blokadę zmiany przez niezalogowanego użytkownika
- blokadę zmiany zadania bez projektu

### 12.3. Wyniki

Liczba testów: 10

Wynik: pozytywny

Wykorzystano JUnit i Mockito.

Testy potwierdziły, że TaskService
dopuszcza wyłącznie trzy statusy:
todo, progress oraz done.

W przypadku nieprawidłowych danych
lub braku uprawnień zapis nie jest wywoływany.

Testy nie modyfikują bazy PostgreSQL.

## 13. Testy usuwania zadań

### 13.1. Cel testowania

Celem testów było sprawdzenie, czy aplikacja
TaskFlow prawidłowo realizuje operację
usuwania zadań, zachowując kontrolę
dostępu do projektów.

### 13.2. Zakres

Przygotowano osiem testów automatycznych
w klasie TaskDeletionServiceTest.

Sprawdzono:

- poprawne usunięcie zadania przez uprawnionego użytkownika
- obsługę próby usunięcia nieistniejącego zadania
- odmowę usunięcia zadania bez uprawnień do projektu
- odmowę usunięcia zadania przez niezalogowaną osobę
- odmowę usunięcia przy nieuwierzytelnionym kontekście
- ochronę zadania bez przypisanego projektu
- weryfikowanie uprawnień do właściwego projektu
- zachowanie usługi w przypadku błędu repozytorium

### 13.3. Metodyka

Testy zostały przygotowane z wykorzystaniem
JUnit oraz Mockito.

Wykorzystywano rzeczywistą implementację
TaskService, zastępując zależności
repozytoryjne atrapami testowymi.

Za pomocą Mockito weryfikowano, czy metoda
delete() została wywołana wyłącznie
w dozwolonych sytuacjach.

### 13.4. Wyniki

Liczba testów: 8

Wynik: pozytywny.

Potwierdzono poprawność kontroli dostępu
podczas usuwania zadań.

W przypadkach niedozwolonych operacja
delete() nie była wywoływana.

W przypadku nieistniejącego zadania
usługa zwracała wartość false.

Nie wprowadzano zmian w PostgreSQL.

### 13.5. Wnioski

Testy wskazują, że logika usuwania zadań
uwzględnia członkostwo użytkownika
w projekcie oraz stan uwierzytelnienia.

Zastosowanie testów automatycznych umożliwia
ponowne sprawdzenie tych reguł po zmianach
w kodzie aplikacji.

## 14. Testy widoczności zadań i filtrowania po projektach

### 14.1. Cel testowania

Celem testów było sprawdzenie, czy aplikacja
TaskFlow udostępnia użytkownikowi wyłącznie
zadania należące do projektów, do których
posiada on dostęp.

### 14.2. Zakres

Przygotowano dziewięć testów automatycznych
w klasie TaskVisibilityServiceTest.

Sprawdzono:

- pobieranie zadań z jednego dostępnego projektu
- pobieranie zadań z kilku dostępnych projektów
- ukrywanie zadań należących do cudzych projektów
- pomijanie zadań bez przypisanego projektu
- zwracanie pustej listy użytkownikowi bez projektów
- zwracanie pustej listy przy braku zadań
- blokowanie dostępu niezalogowanemu użytkownikowi
- blokowanie dostępu użytkownikowi anonimowemu
- zwracanie wielu zadań z jednego dostępnego projektu

### 14.3. Metodyka

Testy wykonano przy użyciu JUnit i Mockito.

Testowano rzeczywistą implementację metody
getAllTasks() w klasie TaskService.

Repozytoria i usługę ProjectAccessService
zastąpiono atrapami testowymi.

Nie wykonywano operacji na rzeczywistej
bazie PostgreSQL.

### 14.4. Wyniki

Liczba testów: 9

Wynik: pozytywny.

Potwierdzono poprawność filtrowania zadań
na podstawie identyfikatorów projektów
przypisanych do użytkownika.

Zadania z niedostępnych projektów oraz
zadania bez projektu nie były zwracane.

Brak uwierzytelnienia skutkował odmową
dostępu do operacji.

### 14.5. Wnioski

Mechanizm filtrowania zadań w TaskService
uwzględnia zakres projektów użytkownika.

Weryfikacja uprawnień jest realizowana
również po stronie backendu, niezależnie
od filtrów widocznych w interfejsie aplikacji.

Testy potwierdzają działanie tych reguł
w badanych scenariuszach jednostkowych.

## 15. Testy integralności powiązań projektów i zadań

### 15.1. Cel testowania

Celem testów było sprawdzenie, czy aplikacja
TaskFlow prawidłowo zarządza powiązaniami
pomiędzy zadaniami i projektami.

### 15.2. Zakres

Przygotowano siedem testów automatycznych
w klasie TaskProjectIntegrityTest.

Sprawdzono:

- blokadę tworzenia zadania w nieistniejącym projekcie
- blokadę tworzenia zadania bez uprawnień
- przypisanie nowego zadania do właściwego projektu
- usuwanie nadmiarowych spacji z nazwy zadania
- obsługę opcjonalnego opisu
- blokadę przenoszenia zadania między projektami
- zachowanie dotychczasowego projektu przy edycji zadania

## 15.3. Metodyka

Testy przygotowano z wykorzystaniem
JUnit oraz Mockito.

Wykorzystano rzeczywistą implementację
TaskService, zastępując zależności
repozytoryjne atrapami testowymi.

Nie wykonywano operacji na rzeczywistej
bazie PostgreSQL.

### 15.4. Wyniki

Liczba testów: 7

Wynik: pozytywny.

Potwierdzono poprawność kontrolowania
powiązań pomiędzy zadaniami i projektami
w badanych scenariuszach.

### 15.5. Wnioski

Testy wykazały, że TaskService
uwzględnia istnienie projektu,
uprawnienia użytkownika oraz
ograniczenia dotyczące zmiany
przypisania zadania do projektu.

Testy nie obejmowały jeszcze
operacji CRUD realizowanych bezpośrednio
przez ProjectService.

## 16. Testy zarządzania projektami

### 16.1. Cel testowania

Celem testowania było sprawdzenie
poprawności tworzenia, edycji i usuwania
projektów w aplikacji TaskFlow.

Szczególną uwagę poświęcono walidacji nazw,
uprawnieniom użytkowników oraz integralności
powiązań projektów z zadaniami i zespołem.

### 16.2. Testy warstwy usług

Przygotowano 12 testów automatycznych
w klasie ProjectServiceTest.

Sprawdzono:

- utworzenie projektu i zapis członkostwa OWNER
- odrzucanie pustej nazwy
- odrzucanie nazwy dłuższej niż 100 znaków
- blokadę tworzenia projektu bez konta logowania
- blokadę tworzenia projektu przez wyłączone konto
- edycję projektu przez OWNER
- obsługę edycji nieistniejącego projektu
- odmowę edycji bez roli OWNER
- obsługę usuwania nieistniejącego projektu
- blokadę usuwania projektu zawierającego zadania
- blokadę usuwania projektu z członkami zespołu
- poprawne usunięcie projektu bez powiązań

### 16.3. Testy warstwy HTTP

Przygotowano 9 testów automatycznych
w klasie ProjectControllerHttpTest.

Sprawdzono następujące odpowiedzi:

- HTTP 200 — pobieranie projektów
- HTTP 201 — utworzenie projektu
- HTTP 400 — błędne dane przy tworzeniu
- HTTP 200 — aktualizacja projektu
- HTTP 404 — edycja nieistniejącego projektu
- HTTP 400 — błędne dane przy edycji
- HTTP 204 — poprawne usunięcie
- HTTP 404 — usuwanie nieistniejącego projektu
- HTTP 409 — konflikt uniemożliwiający usunięcie

### 16.4. Metodyka

Zastosowano JUnit, Mockito i MockMvc.

Testy warstwy usług wykorzystywały rzeczywistą
implementację ProjectService oraz atrapy
repozytoriów i kontroli dostępu.

Testy HTTP korzystały z testowego
ProjectController i symulowanego ProjectService.

Nie wykonywano rzeczywistych operacji
na bazie PostgreSQL.

### 16.5. Wyniki

Liczba nowych testów: 21.

Wynik: pozytywny.

Potwierdzono poprawność badanych reguł
zarządzania projektami oraz odpowiedzi API.

### 16.6. Wnioski

Przeprowadzone testy potwierdzają,
że aplikacja realizuje podstawowe operacje
zarządzania projektami oraz kontroluje
wybrane sytuacje błędne.

Szczególnie istotne jest zabezpieczenie
przed usunięciem projektów posiadających
zadania albo przypisanych członków zespołu.

Dalsze testy integracyjne mogą rozszerzyć
weryfikację o rzeczywistą współpracę
z PostgreSQL.

## 17. Testy widoczności projektów

### 17.1. Cel testowania

Celem testowania było sprawdzenie,
czy aplikacja TaskFlow udostępnia użytkownikowi
wyłącznie projekty, do których jest przypisany.

### 17.2. Zakres

Przygotowano dziewięć testów automatycznych
w klasie ProjectVisibilityServiceTest.

Sprawdzono:

- pobieranie jednego dostępnego projektu
- pobieranie kilku dostępnych projektów
- ukrywanie projektów innych użytkowników
- zwracanie pustej listy przy braku członkostwa
- zwracanie pustej listy przy braku projektów
- filtrowanie mieszanej listy projektów
- odmowę dostępu niezalogowanemu użytkownikowi
- odmowę dostępu użytkownikowi anonimowemu
- pomijanie projektów bez identyfikatora

### 17.3. Metodyka

Testy przygotowano z wykorzystaniem
JUnit oraz Mockito.

Wykorzystano rzeczywistą implementację
ProjectService.getAllProjects().

ProjectRepository oraz ProjectAccessService
zastąpiono atrapami testowymi.

Nie wykonywano operacji na PostgreSQL.

### 17.4. Wyniki

Liczba testów: 9.

Wynik: pozytywny.

Potwierdzono poprawność filtrowania
projektów w badanych scenariuszach.

Użytkownik nie otrzymywał projektów,
do których nie miał przypisanego członkostwa.

Brak uwierzytelnienia powodował
odrzucenie operacji pobierania projektów.

### 17.5. Wnioski

Testy potwierdziły, że ProjectService
wykorzystuje informacje o członkostwie
do ograniczania widoczności projektów.

Mechanizm ten wspiera ochronę danych
i rozdzielenie dostępu do zasobów
poszczególnych zespołów projektowych.

Testy nie obejmowały rzeczywistej
komunikacji z bazą danych.

## 18. Testy autoryzacji operacji na projektach

### 18.1. Cel testowania

Celem testowania było sprawdzenie,
czy operacje edycji i usuwania projektów
wymagają uprawnień właściciela projektu.

### 18.2. Zakres

Przygotowano osiem testów automatycznych
w klasie ProjectOwnerAuthorizationTest.

Sprawdzono:

- odmowę edycji projektu bez roli OWNER
- odmowę usunięcia projektu bez roli OWNER
- blokadę edycji przez niezalogowanego użytkownika
- blokadę usuwania przez niezalogowanego użytkownika
- obsługę edycji nieistniejącego projektu
- obsługę usuwania nieistniejącego projektu
- poprawną edycję projektu po pozytywnej kontroli OWNER
- sprawdzanie uprawnień dla właściwego identyfikatora projektu

### 18.3. Metodyka

Testy przygotowano z wykorzystaniem
JUnit oraz Mockito.

Wykorzystano rzeczywistą implementację
ProjectService.

ProjectAccessService oraz repozytoria
zastąpiono atrapami testowymi.

Sprawdzono również, czy po odmowie dostępu
nie były wywoływane metody zapisu
i usuwania projektu.

### 18.4. Wyniki

Liczba testów: 8.

Wynik: pozytywny.

Potwierdzono poprawność kontrolowania
operacji edycji i usuwania projektów
w testowanych scenariuszach.

### 18.5. Ograniczenia

Testy nie weryfikują samodzielnie
sposobu przechowywania ról OWNER i MEMBER
w bazie danych.

Logikę sprawdzania członkostwa
symulowano przy użyciu Mockito.

Nie modyfikowano bazy PostgreSQL.

## 19. Testy członkostwa i ról projektowych

### 19.1. Cel testowania

Celem testowania było sprawdzenie
mechanizmów rozpoznawania członkostwa,
uprawnień OWNER i MEMBER oraz obsługi
odpowiedzi HTTP przy zarządzaniu zespołem.

### 19.2. Testy ProjectAccessService

Przygotowano 12 testów automatycznych.

Sprawdzono:

- odmowę dostępu przy braku adresu e-mail
- odmowę dostępu przy braku konta logowania
- odmowę dostępu dla wyłączonego konta
- poprawność informacji o użytkowniku
- rozpoznawanie członkostwa w projekcie
- blokadę dostępu bez członkostwa
- obsługę braku identyfikatora projektu
- rozpoznawanie roli OWNER
- odmowę uprawnień OWNER dla roli MEMBER
- brak uprawnień OWNER bez członkostwa
- pobieranie projektów wraz z rolami
- obsługę pustej listy projektów

### 19.3. Testy ProjectMemberController

Przygotowano 12 testów MockMvc.

Sprawdzono odpowiedzi HTTP:

- 200 i 404 podczas pobierania zespołu
- 201 podczas dodawania członka
- 400 dla niepoprawnej roli
- 404 dla nieistniejącego użytkownika
- 409 dla zduplikowanego członkostwa
- 200 podczas zmiany roli
- 400 i 404 przy nieudanej zmianie roli
- 204 podczas usuwania członka
- 404 i 409 przy nieudanym usuwaniu

### 19.4. Metodyka

Zastosowano JUnit, Mockito i MockMvc.

Testy ProjectAccessService wykorzystywały
rzeczywistą logikę kontroli dostępu
oraz symulowane repozytoria.

Testy ProjectMemberController sprawdzały
reakcję kontrolera na odpowiedzi i wyjątki
symulowanej usługi ProjectMemberService.

Testy HTTP nie uruchamiały filtrów
Spring Security.

Nie modyfikowano bazy PostgreSQL.

### 19.5. Wyniki

Liczba nowych testów: 24.

Wynik: pozytywny.

Potwierdzono poprawność badanych reguł
członkostwa i wybranych odpowiedzi API.

### 19.6. Ograniczenia

Testy nie obejmują jeszcze rzeczywistej
implementacji operacji dodawania,
edycji roli i usuwania członków
w ProjectMemberService.

Operacje te wymagają osobnych testów
jednostkowych warstwy usług.

## 20. Testy zarządzania członkami zespołu

### 20.1. Cel testowania

Celem testowania było sprawdzenie
poprawności dodawania członków zespołu,
zmiany ról projektowych oraz usuwania
członkostwa w aplikacji TaskFlow.

Szczególną uwagę poświęcono walidacji,
obsłudze błędów i ochronie zadań
przypisanych do użytkowników.

### 20.2. Zakres

Przygotowano 16 testów automatycznych
w klasie ProjectMemberServiceTest.

Testy objęły:

- pobieranie członków istniejącego projektu
- obsługę pobierania nieistniejącego projektu
- dodawanie członka do projektu
- odrzucanie braku identyfikatora użytkownika
- odrzucanie niepoprawnej roli
- blokadę dodania członka do nieistniejącego projektu
- obsługę nieistniejącego użytkownika
- blokadę zduplikowanego członkostwa
- zmianę roli członka na OWNER
- odrzucanie niepoprawnej roli podczas aktualizacji
- obsługę próby edycji nieistniejącego członkostwa
- obsługę zmiany roli w nieistniejącym projekcie
- usuwanie członka bez przypisanych zadań
- blokadę usunięcia członka posiadającego zadania
- obsługę próby usunięcia nieistniejącego członka
- obsługę usuwania z nieistniejącego projektu

### 20.3. Metodyka

Testy wykonano przy użyciu JUnit i Mockito.

Wykorzystano rzeczywistą implementację
ProjectMemberService.

Repozytoria zastąpiono atrapami testowymi.

Sprawdzano zgłaszane wyjątki,
zwracane dane członków zespołu
oraz wywołania metod zapisu i usuwania.

Nie wykonywano rzeczywistych operacji
na bazie PostgreSQL.

### 20.4. Wyniki

Liczba testów: 16.

Wynik: pozytywny.

Potwierdzono poprawność badanych reguł
zarządzania członkostwem.

W przypadku nieprawidłowych danych
operacje zapisu były blokowane.

Usuwanie członka posiadającego
przypisane zadania było odrzucane.

### 20.5. Ograniczenia

Testy nie weryfikują działania
rzeczywistych transakcji bazodanowych.

Kontrola uprawnień użytkownika wykonującego
operacje na zespole jest realizowana
oddzielnie przez Spring Security.

Testy tego mechanizmu przeprowadzono
we wcześniejszych etapach.

### 20.6. Wnioski

Przeprowadzone testy potwierdziły,
że ProjectMemberService realizuje
podstawowe reguły zarządzania zespołem.

Szczególnie istotne jest zabezpieczenie
przed usunięciem użytkownika, który
nadal odpowiada za zadania projektowe.

Mechanizm ten wspiera zachowanie
spójności powiązań pomiędzy zadaniami
a członkami zespołu.
