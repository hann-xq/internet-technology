package messages.fileTransfer;

public record Transfer(String sender, String receiver, String filepath, String checksum) {
}
