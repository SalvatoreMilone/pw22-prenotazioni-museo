# Prenotazioni visite culturali — PW22

Prototipo per il Museo del Borgo, museo simulato: consultazione delle visite, prenotazione ospite con riferimento e QR, registro con ricerca, ordinamento ed eliminazione. Il registro richiede il login amministratore.

Frontend React/TypeScript, backend Java 21 con Spring Boot, database MySQL 8.4. Usare soltanto in locale e con dati fittizi.

## Avvio con Docker

Prerequisiti: Docker con motore Linux e Compose. La prima build richiede Internet per immagini e dipendenze.

Dalla cartella del progetto:

```text
docker compose up --build -d
docker compose ps
```

Attendere che entrambi i servizi risultino `healthy`. Aprire http://127.0.0.1:8080; il backoffice è in `/backoffice`.

Credenziali dimostrative: amministratore `admin` / `MuseoLocale!2026`; MySQL `pw22_app` / `pw22_demo_app`, database `pw22_demo`, root `pw22_demo_root`.

Compose legge `PW22_ADMIN_PASSWORD` per sostituire la password amministratore. Dopo averla impostata, eseguire `docker compose up -d`.

Schema e dati fittizi vengono caricati soltanto a volume vuoto. Il seed contiene sei visite e inserisce fino a tre prenotazioni, rispettando la disponibilità. Gli orari delle visite sono fissati al primo caricamento.

Arresto: `docker compose stop`; ripresa: `docker compose start`. `docker compose down` conserva il volume; `docker compose down -v` elimina definitivamente i dati.

## Avvio manuale

Prerequisiti: JDK 21 con `JAVA_HOME`, Node.js 24 dalla versione 24.14.1 con npm, MySQL 8.4. La prima compilazione richiede Internet per le dipendenze.

Dalla cartella del progetto, aprire il client MySQL con un account autorizzato a creare database e utenti:

```text
mysql --default-character-set=utf8mb4 --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --password
```

Per un database nuovo, sostituire `PASSWORD_LOCALE` con una password scelta:

```sql
CREATE DATABASE pw22_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE pw22_demo;
SOURCE database/schema.sql
SOURCE database/seed.sql
CREATE USER 'pw22_app'@'127.0.0.1' IDENTIFIED BY 'PASSWORD_LOCALE';
GRANT SELECT, UPDATE ON pw22_demo.visit_slot TO 'pw22_app'@'127.0.0.1';
GRANT SELECT, INSERT, DELETE ON pw22_demo.booking TO 'pw22_app'@'127.0.0.1';
exit
```

Dalla cartella del progetto, in PowerShell, eseguire un comando alla volta, proseguendo solo se termina senza errori:

```powershell
cd frontend
npm.cmd ci
npm.cmd run build
cd ../backend
./mvnw.cmd clean package
$env:PW22_DB_USERNAME = 'pw22_app'
$passwordInput = Read-Host 'Password applicativa MySQL' -AsSecureString
$env:PW22_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $passwordInput).Password
java -jar target/museum-bookings-1.0.0.jar
```

Su macOS/Linux usare `npm` e `sh ./mvnw clean package`; esportare `PW22_DB_USERNAME` e `PW22_DB_PASSWORD` prima di `java -jar`. Il JAR include il frontend. Aprire http://127.0.0.1:8080; `Ctrl+C` arresta il server.

`PW22_DB_URL` sostituisce l'URL JDBC predefinito `jdbc:mysql://127.0.0.1:3306/pw22_demo?connectionTimeZone=%2B00:00&forceConnectionTimeZoneToSession=true`; `PW22_SERVER_PORT` sostituisce la porta 8080. `PW22_ADMIN_PASSWORD` sostituisce la password amministratore. Spring non carica automaticamente file `.env`.

Per lo sviluppo: con le variabili database impostate, da `backend` usare `./mvnw.cmd spring-boot:run`; in un secondo terminale, da `frontend`, `npm.cmd run dev`. Aprire http://127.0.0.1:5173. Il proxy inoltra `/api` al backend; `VITE_API_TARGET` permette di cambiarne l'indirizzo.

## Verifica

Da `frontend`: `npm.cmd run lint` e `npm.cmd run typecheck`.

Da `backend`: `./mvnw.cmd test` (`sh ./mvnw test` su macOS/Linux). Senza `PW22_TEST_DB_URL`, i test di integrazione MySQL vengono saltati.

Per le integrazioni, preparare un database MySQL separato con [schema.sql](database/schema.sql), un account applicativo con gli stessi grant sopra indicati sul database di test e un account fixture con il solo `INSERT` su `visit_slot`. Impostare `PW22_TEST_DB_URL`, `PW22_TEST_DB_USERNAME`, `PW22_TEST_DB_PASSWORD`, `PW22_TEST_FIXTURE_USERNAME` e `PW22_TEST_FIXTURE_PASSWORD`, quindi eseguire i test. Non usare il database della demo.

Scenario manuale: prenotare una visita con recapiti fittizi, ad esempio `ospite@example.test`; accedere al backoffice, cercare il riferimento nel registro, aggiornare la pagina e riavviare il server per verificare la persistenza. Eliminare la prenotazione con conferma e verificare il rilascio dei posti.

## API

Contratto in [openapi.yaml](backend/src/main/resources/static/openapi.yaml), consultabile anche su http://127.0.0.1:8080/swagger-ui.html.

Le scritture richiedono cookie di sessione e header `X-CSRF-TOKEN`, ottenuti con `GET /api/auth/csrf`. Rileggere il token dopo login e logout. Il frontend gestisce questi passaggi.

## Licenze e attribuzioni

Componenti UI derivati da shadcn e tema Studio di Hallmark: [licenze MIT](frontend/src/components/ui/LICENSE.md). Il Maven Wrapper conserva le intestazioni Apache License 2.0.
