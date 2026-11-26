# Prenotazioni visite culturali

Applicazione locale per consultare le visite di un museo, prenotare come ospite e gestire il registro. Usare recapiti fittizi.

## Prerequisiti

- Java JDK 21 con `JAVA_HOME` configurato.
- Node.js 24, versione minima 24.14.1, con npm.
- MySQL Server e client 8.4.

## 1. Preparare il database

Avviare MySQL. Aprire un terminale nella cartella del progetto e accedere al client con un account autorizzato a creare database e utenti, per esempio root.

```text
mysql --default-character-set=utf8mb4 --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --password
```

Nel client eseguire i comandi seguenti, sostituendo `PASSWORD_LOCALE` con una password scelta per l'applicazione.

```sql
CREATE DATABASE IF NOT EXISTS pw22_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE pw22_demo;
SOURCE database/schema.sql
SOURCE database/seed.sql
CREATE USER IF NOT EXISTS 'pw22_app'@'127.0.0.1' IDENTIFIED BY 'PASSWORD_LOCALE';
GRANT SELECT, UPDATE ON pw22_demo.visit_slot TO 'pw22_app'@'127.0.0.1';
GRANT SELECT, INSERT, DELETE ON pw22_demo.booking TO 'pw22_app'@'127.0.0.1';
exit
```

Per un database della versione precedente, eseguire prima `database/upgrade-guest-bookings.sql`, poi `database/seed.sql` e i grant riportati sopra. La ripetizione conserva prenotazioni e orari esistenti.

## 2. Compilare

Dalla cartella del progetto, in PowerShell, eseguire un comando alla volta. Proseguire soltanto se il precedente termina senza errori. Il primo download delle dipendenze richiede Internet.

```powershell
cd frontend
npm.cmd ci
npm.cmd run build
cd ../backend
./mvnw.cmd clean package
```

Su macOS/Linux usare `npm` al posto di `npm.cmd` e `sh ./mvnw clean package`. Il risultato è `backend/target/museum-bookings-1.0.0.jar`.

## 3. Avviare

Restando nella cartella `backend`, in PowerShell:

```powershell
$env:PW22_DB_USERNAME = 'pw22_app'
$passwordInput = Read-Host 'Password applicativa MySQL' -AsSecureString
$env:PW22_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $passwordInput).Password
java -jar target/museum-bookings-1.0.0.jar
```

Su macOS/Linux, dalla stessa cartella:

```bash
export PW22_DB_USERNAME=pw22_app
read -rs PW22_DB_PASSWORD
export PW22_DB_PASSWORD
java -jar target/museum-bookings-1.0.0.jar
```

Dopo il messaggio `Started MuseumBookingsApplication`, aprire [l'applicazione](http://127.0.0.1:8080). La [documentazione API](http://127.0.0.1:8080/swagger-ui.html) è disponibile nello stesso server.

`Ctrl+C` arresta l'applicazione. I dati restano in MySQL. Per un nuovo avvio ripetere solo questo passo. Chiudere il terminale dopo l'uso per eliminare le credenziali dalla sessione.

## Configurazione e controlli

- Database predefinito `pw22_demo` su `127.0.0.1:3306`; applicazione su `127.0.0.1:8080`.
- Per cambiarli usare `PW22_DB_URL` e `PW22_SERVER_PORT`. URL JDBC di riferimento `jdbc:mysql://127.0.0.1:3306/pw22_demo?connectionTimeZone=%2B00:00&forceConnectionTimeZoneToSession=true`.
- Spring legge le variabili d'ambiente. Un file `.env` generico non viene caricato automaticamente.
- Test Java, da `backend`: `./mvnw.cmd test` oppure `sh ./mvnw test`.
- Test MySQL: predisporre uno schema separato con `schema.sql`, un utente applicativo con gli stessi grant e un utente fixture con il solo `INSERT` su `visit_slot`. Impostare `PW22_TEST_DB_URL`, `PW22_TEST_DB_USERNAME`, `PW22_TEST_DB_PASSWORD`, `PW22_TEST_FIXTURE_USERNAME` e `PW22_TEST_FIXTURE_PASSWORD`, poi eseguire i test. Senza URL di test, l'integrazione MySQL viene saltata.
- Controlli frontend, da `frontend`: `npm.cmd run lint` e `npm.cmd run typecheck`. Su macOS/Linux usare `npm`.

Se l'avvio fallisce, controllare MySQL, password, database e porta disponibile. Arrestare il JAR precedente prima di ricompilare. Il seed crea orari futuri solo al primo inserimento; per una nuova demo dopo la loro scadenza usare un altro schema vuoto. Il registro è disponibile senza login ed è destinato all'uso locale.
