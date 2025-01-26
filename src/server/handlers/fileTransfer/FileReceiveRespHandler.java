package server.handlers.fileTransfer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.fileTransfer.*;
import server.Server;
import server.ServerClient;
import server.handlers.MessageHandler;

import java.util.UUID;

public class FileReceiveRespHandler extends MessageHandler {
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();

    public FileReceiveRespHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    @Override
    public void handle(String message) {
        FileReceiveResp resp;
        try {
            resp = mapper.readValue(message, FileReceiveResp.class);
        } catch (JsonProcessingException e) {
            this.client.sendMessage("PARSE_ERROR");
            return;
        }

        ServerClient sender = this.server.getLoggedInUser(resp.sender());
        if (errorCheck(resp)) {
            try {
                if (resp.status().equals("ACCEPTED")) {
                    String filePath = this.server.getFilePathFromRequest(resp.sender(), this.client.getUsername(), resp.filename());
                    UUID uuid = UUID.randomUUID();
                    String checksum = this.server.getChecksumFromRequest(resp.sender(), this.client.getUsername(), resp.filename());

                    this.server.addToSocketMap(uuid.toString());
                    sender.sendMessage("FILE_TRANSFER_START", new FileTransferStart(this.client.getUsername(), filePath, uuid));
                    this.client.sendMessage("FILE_TRANSFER_INFO", new FileTransferInfo(resp.sender(), resp.filename(), uuid, checksum));
                    this.server.acceptTransferRequest(uuid, resp.sender(), this.client.getUsername(), resp.filename());
                }
                if (resp.status().equals("DENIED")) {
                    sender.sendMessage("FILE_TRANSFER_ABORT", new FileTransferAbort(this.client.getUsername(), resp.filename()));
                    this.server.removeTransferRequest(resp.sender(), this.client.getUsername(), resp.filename());
                }
            } catch (JsonProcessingException e) {
                System.err.println("Error sending file transfer start message");
            }
        }
    }

    private boolean validTransfer(FileReceiveResp resp) {
        return this.server.validTransferRequest(resp.sender(), this.client.getUsername(), resp.filename());
    }

    private boolean errorCheck(FileReceiveResp resp) {
        try {
            if (!this.server.usernameExists(this.client.getUsername())) {
                this.client.sendMessage("FILE_RECEIVE_ERROR", new FileReceiveError("ERROR", 6000));
                return false;
            }
            if (!validTransfer(resp)) {
                this.client.sendMessage("FILE_RECEIVE_ERROR", new FileReceiveError("ERROR", 1000));
                return false;
            }
            return true;
        } catch (JsonProcessingException e) {
            System.err.println("Error sending file send response message: " + e.getMessage());
        }
        return false;
    }
}
