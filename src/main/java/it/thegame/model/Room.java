package it.thegame.model;

import java.util.*;

public class Room {
    private final String code;
    private final List<Player> players = new ArrayList<>();
    private final List<Integer> deck = new ArrayList<>();
    private final int[] tops = {1, 1, 100, 100};
    private final List<ChatMessage> chat = new ArrayList<>();
    private boolean started;
    private boolean finished;
    private int turn;
    private int playedThisTurn;

    public Room(String code) {
        this.code = code;
    }

    public String code() { return code; }
    public List<Player> players() { return Collections.unmodifiableList(players); }
    public int deckCount() { return deck.size(); }
    public int[] tops() { return Arrays.copyOf(tops, tops.length); }
    public Player currentPlayer() { return started && !finished ? players.get(turn) : null; }
    public List<ChatMessage> chatMessages() { return List.copyOf(chat); }
    public int score() { return players.stream().mapToInt(Player::handSize).sum() + deck.size(); }

    public Player addPlayer(String name, String sessionId) {
        if (started) throw new IllegalArgumentException("La partita è già iniziata.");
        if (players.size() >= 5) throw new IllegalArgumentException("La stanza è piena (massimo 5 giocatori).");

        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) clean = "Giocatore";
        if (clean.length() > 18) clean = clean.substring(0, 18);

        Player player = new Player(UUID.randomUUID().toString(), clean, sessionId);
        players.add(player);
        return player;
    }

    public void start() {
        if (started) throw new IllegalArgumentException("Partita già iniziata.");
        if (players.size() < 2) throw new IllegalArgumentException("Servono almeno 2 giocatori.");

        List<Integer> cards = new ArrayList<>();
        for (int value = 2; value <= 99; value++) cards.add(value);
        Collections.shuffle(cards);

        int handSize = players.size() == 2 ? 7 : 6;
        for (Player player : players) {
            for (int i = 0; i < handSize; i++) {
                player.addCard(cards.remove(cards.size() - 1));
            }
        }
        deck.addAll(cards);
        started = true;
        turn = 0;
        checkCanContinue();
    }

    public static boolean isLegalMove(int value, int pile, int top) {
        if (pile < 0 || pile > 3) return false;
        if (pile < 2) return value > top || value == top - 10;
        return value < top || value == top + 10;
    }

    public void play(String playerId, int value, int pile) {
        ensureActive(playerId);
        Player player = players.get(turn);
        if (!player.hasCard(value)) {
            throw new IllegalArgumentException("Questa carta non è nella tua mano.");
        }
        if (!isLegalMove(value, pile, tops[pile])) {
            throw new IllegalArgumentException("Mossa non valida per questa pila.");
        }
        player.removeCard(value);
        tops[pile] = value;
        playedThisTurn++;
    }

    public void endTurn(String playerId) {
        ensureActive(playerId);
        Player player = players.get(turn);
        int minimum = deck.isEmpty() ? 1 : 2;
        if (playedThisTurn < minimum) {
            throw new IllegalArgumentException("Devi giocare almeno " + minimum + " carte.");
        }

        int draw = Math.min(playedThisTurn, deck.size());
        for (int i = 0; i < draw; i++) {
            player.addCard(deck.remove(deck.size() - 1));
        }
        playedThisTurn = 0;

        if (players.stream().allMatch(Player::hasEmptyHand)) {
            finished = true;
            return;
        }

        int attempts = 0;
        do {
            turn = (turn + 1) % players.size();
            attempts++;
        } while (players.get(turn).hasEmptyHand() && attempts <= players.size());

        checkCanContinue();
    }

    public void addChatMessage(String playerName, String text) {
        chat.add(new ChatMessage(playerName, text));
        if (chat.size() > 40) chat.remove(0);
    }

    public boolean isHost(Player player) {
        return !players.isEmpty() && players.get(0).id().equals(player.id());
    }

    public int playedThisTurn() { return playedThisTurn; }
    public boolean isStarted() { return started; }
    public boolean isFinished() { return finished; }

    private void ensureActive(String playerId) {
        if (!started || finished) throw new IllegalArgumentException("Partita non attiva.");
        if (!players.get(turn).id().equals(playerId)) {
            throw new IllegalArgumentException("Non è il tuo turno.");
        }
    }

    private void checkCanContinue() {
        if (finished) return;
        Player current = players.get(turn);
        int minimum = deck.isEmpty() ? 1 : 2;
        if (!canPlayAtLeast(current.hand(), Arrays.copyOf(tops, tops.length), minimum)) {
            finished = true;
        }
    }

    private boolean canPlayAtLeast(List<Integer> hand, int[] state, int needed) {
        if (needed <= 0) return true;
        if (needed > hand.size()) return false;

        for (int value : hand) {
            for (int pile = 0; pile < 4; pile++) {
                if (isLegalMove(value, pile, state[pile])) {
                    int previousTop = state[pile];
                    state[pile] = value;
                    List<Integer> remaining = new ArrayList<>(hand);
                    remaining.remove(Integer.valueOf(value));
                    boolean possible = canPlayAtLeast(remaining, state, needed - 1);
                    state[pile] = previousTop;
                    if (possible) return true;
                }
            }
        }
        return false;
    }

    public Map<String, Object> stateFor(Player recipient) {
        List<Map<String, Object>> publicPlayers = new ArrayList<>();
        for (Player player : players) {
            publicPlayers.add(Map.of(
                    "id", player.id(),
                    "name", player.name(),
                    "handCount", player.handSize(),
                    "isYou", player.id().equals(recipient.id())
            ));
        }

        Map<String, Object> state = new LinkedHashMap<>();
        state.put("type", "state");
        state.put("code", code);
        state.put("you", recipient.id());
        state.put("players", publicPlayers);
        state.put("started", started);
        state.put("finished", finished);
        state.put("turn", started ? players.get(turn).id() : "");
        state.put("turnName", started ? players.get(turn).name() : "");
        state.put("tops", Arrays.copyOf(tops, tops.length));
        state.put("deckCount", deck.size());
        state.put("hand", recipient.hand());
        state.put("playedThisTurn", playedThisTurn);
        state.put("chat", chat.stream().map(message -> Map.of("player", message.player(), "text", message.text())).toList());
        state.put("isHost", isHost(recipient));
        if (finished) {
            state.put("score", players.stream().mapToInt(Player::handSize).sum() + deck.size());
        }
        return state;
    }
}
