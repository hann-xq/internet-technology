package client.handlers;

import com.fasterxml.jackson.databind.ObjectMapper;
import messages.Enter;

import java.io.IOException;
import java.util.function.Consumer;

public class JoinedHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        try {
            Enter user = mapper.readValue(s, Enter.class);
            System.out.println("**@" + user.username() + " joined the chat**");
        } catch (IOException e) {
            System.err.println("Deserializing joined message failed.");
        }
    }
}
