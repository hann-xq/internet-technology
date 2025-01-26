package messages.fileTransfer;

import java.util.UUID;

public record FileTransferInfo(String sender, String filename, UUID uuid, String checksum) {
}
