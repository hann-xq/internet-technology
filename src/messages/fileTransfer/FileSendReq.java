package messages.fileTransfer;

public record FileSendReq(String receiver, String filePath, String checksum) {
}
