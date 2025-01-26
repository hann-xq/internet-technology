package client.handlers.rpsGame;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.rpsGame.GameStarted;

import java.util.function.Consumer;

public class GameStartedHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        GameStarted msg;
        try {
            msg = mapper.readValue(s, GameStarted.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing game started message: " + e.getMessage());
            return;
        }

        System.out.println("Started rock/paper/scissor game with @" + msg.username());
    }
}
