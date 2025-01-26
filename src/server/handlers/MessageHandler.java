package server.handlers;

import server.ServerClient;

public abstract class MessageHandler {
    protected final ServerClient client;

    protected MessageHandler(ServerClient client) {
        this.client = client;
    }

    public abstract void handle(String message);
}
