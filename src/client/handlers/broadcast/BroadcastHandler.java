package client.handlers.broadcast;

import com.fasterxml.jackson.databind.ObjectMapper;
import messages.broadcast.Broadcast;

import java.io.IOException;
import java.util.function.Consumer;

public class BroadcastHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String message) {
        try {
            Broadcast bm = mapper.readValue(message, Broadcast.class);
            System.out.println(bm.username() + ": " + bm.message());
        } catch (IOException e) {
            System.err.println("Deserializing broadcast message failed.");
        }
    }
}
