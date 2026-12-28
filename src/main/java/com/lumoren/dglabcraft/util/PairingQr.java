package com.lumoren.dglabcraft.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.Result;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.util.EnumMap;

/** Encodes only when a pairing code changes. No camera, files, logging or cached tokens. */
public final class PairingQr {
    private PairingQr() {}

    public static BitMatrix modules(String content) throws WriterException {
        return encode(content, 1, ErrorCorrectionLevel.M);
    }

    public static BitMatrix forExport(String content) throws WriterException {
        return encode(content, 400, ErrorCorrectionLevel.H);
    }

    private static BitMatrix encode(String content, int side, ErrorCorrectionLevel level) throws WriterException {
        EnumMap<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, level);
        hints.put(EncodeHintType.MARGIN, 4);
        QRCodeWriter writer = new QRCodeWriter();
        // Some valid data patterns confuse a scanner's finder detector. Keep the same payload
        // and try another standard QR mask only if the default fails a normal image read.
        for (int mask = -1; mask < 8; mask++) {
            if (mask >= 0) hints.put(EncodeHintType.QR_MASK_PATTERN, mask);
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, side, side, hints);
            if (side == 1 ? readableAtGuiScales(matrix, content) : reads(matrix, 1, content)) {
                return matrix;
            }
        }
        throw new WriterException("Could not verify the pairing image");
    }

    private static boolean readableAtGuiScales(BitMatrix matrix, String content) {
        for (int scale = 2; scale <= 6; scale++) {
            if (!reads(matrix, scale, content)) return false;
        }
        return true;
    }

    private static boolean reads(BitMatrix matrix, int scale, String content) {
        int width = matrix.getWidth() * scale;
        int[] pixels = new int[width * width];
        for (int y = 0; y < width; y++) {
            for (int x = 0; x < width; x++) {
                pixels[y * width + x] = matrix.get(x / scale, y / scale) ? 0xFF000000 : 0xFFFFFFFF;
            }
        }
        RGBLuminanceSource source = new RGBLuminanceSource(width, width, pixels);
        try {
            // Some general scanners recognize a one-dimensional barcode before they try QR.
            Result result = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(source)));
            return result.getBarcodeFormat() == BarcodeFormat.QR_CODE && content.equals(result.getText());
        } catch (ReaderException unreadable) {
            return false;
        }
    }
}
