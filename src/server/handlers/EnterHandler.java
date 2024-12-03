package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.Enter;
import messages.Status;
import server.Server;
import server.ServerClient;

import java.io.PrintWriter;

public class EnterHandler extends MessageHandler {
    private Server server;
    private ServerClient client;
    private ObjectMapper mapper = new ObjectMapper();

    public EnterHandler(PrintWriter writer, Server server, ServerClient client) {
        super(writer);
        this.server = server;
        this.client = client;
    }

    public static boolean isValidUsername(String username) {
        String regex = "^[a-zA-Z0-9_]{3,14}$";
        return username != null && username.matches(regex);
    }

    @Override
    public void handle(String message) {
        Enter enterMessage;

        try {
            enterMessage = mapper.readValue(message, Enter.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing enter message: " + e.getMessage());
            return;
        }

        String username = enterMessage.username();

        try {
            if (!isValidUsername(username)) {
                this.client.sendMessage("ENTER_RESP", new Status("ERROR", 5001));
                return;
            }

            if (server.usernameExists(username)) {
                this.client.sendMessage("ENTER_RESP", new Status("ERROR", 5000));
                return;
            }
        } catch (JsonProcessingException e) {
            System.err.println("Error serializing enter response message: " + e.getMessage());
            return;
        }


    }
}
