package com.lumoren.dglabcraft.network;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.lumoren.dglabcraft.gui.PairingCode;
import com.lumoren.dglabcraft.util.PairingQr;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PairingCodeFormatTest {
    private static final String PREFIX = "https://www.dungeon-lab.com/app-download.php#DGLAB-SOCKET#";

    @Test
    public void switchingChangesOnlyTheCurrentWaitingCode() {
        DeviceLink.Snapshot lan = DeviceLink.Snapshot.waiting("ws://127.0.0.1:12345/local-test");
        DeviceLink.Snapshot relay = DeviceLink.Snapshot.waiting("wss://relay.invalid/test-id");
        assertEquals("show_compatible", PairingCode.actionKey());
        assertEquals(PREFIX + "ws%3A%2F%2F127.0.0.1%3A12345%2Flocal-test", PairingCode.current(lan));
        assertEquals(PREFIX + "wss%3A%2F%2Frelay.invalid%2Ftest-id", PairingCode.current(relay));
        PairingCode.toggle();
        try {
            assertEquals("show_standard", PairingCode.actionKey());
            assertEquals(PREFIX + "ws://127.0.0.1:12345/local-test", PairingCode.current(lan));
            assertEquals(PREFIX + "wss://relay.invalid/test-id", PairingCode.current(relay));
            assertTrue(PairingCode.current(lan.bind("test-phone")).isEmpty());
            for (DeviceLink.State state : DeviceLink.State.values()) {
                assertTrue(PairingCode.current(DeviceLink.Snapshot.empty(state)).isEmpty());
            }
        } finally {
            PairingCode.toggle();
        }
        assertTrue(lan.qrUrl().equals(PairingCode.current(lan)));
        assertTrue(relay.qrUrl().equals(PairingCode.current(relay)));
    }

    @Test
    public void scannerReadsDifficultPatternsOnScreenAndOnExport() throws Exception {
        // Fixed synthetic inputs exercise patterns that had fooled the normal finder detector.
        java.util.Random random = new java.util.Random(4127L);
        for (int i = 0; i <= 62; i++) {
            String address = "ws://127.0.0.1:" + (10000 + random.nextInt(50000)) + "/"
                    + new java.util.UUID(random.nextLong(), random.nextLong());
            // 2 and 16 also trigger UPC-E false positives in general barcode readers.
            if (i != 1 && i != 2 && i != 16 && i != 29 && i != 36 && i != 52 && i != 62) continue;
            for (String text : new String[]{PREFIX + address, DeviceLink.Snapshot.waiting(address).qrUrl()}) {
                BitMatrix modules = PairingQr.modules(text);
                for (int scale = 2; scale <= 6; scale++) checkImage(modules, scale, text);
                checkImage(PairingQr.forExport(text), 1, text);
            }
        }
    }

    private static void checkImage(BitMatrix matrix, int scale, String expected) throws Exception {
        int width = matrix.getWidth() * scale;
        int[] pixels = new int[width * width];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = matrix.get(i % width / scale, i / width / scale) ? 0xFF000000 : 0xFFFFFFFF;
        }
        RGBLuminanceSource source = new RGBLuminanceSource(width, width, pixels);
        BinaryBitmap image = new BinaryBitmap(new HybridBinarizer(source));
        assertTrue(expected.equals(new MultiFormatReader().decode(image).getText()));
    }
}
