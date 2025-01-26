package server.handlers.rpsGame;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.rpsGame.GamePlayReq;
import messages.rpsGame.GamePlayResp;
import server.Server;
import server.ServerClient;
import server.handlers.MessageHandler;

public class GamePlayReqHandler extends MessageHandler {
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();

    public GamePlayReqHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    @Override
    public void handle(String message) {
        GamePlayReq req;
        try {
            req = mapper.readValue(message, GamePlayReq.class);
        } catch (JsonProcessingException e) {
            this.client.sendMessage("PARSE_ERROR");
            return;
        }

        String move = req.move();
        if (this.server.usernameExists(this.client.getUsername())) {
            this.server.playGame(this.client, move);
        } else {
            try {
                this.client.sendMessage("GAME_PLAY_RESP", new GamePlayResp("ERROR", 6000));
            } catch (JsonProcessingException e) {
                System.err.println("Error sending game play response message: " + e.getMessage());
            }
        }
    }

}
