package client.handlers.rpsGame;

import client.Client;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.rpsGame.Result;

import java.util.function.Consumer;

public class ResultHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();
    private Client client;

    public ResultHandler(Client client) {
        this.client = client;
    }

    @Override
    public void accept(String s) {
        Result result;
        try {
            result = mapper.readValue(s, Result.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing result message: " + e.getMessage());
            return;
        }

        String winner = result.winner();
        String opponentMove = result.opponentPlay();
        if (winner == null) {
            System.out.println("--- IT'S A TIE ---");
            return;
        }
        if (this.client.getUsername().equals(winner)) {
            System.out.println("--- VICTORY ---\nOpponent chose: " + opponentMove + "\nYou won!");
            return;
        }
        System.out.println("--- GAME OVER ---\nOpponent chose: " + opponentMove + "\nYou lost!");
    }
}
