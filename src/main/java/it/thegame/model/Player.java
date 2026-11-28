package it.thegame.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Player {
    private final String id;
    private final String name;
    private final String sessionId;
    private final List<Integer> hand = new ArrayList<>();

    Player(String id, String name, String sessionId) {
        this.id = id;
        this.name = name;
        this.sessionId = sessionId;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String sessionId() { return sessionId; }
    public List<Integer> hand() { return Collections.unmodifiableList(hand); }

    void addCard(int card) { hand.add(card); }
    boolean hasCard(int card) { return hand.contains(card); }
    void removeCard(int card) { hand.remove(Integer.valueOf(card)); }
    int handSize() { return hand.size(); }
    boolean hasEmptyHand() { return hand.isEmpty(); }
}
