package org.example;

import com.fazecast.jSerialComm.SerialPort;

import java.io.IOException;

public class Flasher {
    private final SerialPort port;
    private int seq = 0;

    public Flasher(SerialPort port) {
        this.port = port;
    }

    public void send(byte[] body) throws IOException {
        byte[] message = new byte[body.length + 6];

        message[0] = 0x1B;
        message[1] = (byte) ++seq;
        message[2] = (byte) (body.length >> 8);
        message[3] = (byte) body.length;
        message[4] = 0x0E;

        System.arraycopy(body, 0, message, 5, body.length);
        for (int i = 0; i < message.length - 1; i++) {
            message[message.length - 1] ^= message[i];
        }
        if (port.writeBytes(message, message.length) != message.length)
            throw new IOException("Write failed.");
    }

    public byte[] receive() throws IOException {
        while (read() != 0x1B) { } // skip noise
        int s = read(), hi = read(), lo = read(), token = read();
        if (s != (seq & 0xFF) || token != 0x0E)
            throw new IOException("Bad header.");

        byte[] body = new byte[(hi << 8) | lo];
        int sum = 0x1B ^ s ^ hi ^ lo ^ token;
        for (int i = 0; i < body.length; i++) {
            body[i] = (byte) read();
            sum ^= body[i] & 0xFF;
        }

        if (read() != sum)
            throw new IOException("Bad checksum.");

        return body;
    }

    public byte[] command(int... bytes) throws IOException {
        byte[] body = new byte[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            body[i] = (byte) bytes[i];

        }

        send(body);

        byte[] r = receive();
        if (r.length < 2 || r[0] != body[0] || r[1] != 0x00)
            throw new IOException("Command 0x" + Integer.toHexString(bytes[0]) + " failed.");

        return r;
    }

    void loadAddress(int byteAddr) throws IOException {
        
    }

    int readSignature() throws IOException {
        int sign = 0;
        for (int i = 0; i < 3; i++) {
            byte[] r = command(0x1B, 4, 0x30, 0x00, i, 0x00);
            sign = (sign << 8) | (r[2] & 0xFF);
        }
        return sign;
    }

    private int read() throws IOException {
        byte[] b = new byte[1];
        if (port.readBytes(b, 1) != 1)
            throw new IOException("Timed out.");
        return b[0] & 0xFF;
    }

    // ===================================================
}
