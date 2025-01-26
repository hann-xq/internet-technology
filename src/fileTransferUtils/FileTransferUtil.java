package fileTransferUtils;

import java.io.File;

public class FileTransferUtil {
    public static String getFileName(String filePath) {
        File file = new File(filePath);
        return file.getName();
    }
}
