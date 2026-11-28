package it.thegame;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@SpringBootApplication
public class GameApplication {
    public static void main(String[] args) { SpringApplication.run(GameApplication.class, args); }
}

@Configuration
@EnableWebSocket
class WebSocketConfig implements WebSocketConfigurer {
    private final GameSocket socket;
    WebSocketConfig(GameSocket socket) { this.socket = socket; }
    @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(socket, "/ws").setAllowedOriginPatterns("*");
    }
}

@org.springframework.stereotype.Component
class GameSocket extends TextWebSocketHandler {
    private final ObjectMapper json = new ObjectMapper();
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, PlayerConnection> connections = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    @Override public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        connections.remove(session.getId());
    }

    @Override protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        JsonNode m = json.readTree(message.getPayload());
        String action = m.path("action").asText("");
        try {
            switch (action) {
                case "create" -> create(session, m.path("name").asText("Giocatore"));
                case "join" -> join(session, m.path("code").asText("").toUpperCase(Locale.ROOT), m.path("name").asText("Giocatore"));
                case "start" -> withRoom(session, (r,p) -> { requireHost(r,p); r.start(); broadcast(r); });
                case "play" -> withRoom(session, (r,p) -> {
                    int value=m.path("value").asInt(-1), pile=m.path("pile").asInt(-1);
                    r.play(p.id, value, pile); broadcast(r);
                });
                case "endTurn" -> withRoom(session, (r,p) -> { r.endTurn(p.id); broadcast(r); });
                case "chat" -> withRoom(session, (r,p) -> {
                    String text=m.path("text").asText("").trim();
                    if (text.isEmpty() || text.length()>180) return;
                    if (text.matches(".*\\b([0-9]{1,3})\\b.*"))
                        throw new IllegalArgumentException("La chat non consente di scrivere numeri: comunicate senza rivelare le carte.");
                    r.chat.add(Map.of("player",p.name,"text",text)); if(r.chat.size()>40) r.chat.remove(0); broadcast(r);
                });
                case "state" -> sendState(session);
                default -> send(session, Map.of("type","error","message","Azione non riconosciuta."));
            }
        } catch (Exception e) { send(session, Map.of("type","error","message",safe(e.getMessage()))); }
    }

    private String safe(String s) { return s == null ? "Errore" : s; }
    private void create(WebSocketSession s, String name) throws Exception {
        String code;
        do { code = String.format("%04d", random.nextInt(10000)); } while (rooms.containsKey(code));
        Room r = new Room(code); rooms.put(code,r);
        Player p = r.addPlayer(name, s.getId()); connections.put(s.getId(),new PlayerConnection(r,p,s));
        sendState(s);
    }
    private void join(WebSocketSession s, String code, String name) throws Exception {
        Room r=rooms.get(code);
        if(r==null) throw new IllegalArgumentException("Stanza non trovata.");
        Player p=r.addPlayer(name,s.getId()); connections.put(s.getId(),new PlayerConnection(r,p,s));
        broadcast(r);
    }
    private interface RoomAction { void run(Room r, Player p) throws Exception; }
    private void withRoom(WebSocketSession s, RoomAction a) throws Exception {
        PlayerConnection c=connections.get(s.getId());
        if(c==null) throw new IllegalArgumentException("Crea o raggiungi una stanza prima.");
        synchronized(c.room) { a.run(c.room,c.player); }
    }
    private void requireHost(Room r, Player p) {
        if(!r.players.get(0).id.equals(p.id)) throw new IllegalArgumentException("Solo chi ha creato la stanza può avviare.");
    }
    private void sendState(WebSocketSession s) throws Exception {
        PlayerConnection c=connections.get(s.getId());
        if(c!=null) send(s,c.room.stateFor(c.player));
    }
    private void broadcast(Room r) throws Exception {
        for(Player p:r.players) {
            PlayerConnection c=connections.get(p.sessionId);
            if(c!=null) send(findSession(c),r.stateFor(p));
        }
    }
    private WebSocketSession findSession(PlayerConnection c) {
        // session reference is held by the connection record in normal operation
        return c.session;
    }
    private void send(WebSocketSession s, Object data) throws Exception {
        if(s!=null && s.isOpen()) synchronized(s) { s.sendMessage(new TextMessage(json.writeValueAsString(data))); }
    }

    private record PlayerConnection(Room room, Player player, WebSocketSession session) {}

    static class Player {
        String id, name, sessionId; List<Integer> hand=new ArrayList<>();
        Player(String id,String name,String sessionId){this.id=id;this.name=name;this.sessionId=sessionId;}
    }
    static class Room {
        final String code; final List<Player> players=new ArrayList<>();
        final List<Integer> deck=new ArrayList<>(); final int[] tops={1,1,100,100};
        final List<Map<String,String>> chat=new ArrayList<>();
        boolean started=false, finished=false; int turn=0, playedThisTurn=0;
        Room(String code){this.code=code;}
        Player addPlayer(String name,String sid) {
            if(started) throw new IllegalArgumentException("La partita è già iniziata.");
            if(players.size()>=5) throw new IllegalArgumentException("La stanza è piena (massimo 5 giocatori).");
            String clean=name==null?"":name.trim(); if(clean.isEmpty()) clean="Giocatore";
            if(clean.length()>18) clean=clean.substring(0,18);
            Player p=new Player(UUID.randomUUID().toString(),clean,sid); players.add(p); return p;
        }
        void start() {
            if(started) throw new IllegalArgumentException("Partita già iniziata.");
            if(players.size()<2) throw new IllegalArgumentException("Servono almeno 2 giocatori.");
            List<Integer> cards=new ArrayList<>(); for(int i=2;i<=99;i++) cards.add(i);
            Collections.shuffle(cards); int handSize=players.size()==2?7:6;
            for(Player p:players) for(int i=0;i<handSize;i++) p.hand.add(cards.remove(cards.size()-1));
            deck.addAll(cards); started=true; turn=0; checkCanContinue();
        }
        boolean legal(int v,int pile,int top) {
            if(pile<0||pile>3) return false;
            if(pile<2) return v>top || v==top-10;
            return v<top || v==top+10;
        }
        void play(String pid,int value,int pile) {
            ensureActive(pid); Player p=players.get(turn);
            if(!p.hand.contains(value)) throw new IllegalArgumentException("Questa carta non è nella tua mano.");
            if(!legal(value,pile,tops[pile])) throw new IllegalArgumentException("Mossa non valida per questa pila.");
            p.hand.remove(Integer.valueOf(value)); tops[pile]=value; playedThisTurn++;
        }
        void endTurn(String pid) {
            ensureActive(pid); Player p=players.get(turn);
            int minimum=deck.isEmpty()?1:2;
            if(playedThisTurn<minimum) throw new IllegalArgumentException("Devi giocare almeno "+minimum+" carte.");
            int draw=Math.min(playedThisTurn,deck.size());
            for(int i=0;i<draw;i++) p.hand.add(deck.remove(deck.size()-1));
            playedThisTurn=0;
            if(players.stream().allMatch(x->x.hand.isEmpty())) { finished=true; return; }
            int attempts=0;
            do { turn=(turn+1)%players.size(); attempts++; } while(players.get(turn).hand.isEmpty() && attempts<=players.size());
            checkCanContinue();
        }
        void ensureActive(String pid) {
            if(!started||finished) throw new IllegalArgumentException("Partita non attiva.");
            if(!players.get(turn).id.equals(pid)) throw new IllegalArgumentException("Non è il tuo turno.");
        }
        void checkCanContinue() {
            if(finished) return;
            Player p=players.get(turn); int min=deck.isEmpty()?1:2;
            if(!canPlayAtLeast(p.hand, Arrays.copyOf(tops,4),min,0)) finished=true;
        }
        boolean canPlayAtLeast(List<Integer> hand,int[] state,int needed,int depth) {
            if(needed<=0) return true;
            if(depth>hand.size()) return false;
            for(int v:hand) for(int pile=0;pile<4;pile++) if(legal(v,pile,state[pile])) {
                int old=state[pile]; state[pile]=v;
                List<Integer> rest=new ArrayList<>(hand); rest.remove(Integer.valueOf(v));
                boolean ok=canPlayAtLeast(rest,state,needed-1,depth+1);
                state[pile]=old; if(ok) return true;
            }
            return false;
        }
        Map<String,Object> stateFor(Player me) {
            List<Map<String,Object>> ps=new ArrayList<>();
            for(Player p:players) ps.add(Map.of("id",p.id,"name",p.name,"handCount",p.hand.size(),"isYou",p.id.equals(me.id)));
            Map<String,Object> out=new LinkedHashMap<>();
            out.put("type","state"); out.put("code",code); out.put("you",me.id); out.put("players",ps);
            out.put("started",started); out.put("finished",finished); out.put("turn",started?players.get(turn).id:"");
            out.put("turnName",started?players.get(turn).name:""); out.put("tops",tops); out.put("deckCount",deck.size());
            out.put("hand",me.hand); out.put("playedThisTurn",playedThisTurn); out.put("chat",chat);
            out.put("isHost",!players.isEmpty()&&players.get(0).id.equals(me.id));
            if(finished) out.put("score",players.stream().mapToInt(p->p.hand.size()).sum()+deck.size());
            return out;
        }
    }
}
