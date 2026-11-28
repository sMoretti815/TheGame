const $ = id => document.getElementById(id);
let ws, state = null, selected = null, reconnectTimer = null;
function connect() {
    const proto = location.protocol === "https:" ? "wss" : "ws"; ws = new WebSocket(`${proto}://${location.host}/ws`);
    ws.onopen = () => { $("connection").textContent = "Connesso"; $("connection").style.color = "#8bd5b4"; };
    ws.onclose = () => { $("connection").textContent = "Disconnesso"; $("connection").style.color = "#ff9a9a"; clearTimeout(reconnectTimer); reconnectTimer = setTimeout(connect, 1800); };
    ws.onmessage = e => { const m = JSON.parse(e.data); if (m.type === "error") { showError(m.message); return; } if (m.type === "state") { state = m; render(); } };
}
function send(action, data = {}) { if (ws?.readyState === 1) ws.send(JSON.stringify({ action, ...data })); else showError("Connessione non disponibile."); }
function showError(s) { $("lobbyError").textContent = s; $("gameError").textContent = s; }
function name() { return $("name").value.trim() || "Giocatore"; }
$("create").onclick = () => send("create", { name: name() });
$("join").onclick = () => send("join", { name: name(), code: $("code").value.trim() });
$("start").onclick = () => send("start");
$("copy").onclick = async () => { try { await navigator.clipboard.writeText(state.code); $("copy").textContent = "Codice copiato"; } catch { $("copy").textContent = "Codice: " + state.code; } };
$("play").onclick = () => { if (selected == null) return showError("Seleziona prima una carta."); send("play", { value: selected, pile: Number($("pileSelect").value) }); selected = null; };
$("endTurn").onclick = () => { send("endTurn"); selected = null; };
$("chatForm").onsubmit = e => { e.preventDefault(); const text = $("chatText").value.trim(); if (text) { send("chat", { text }); $("chatText").value = ""; } };
function render() {
    $("lobby").hidden = true; $("game").hidden = false; $("roomCode").textContent = state.code; $("deckCount").textContent = state.deckCount;
    $("startArea").hidden = state.started || !state.isHost;
    $("start").disabled = state.players.length < 2;
    $("status").textContent = !state.started ? "In attesa di giocatori. Condividi il codice della stanza." : state.finished ? `Partita terminata · carte non giocate: ${state.score}` : `Turno di ${state.turnName}. ${state.playedThisTurn} carte giocate in questo turno.`;
    $("turnLabel").textContent = state.finished ? "Partita terminata" : state.turn === state.you ? "È il tuo turno" : `Turno di ${state.turnName}`;
    $("players").innerHTML = state.players.map(p => `<div class="player ${p.id === state.turn ? "active" : ""}"><span>${esc(p.name)}${p.isYou ? " (tu)" : ""}</span><span>${p.handCount} carte</span></div>`).join("");
    $("piles").innerHTML = state.tops.map((n, i) => `<div class="pile ${i < 2 ? "up" : "down"}"><small>${i < 2 ? "↑ CRESCENTE" : "↓ DECRESCENTE"} ${i % 2 + 1}</small><div class="number">${n}</div><small>${i < 2 ? "gioca sopra" : "gioca sotto"}</small></div>`).join("");
    $("hand").innerHTML = state.hand.slice().sort((a, b) => a - b).map(n => `<button class="card ${selected === n ? "selected" : ""}" data-card="${n}">${n}</button>`).join("");
    document.querySelectorAll("[data-card]").forEach(b => b.onclick = () => { selected = Number(b.dataset.card); render(); });
    const myTurn = state.started && !state.finished && state.turn === state.you;
    $("play").disabled = !myTurn; $("endTurn").disabled = !myTurn || state.playedThisTurn < (state.deckCount === 0 ? 1 : 2);
    $("pileSelect").disabled = !myTurn;
    $("chat").innerHTML = state.chat.map(c => `<div class="chatline"><b>${esc(c.player)}:</b> ${esc(c.text)}</div>`).join("");
    $("chat").scrollTop = $("chat").scrollHeight;
    $("gameError").textContent = "";
}
function esc(s) { return String(s).replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c])); }
connect();
