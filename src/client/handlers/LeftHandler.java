package client.handlers;

import com.fasterxml.jackson.databind.ObjectMapper;
import messages.login.Enter;

import java.io.IOException;
import java.util.function.Consumer;

public class LeftHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        try {
            Enter user = mapper.readValue(s, Enter.class);
            System.out.println("**@" + user.username() + " left the chat**");
        } catch (IOException e) {
            System.err.println("Deserializing left message failed.");
        }
    }
}
