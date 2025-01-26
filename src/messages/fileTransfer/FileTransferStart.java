package messages.fileTransfer;

import java.util.UUID;

public record FileTransferStart(String receiver, String filepath, UUID UUID) {
}
