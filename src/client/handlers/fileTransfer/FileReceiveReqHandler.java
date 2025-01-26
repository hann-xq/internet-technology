package client.handlers.fileTransfer;

import client.Client;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.fileTransfer.FileReceiveReq;
import messages.fileTransfer.TransferRequest;

import java.util.function.Consumer;

public class FileReceiveReqHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();
    private Client client;

    public FileReceiveReqHandler(Client client) {
        this.client = client;
    }

    @Override
    public void accept(String s) {
        FileReceiveReq req;
        try {
            req = mapper.readValue(s, FileReceiveReq.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing file receive request");
            return;
        }

        printRequest(req);
        this.client.setTransferRequest(new TransferRequest(req.sender(), req.fileName()));
    }

    public void printRequest(FileReceiveReq req) {
        System.out.println("New file transfer request from " + req.sender() + ": File: " + req.fileName());
        System.out.println("Type /accept to accept the request; or /deny to reject the request");
    }
}
