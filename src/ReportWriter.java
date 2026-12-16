import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Byte streams: writes a text report and makes backup copies of files. */
public class ReportWriter {
    public void write(String report, File file) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(report.getBytes(StandardCharsets.UTF_8));
        }
    }

    public void copy(File from, File to) throws IOException {
        try (InputStream in = new FileInputStream(from);
             OutputStream out = new FileOutputStream(to)) {
            byte[] buffer = new byte[4096];
            for (int n; (n = in.read(buffer)) != -1; ) {
                out.write(buffer, 0, n);
            }
        }
    }
}
