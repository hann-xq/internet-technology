package client.handlers.directMessage;

import com.fasterxml.jackson.databind.ObjectMapper;
import messages.directMessage.DirectResp;

import java.io.IOException;
import java.util.function.Consumer;

public class DirectRespHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String message) {
        try {
            DirectResp sm = mapper.readValue(message, DirectResp.class);
            if (sm.status().equals("ERROR")) {
                System.out.println(parseErrorCode(sm.code()));
            }
        } catch (IOException e) {
            System.err.println("Deserializing direct response message failed.");
        }
    }

    private String parseErrorCode(int code) {
        if (code == 4000) {
            return "ERROR: No user with such username";
        }
        if (code == 6000) {
            return "ERROR: User is not logged in";
        }
        return "Unknown error";
    }
}
