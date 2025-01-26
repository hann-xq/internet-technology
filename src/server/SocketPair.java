package server;

import java.net.Socket;

public class SocketPair {
    private Socket sender;
    private Socket receiver;

    public synchronized void setSender(Socket sender) {
        this.sender = sender;
    }

    public void setReceiver(Socket receiver) {
        this.receiver = receiver;
    }

    public Socket getSender() {
        return sender;
    }

    public Socket getReceiver() {
        return receiver;
    }
}
