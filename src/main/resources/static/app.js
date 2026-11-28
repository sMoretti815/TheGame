(() => {
    "use strict";

    const elements = {
        connection: document.getElementById("connection"),
        lobby: document.getElementById("lobby"),
        game: document.getElementById("game"),
        lobbyError: document.getElementById("lobbyError"),
        gameError: document.getElementById("gameError"),
        name: document.getElementById("name"),
        code: document.getElementById("code"),
        create: document.getElementById("create"),
        join: document.getElementById("join"),
        start: document.getElementById("start"),
        startArea: document.getElementById("startArea"),
        copy: document.getElementById("copy"),
        roomCode: document.getElementById("roomCode"),
        deckCount: document.getElementById("deckCount"),
        status: document.getElementById("status"),
        turnLabel: document.getElementById("turnLabel"),
        players: document.getElementById("players"),
        piles: document.getElementById("piles"),
        hand: document.getElementById("hand"),
        endTurn: document.getElementById("endTurn"),
        chat: document.getElementById("chat"),
        chatForm: document.getElementById("chatForm"),
        chatText: document.getElementById("chatText")
    };

    const model = {
        socket: null,
        state: null,
        reconnectTimer: null,
        draggedCard: null,
    };

    const gameApi = {
        connect() {
            const protocol = location.protocol === "https:" ? "wss" : "ws";
            const socket = new WebSocket(`${protocol}://${location.host}/ws`);
            model.socket = socket;

            socket.addEventListener("open", () => {
                if (model.socket !== socket) return;
                this.setConnectionStatus("Connesso", true);
            });

            socket.addEventListener("close", () => {
                if (model.socket !== socket) return;
                this.setConnectionStatus("Disconnesso", false);
                clearTimeout(model.reconnectTimer);
                model.reconnectTimer = setTimeout(() => this.connect(), 1800);
            });

            socket.addEventListener("message", event => {
                try {
                    const message = JSON.parse(event.data);
                    if (message.type === "error") {
                        ui.showError(message.message);
                    } else if (message.type === "state") {
                        model.state = message;
                        ui.render();
                    }
                } catch {
                    ui.showError("Il server ha inviato una risposta non valida.");
                }
            });

            socket.addEventListener("error", () => {
                this.setConnectionStatus("Problema di connessione", false);
            });
        },

        setConnectionStatus(message, connected) {
            elements.connection.textContent = message;
            elements.connection.classList.toggle("connected", connected);
            elements.connection.classList.toggle("disconnected", !connected);
        },

        send(action, data = {}) {
            if (model.socket?.readyState !== WebSocket.OPEN) {
                ui.showError("Connessione non disponibile.");
                return false;
            }
            model.socket.send(JSON.stringify({ action, ...data }));
            return true;
        }
    };

    const rules = {
        get isMyTurn() {
            const state = model.state;
            return Boolean(state?.started && !state.finished && state.turn === state.you);
        },

        get minimumCards() {
            return model.state?.deckCount === 0 ? 1 : 2;
        },

        canEndTurn() {
            return this.isMyTurn && model.state.playedThisTurn >= this.minimumCards;
        },

        isLegalMove(value, pile) {
            if (pile < 0 || pile > 3) return false;

            const top = model.state.tops[pile];

            if (pile < 2) return value > top || top - 10;
            return value < top || value === top;
        },
    };

    const ui = {
        showError(message) {
            elements.lobbyError.textContent = message || "";
            elements.gameError.textContent = message || "";
        },

        render() {
            const state = model.state;
            if (!state) return;

            elements.lobby.hidden = true;
            elements.game.hidden = false;
            elements.roomCode.textContent = state.code;
            elements.deckCount.textContent = state.deckCount;
            elements.startArea.hidden = state.started || !state.isHost;
            elements.start.disabled = state.players.length < 2;

            this.renderStatus(state);
            this.renderPlayers(state);
            this.renderPiles(state);
            this.renderHand(state);
            this.renderControls(state);
            this.renderChat(state);
            elements.gameError.textContent = "";
        },

        renderStatus(state) {
            elements.status.textContent = !state.started
                ? "In attesa di giocatori. Condividi il codice della stanza."
                : state.finished
                    ? `Partita terminata · carte non giocate: ${state.score}`
                    : `Turno di ${state.turnName}. ${state.playedThisTurn} carte giocate in questo turno.`;

            elements.turnLabel.textContent = state.finished
                ? "Partita terminata"
                : rules.isMyTurn
                    ? "È il tuo turno"
                    : `Turno di ${state.turnName}`;
        },

        renderPlayers(state) {
            const fragment = document.createDocumentFragment();
            state.players.forEach(player => {
                const row = document.createElement("div");
                row.className = "player";
                if (player.id === state.turn) row.classList.add("active");

                const name = document.createElement("span");
                name.textContent = player.name + (player.isYou ? " (tu)" : "");
                const count = document.createElement("span");
                count.textContent = `${player.handCount} carte`;

                row.append(name, count);
                fragment.append(row);
            });
            elements.players.replaceChildren(fragment);
        },

        renderPiles(state) {
            const fragment = document.createDocumentFragment();
            state.tops.forEach((value, index) => {
                const ascending = index < 2;
                const pile = document.createElement("div");
                pile.className = `pile ${ascending ? "up" : "down"}`;
                pile.dataset.pile = String(index);
                pile.setAttribute("role", "group");
                pile.setAttribute("aria-label", `${ascending ? "Crescente" : "Decrescente"} ${index % 2 + 1}, valore ${value}`);

                const label = document.createElement("small");
                label.textContent = `${ascending ? "↑ CRESCENTE" : "↓ DECRESCENTE"} ${index % 2 + 1}`;
                const number = document.createElement("div");
                number.className = "number";
                number.textContent = value;
                const hint = document.createElement("small");
                hint.className = "drop-hint";
                hint.textContent = rules.isMyTurn ? "Trascina qui una carta" : (ascending ? "gioca sopra" : "gioca sotto");

                pile.append(label, number, hint);
                if (!rules.isMyTurn) pile.classList.add("not-droppable");
                fragment.append(pile);
            });
            elements.piles.replaceChildren(fragment);
        },

        renderHand(state) {
            const fragment = document.createDocumentFragment();
            [...state.hand].sort((a, b) => a - b).forEach(value => {
                const card = document.createElement("div");
                card.className = "card";
                card.dataset.card = String(value);
                card.textContent = value;
                card.draggable = rules.isMyTurn;
                card.setAttribute("aria-label", `Carta ${value}. Trascina su una pila.`);
                fragment.append(card);
            });
            elements.hand.replaceChildren(fragment);
        },

        renderControls(state) {
            elements.endTurn.disabled = !rules.canEndTurn();
        },

        renderChat(state) {
            const fragment = document.createDocumentFragment();
            state.chat.forEach(message => {
                const line = document.createElement("div");
                line.className = "chatline";
                const player = document.createElement("b");
                player.textContent = `${message.player}: `;
                const text = document.createTextNode(message.text);
                line.append(player, text);
                fragment.append(line);
            });
            elements.chat.replaceChildren(fragment);
            elements.chat.scrollTop = elements.chat.scrollHeight;
        },

        clearDropTargets() {
            elements.piles.querySelectorAll(".drag-over-illegal").forEach(pile => {
                pile.classList.remove("drag-over-illegal");
            });
            elements.piles.querySelectorAll(".drag-over-legal").forEach(pile => {
                pile.classList.remove("drag-over-legal");
            });
        }
    };

    const actions = {
        createRoom() {
            const name = elements.name.value.trim() || "Giocatore";
            gameApi.send("create", { name });
        },

        joinRoom() {
            const name = elements.name.value.trim() || "Giocatore";
            const code = elements.code.value.trim();
            gameApi.send("join", { name, code });
        },

        playCard(value, pile) {
            if (!rules.isMyTurn) return;
            if (!Number.isInteger(value) || !model.state.hand.includes(value)) return;
            if (!Number.isInteger(pile) || pile < 0 || pile > 3) return;
            gameApi.send("play", { value, pile });
        },

        endTurn() {
            if (rules.canEndTurn()) gameApi.send("endTurn");
        },

        async copyRoomCode() {
            if (!model.state) return;
            try {
                await navigator.clipboard.writeText(model.state.code);
                elements.copy.textContent = "Codice copiato";
            } catch {
                elements.copy.textContent = "Codice: " + model.state.code;
            }
        },

        sendChat(event) {
            event.preventDefault();
            const text = elements.chatText.value.trim();
            if (text && gameApi.send("chat", { text })) elements.chatText.value = "";
        }
    };

    const interactions = {
        bind() {
            elements.create.addEventListener("click", () => actions.createRoom());
            elements.join.addEventListener("click", () => actions.joinRoom());
            elements.start.addEventListener("click", () => gameApi.send("start"));
            elements.copy.addEventListener("click", () => actions.copyRoomCode());
            elements.endTurn.addEventListener("click", () => actions.endTurn());
            elements.chatForm.addEventListener("submit", event => actions.sendChat(event));

            elements.hand.addEventListener("dragstart", event => {
                const card = event.target.closest("[data-card]");
                if (!card || !rules.isMyTurn) {
                    event.preventDefault();
                    return;
                }
                model.draggedCard = Number(card.dataset.card);
                event.dataTransfer.effectAllowed = "move";
                event.dataTransfer.setData("text/plain", card.dataset.card);
                card.classList.add("dragging");
                
            });

            elements.hand.addEventListener("dragend", event => {
                event.target.closest("[data-card]")?.classList.remove("dragging");
                model.draggedCard = null;
                ui.clearDropTargets();
                
            });

            elements.piles.addEventListener("dragover", event => {
                const pile = event.target.closest("[data-pile]");

                const pileIndex = Number(pile.dataset.pile);

                if (!pile || !rules.isMyTurn) return;
                event.preventDefault();
                event.dataTransfer.dropEffect = "move";
                if(rules.isLegalMove(model.draggedCard, pileIndex)){
                    pile.classList.add("drag-over-legal")
                }else{
                    pile.classList.add("drag-over-illegal")
                }
            
            });

            elements.piles.addEventListener("dragleave", event => {
                const pile = event.target.closest("[data-pile]");
                if (pile && !pile.contains(event.relatedTarget)){
                     pile.classList.remove("drag-over-legal");
                     pile.classList.remove("drag-over-illegal");
                }
            });

            elements.piles.addEventListener("drop", event => {
                const pile = event.target.closest("[data-pile]");
                if (!pile || !rules.isMyTurn) return;
                event.preventDefault();
                const value = Number(event.dataTransfer.getData("text/plain"));
                actions.playCard(value, Number(pile.dataset.pile));
                ui.clearDropTargets();
            });
        }
    };

    interactions.bind();
    gameApi.connect();
})();
