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

- `GameApplication`: punto di ingresso Spring Boot.
- `config/WebSocketConfig`: registra l'endpoint WebSocket `/ws`.
- `websocket/GameSocketHandler`: traduce i messaggi JSON in operazioni applicative e invia gli aggiornamenti ai client.
- `service/RoomService`: crea e individua stanze e associa le sessioni ai giocatori.
- `service/GameService`: coordina avvio, mosse, turni e chat.
- `model/Room` e `model/Player`: stato e regole della partita, senza dipendenze da Spring o WebSocket.
- `resources/static`: interfaccia web e client WebSocket.

Il protocollo JSON e l'endpoint `/ws` restano compatibili con il client esistente. Il server mantiene private le mani: ogni aggiornamento invia a ciascun client solo la propria mano.

## Limiti dell'MVP

- Le stanze e le partite risiedono in memoria: un riavvio del server le cancella.
- Non sono ancora previsti account, persistenza database, riconnessione a una partita, moderazione host o chat privata.
- Il controllo della chat blocca i numeri scritti in cifre, ma non può impedire di rivelare i valori in lettere o con messaggi codificati.
- L'interfaccia è un'implementazione originale e non usa illustrazioni o materiali grafici del gioco commerciale.

## Regole

Implementa il gioco base: 2–5 giocatori, mano iniziale 7 carte in 2 giocatori e 6 negli altri casi, due pile crescenti e due decrescenti, mossa inversa di 10, minimo due carte per turno finché esiste il mazzo e una carta quando è vuoto. L'espansione On Fire non è inclusa.
