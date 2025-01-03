package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import messages.PongError;
import server.ServerClient;

public class PongHandler extends MessageHandler {
    public PongHandler(ServerClient client) {
        super(client);
    }

    @Override
    public void handle(String message) {
        if (!this.client.pongReceived) {
            this.client.pongReceived = true;
        } else {
            try {
                this.client.sendMessage("PONG_ERROR", new PongError(8000));
            } catch (JsonProcessingException e) {
                System.err.println("Error sending pong error" + e.getMessage());
            }
        }
    }
}
