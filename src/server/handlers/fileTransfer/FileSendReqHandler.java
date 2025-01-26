package server.handlers.fileTransfer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import fileTransferUtils.FileTransferUtil;
import messages.fileTransfer.FileReceiveReq;
import messages.fileTransfer.FileSendReq;
import messages.fileTransfer.FileSendResp;
import server.Server;
import server.ServerClient;
import messages.fileTransfer.Transfer;
import server.handlers.MessageHandler;

import java.io.File;

public class FileSendReqHandler extends MessageHandler {
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();

    public FileSendReqHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    @Override
    public void handle(String message) {
        FileSendReq req;
        try {
            req = mapper.readValue(message, FileSendReq.class);
        } catch (JsonProcessingException e) {
            this.client.sendMessage("PARSE_ERROR");
            return;
        }

        String receiverUsername = req.receiver();
        if (errorCheck(receiverUsername)) {
            ServerClient receiver = this.server.getLoggedInUser(receiverUsername);
            try {
                Transfer transfer = new Transfer(this.client.getUsername(), receiverUsername, req.filePath(), req.checksum());
                this.server.addNewTransferRequest(transfer);
                receiver.sendMessage("FILE_RECEIVE_REQ", new FileReceiveReq(this.client.getUsername(), FileTransferUtil.getFileName(req.filePath())));
            } catch (JsonProcessingException e) {
                System.err.println("Error sending file receive request message");
            }
        }
    }

    private boolean errorCheck(String recipient) {
        try {
            if (!this.server.usernameExists(this.client.getUsername())) {
                this.client.sendMessage("FILE_SEND_RESP", new FileSendResp("ERROR", 6000));
                return false;
            }
            if (this.server.usernameExists(recipient)) {
                this.client.sendMessage("FILE_SEND_RESP", new FileSendResp("OK", null));
                return true;
            } else {
                this.client.sendMessage("FILE_SEND_RESP", new FileSendResp("ERROR", 4000));
                return false;
            }

        } catch (JsonProcessingException e) {
            System.err.println("Error sending file send response message: " + e.getMessage());
        }
        return false;
    }
}
