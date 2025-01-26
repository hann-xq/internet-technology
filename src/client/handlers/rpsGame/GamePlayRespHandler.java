package client.handlers.rpsGame;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.rpsGame.GamePlayResp;

import java.util.function.Consumer;

public class GamePlayRespHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        GamePlayResp resp;
        try {
            resp = mapper.readValue(s, GamePlayResp.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing game play response message: " + e.getMessage());
            return;
        }

        if (resp.status().equals("ERROR")) {
            System.out.println(parseErrorCode(resp.code()));
        }
        if (resp.status().equals("OK")) {
            System.out.println("Move received. Waiting for result.");
        }
    }

    private String parseErrorCode(int code) {
        if (code == 2002) {
            return "ERROR: Cannot play twice";
        }
        if (code == 2003) {
            return "ERROR: Invalid move";
        }
        if (code == 2004) {
            return "ERROR: Not in game";
        }
        if (code == 6000) {
            return "ERROR: Not logged in";
        }

        return "Unknown error";
    }
}
