package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.Broadcast;
import messages.BroadcastReq;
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
            System.err.println("Error parsing broadcast request message: " + e.getMessage());
            return;
        }

        Set<ServerClient> allUsers = this.server.getLoggedInUsers();

        for (ServerClient user : allUsers) {
            try {
                if (!user.getUsername().equals(this.client.getUsername())) {
                    user.sendMessage("BROADCAST", new Broadcast(this.client.getUsername(), broadcastReq.message()));
                }
            } catch (JsonProcessingException e) {
                System.err.println("Error parsing broadcast request message: " + e.getMessage());
            }
        }
    }
}
