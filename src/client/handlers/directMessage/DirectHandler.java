package client.handlers.directMessage;

import com.fasterxml.jackson.databind.ObjectMapper;
import messages.directMessage.Direct;

import java.io.IOException;
import java.util.function.Consumer;

public class DirectHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String message) {
        try {
            Direct dm = mapper.readValue(message, Direct.class);
            System.out.println("*private @" + dm.username() + ": " + dm.message());
        } catch (IOException e) {
            System.err.println("Deserializing direct message failed.");
        }
    }
}
