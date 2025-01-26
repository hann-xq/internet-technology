package client.handlers.rpsGame;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.rpsGame.StartGameResp;

import java.util.function.Consumer;

public class StartGameRespHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        StartGameResp resp;
        try {
            resp = mapper.readValue(s, StartGameResp.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing start game response.");
            return;
        }

        if (resp.status().equals("ERROR")) {
            System.out.println(parseErrorCode(resp));
        }
        if (resp.status().equals("OK")) {
            System.out.println("OK! Game started!");
        }

    }

    private String parseErrorCode(StartGameResp resp) {
        int code = resp.code();
        if (code == 4000) {
            return "ERROR: No user with such username";
        }
        if (code == 6000) {
            return "ERROR: User is not logged in";
        }
        if (code == 2000) {
            String player1 = resp.player1();
            String player2 = resp.player2();
            return "ERROR: Another game already running between " + player1 + " and " + player2;
        }
        if (code == 2001) {
            return "ERROR: User is already in game";
        }
        return "Unknown error";
    }
}
