# The Game Online

MVP multiplayer browser game: Java 21 + Spring Boot + WebSocket, frontend HTML/CSS/JavaScript vanilla.

## Avvio
1. Installa Java 21 e Maven.
2. Dalla cartella del progetto esegui:
   ```bash
   mvn spring-boot:run
   ```
3. Apri http://localhost:8080 in due o più schede/browser.
4. Un giocatore crea la stanza e condivide il codice; gli altri lo inseriscono per entrare.
5. Con almeno due giocatori, l'host avvia la partita.

Per provarlo su Internet, pubblica l'app su un server con HTTPS/WSS e configura un dominio. Non esporre il server di sviluppo direttamente a Internet.

## Architettura
- `GameApplication.java`: server Spring Boot, WebSocket e motore di gioco autoritativo.
- `static/`: interfaccia web responsive e client WebSocket.
- Il server mantiene le mani private: ogni aggiornamento invia a ciascun client solo la sua mano.

## Limiti dell'MVP
- Le stanze e le partite risiedono in memoria: un riavvio del server le cancella.
- Non sono ancora previsti account, persistenza database, riconnessione a una partita, moderazione host o chat privata.
- Il controllo della chat blocca i numeri scritti in cifre, ma non può impedire di rivelare i valori in lettere o con messaggi codificati.
- L'interfaccia è un'implementazione originale e non usa illustrazioni o materiali grafici del gioco commerciale.

## Regole
Implementa il gioco base: 2–5 giocatori, mano iniziale 7 carte in 2 giocatori e 6 negli altri casi, due pile crescenti e due decrescenti, mossa inversa di 10, minimo due carte per turno finché esiste il mazzo e una carta quando è vuoto. L'espansione On Fire non è inclusa.
