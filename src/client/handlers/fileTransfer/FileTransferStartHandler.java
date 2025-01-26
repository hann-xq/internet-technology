package client.handlers.fileTransfer;

import client.Client;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import fileTransferUtils.FileTransferUtil;
import messages.fileTransfer.FileTransferStart;

import java.io.IOException;
import java.util.function.Consumer;

public class FileTransferStartHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();
    private Client client;

    public FileTransferStartHandler(Client client) {
        this.client = client;
    }

    @Override
    public void accept(String s) {
        FileTransferStart mes;
        try {
            mes = mapper.readValue(s, FileTransferStart.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing file transfer start message: " + e.getMessage());
            return;
        }
        try {
            this.client.openSocketForFileTransfer();
        } catch (IOException e) {
            System.err.println("Error opening socket for file transfer connection: " + e.getMessage());
        }
        this.client.uploadFile(mes);
        System.out.println("File transfer request ACCEPTED! Sending file " + FileTransferUtil.getFileName(mes.filepath()) + " to " + mes.receiver());
    }
}
