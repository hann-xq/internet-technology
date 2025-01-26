package server.handlers.rpsGame;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.rpsGame.GameStarted;
import messages.rpsGame.StartGameReq;
import messages.rpsGame.StartGameResp;
import server.RPSGame;
import server.Server;
import server.ServerClient;
import server.handlers.MessageHandler;

public class StartGameReqHandler extends MessageHandler {
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();

    public StartGameReqHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    @Override
    public void handle(String s) {
        StartGameReq req;
        try {
            req = mapper.readValue(s, StartGameReq.class);
        } catch (JsonProcessingException e) {
            this.client.sendMessage("PARSE_ERROR");
            return;
        }

        String opponentUsername = req.username();
        if (errorCheck(opponentUsername)) {
            RPSGame game = new RPSGame(this.client.getUsername(), opponentUsername);
            this.server.startGame(game);
            ServerClient opponent = this.server.getLoggedInUser(opponentUsername);
            try {
                opponent.sendMessage("GAME_STARTED", new GameStarted(this.client.getUsername()));
            } catch (JsonProcessingException e) {
                System.err.println("Error while sending message to opponent");
            }
        }

    }

    private boolean errorCheck(String username) {
        try {
            if (!this.server.usernameExists(this.client.getUsername())) {
                this.client.sendMessage("START_GAME_RESP", new StartGameResp("ERROR", 6000, null, null));
                return false;
            }
            if (!this.server.usernameExists(username)) {
                this.client.sendMessage("START_GAME_RESP", new StartGameResp("ERROR", 4000, null, null));
                return false;
            }
            if (this.server.gameInProgress()) {
                String player1 = this.server.getPlayers()[0];
                String player2 = this.server.getPlayers()[1];
                this.client.sendMessage("START_GAME_RESP", new StartGameResp("ERROR", 2000, player1, player2));
                return false;
            }
            if (this.client.getUsername().equals(username)) {
                this.client.sendMessage("START_GAME_RESP", new StartGameResp("ERROR", 2001, null, null));
                return false;
            }

            this.client.sendMessage("START_GAME_RESP", new StartGameResp("OK", null, null, null));
            return true;

        } catch (JsonProcessingException e) {
            System.err.println("Error sending start game response message: " + e.getMessage());
        }
        return false;
    }
}
