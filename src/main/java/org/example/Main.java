package org.example;

import com.fazecast.jSerialComm.SerialPort;
import java.io.IOException;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) throws Exception {
        // will this code work on non-Unix machines? Maybe. if the port (on Windows) can be
        // passed along via a command argument, then technically, this should work fine.
        SerialPort port = SerialPort.getCommPort(args.length > 0 ? args[0] : "/dev/ttyACM0");
        port.setBaudRate(115200);
        port.setComPortTimeouts(SerialPort.TIMEOUT_READ_BLOCKING, 1000, 0);

        if (!port.openPort())
            throw new IOException("Cannot open port.");

        try {
            // pulse DTR to reset to bootloader
            port.clearDTR();
            port.clearRTS();
            Thread.sleep(100);
            port.setDTR();
            port.setRTS();
            Thread.sleep(100);
            port.flushIOBuffers();

            Flasher f = new Flasher(port);
            f.send(new byte[] {0x01}); // "SIGN_ON"
            byte[] r = f.receive();
            if (r.length < 3 || r[0] != 0x01 || r[1] != 0x00)
                throw new IOException("SIGN_ON failed.");
            System.out.println("Connected: " + new String(r, 3, r.length - 3));

            // ENTER_PROGMODE_ISP
            f.command(0x10, 200, 100, 25, 32, 0, 0x53, 3, 0xAC, 0x53, 0 ,0);
            int sign = f.readSignature();
            System.out.printf("Signature: %06X%n", sign);
            if (sign != 0x1E9801)
                throw new IOException("Not an ATMEGA2560");

            // LEAVE_PROGMODE_ISP
            f.command(0x11, 1, 1);
        } finally {
            port.closePort();
        }
    }
}