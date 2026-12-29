package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class IntelHex {
    static final int MAX = 0x3E000;

    static byte[] parse(Path path) throws IOException {
        byte[] image = new byte[MAX];
        Arrays.fill(image, (byte) 0xFF);
        int base = 0;
        int end = 0;
        for (String line : Files.readAllLines(path)) {
            if (line.isBlank())
                continue;
            if (!line.startsWith(":"))
                throw new IOException("Bad line: " + line + ".");
            byte[] r = java.util.HexFormat.of().parseHex(line.substring(1).trim());
            int sum = 0;
            for (byte b : r)
                sum += b;
            if (r.length < 5 || r.length != (r[0] & 0xFF) || (sum & 0xFF) != 0)
                throw new IOException("Corrupt record: " + line + ".");

            int len = r[0] & 0xFF;
            int offset = ((r[1] & 0xFF << 8) | (r[2] & 0xFF));
            int type = r[3];
            if (type == 0) {
                System.arraycopy(r, 4, image, base + offset, len);
                end = Math.max(end, base + offset + len);
            } else if (type == 1) {
                break;
            } else if (type == 2 || type == 4) {
                base = (((r[4] & 0xFF) << 8) | (r[5] & 0xFF)) << (type == 2 ? 4 : 16);
            }
        }
        return Arrays.copyOf(image, end);
    }
}
