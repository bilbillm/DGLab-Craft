package com.lumoren.dglabcraft.util;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PairingCodeTest {
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {124, 176, 400})
    void pairingCodeRoundTripsAtGameDisplaySizes(int side) throws Exception {
        String url = "https://www.dungeon-lab.com/app-download.php#DGLAB-SOCKET#wss%3A%2F%2Fws.dungeon-lab.cn%2F01234567-abcd-abcd-abcd-012345678901";
        var matrix = side == 400 ? QRCodeGenerator.createMatrix(url) : PairingQr.modules(url);
        if (side != 400) side = (side / matrix.getWidth()) * matrix.getWidth();
        int[] pixels = new int[side * side];
        for (int y = 0; y < side; y++) for (int x = 0; x < side; x++) {
            pixels[y * side + x] = matrix.get((2*x+1)*matrix.getWidth()/(2*side), (2*y+1)*matrix.getHeight()/(2*side)) ? 0xFF000000 : 0xFFFFFFFF;
        }
        var source = new RGBLuminanceSource(side, side, pixels);
        assertEquals(url, new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText());
    }
}
