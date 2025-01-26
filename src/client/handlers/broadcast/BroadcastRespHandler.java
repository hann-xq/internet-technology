package client.handlers.broadcast;

import com.fasterxml.jackson.databind.ObjectMapper;
import messages.broadcast.BroadcastResp;

import java.io.IOException;
import java.util.function.Consumer;

public class BroadcastRespHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String message) {
        try {
            BroadcastResp sm = mapper.readValue(message, BroadcastResp.class);
            if (sm.status().equals("ERROR")) {
                System.out.println(parseErrorCode(sm.code()));
            }
        } catch (IOException e) {
            System.err.println("Deserializing broadcast response message failed.");
        }
    }

    private String parseErrorCode(int code) {
        if (code == 6000) {
            return "ERROR: User is not logged in";
        }
        return "Unknown error";
    }
}
