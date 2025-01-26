package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.broadcast.Broadcast;
import messages.broadcast.BroadcastReq;
import messages.broadcast.BroadcastResp;
import server.Server;
import server.ServerClient;

import java.util.Set;

public class BroadcastReqHandler extends MessageHandler {
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();

    public BroadcastReqHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }
    @Override
    public void handle(String message) {
        BroadcastReq broadcastReq;
        try {
            broadcastReq = mapper.readValue(message, BroadcastReq.class);
        } catch (JsonProcessingException e) {
            this.client.sendMessage("PARSE_ERROR");
            return;
        }

        try {
            if (this.server.usernameExists(this.client.getUsername())) {
                this.client.sendMessage("BROADCAST_RESP", new BroadcastResp("OK", null));
            } else {
                this.client.sendMessage("BROADCAST_RESP", new BroadcastResp("ERROR", 6000));
            }
        } catch (JsonProcessingException e) {
            System.err.println("Error sending broadcast response message: " + e.getMessage());
        }

        Set<String> allUsers = this.server.getLoggedInUsers();

        for (String username : allUsers) {
            try {
                if (!username.equals(this.client.getUsername())) {
                    ServerClient client = this.server.getLoggedInUser(username);
                    client.sendMessage("BROADCAST", new Broadcast(this.client.getUsername(), broadcastReq.message()));
                }
            } catch (JsonProcessingException e) {
                System.err.println("Error sending broadcast message: " + e.getMessage());
            }
        }
    }
}
