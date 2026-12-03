package com.example.adminapp.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.example.adminapp.models.Session;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.EnumMap;
import java.util.Map;

/**
 * Generates QR code bitmaps for Sessions using ZXing.
 */
public final class QrCodeUtils {

    private QrCodeUtils() {
        // Prevent instantiation
    }

    /**
     * Builds a clean, human-readable text payload encoding the session's key details.
     */
    public static String buildSessionQrPayload(Session session, String eventName) {
        if (session == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (ValidationUtils.isNotBlank(eventName)) {
            sb.append("Event: ").append(eventName.trim()).append('\n');
        }
        sb.append("Session ID: ").append(session.getSessionId()).append('\n');
        sb.append("Session: ").append(session.getName()).append('\n');
        sb.append("Time: ").append(session.getTime()).append('\n');
        sb.append("Type: ").append(session.getType()).append('\n');
        sb.append("Room: ").append(
                ValidationUtils.isNotBlank(session.getRoom()) ? session.getRoom() : "TBA"
        ).append('\n');
        sb.append("Speaker: ").append(
                ValidationUtils.isNotBlank(session.getSpeaker()) ? session.getSpeaker() : "TBA"
        );
        return sb.toString();
    }

    /**
     * Generates a square QR code Bitmap from the given text content.
     *
     * @param content  The string payload to encode.
     * @param sizePx   Width and height in pixels.
     * @return Rendered Bitmap, or null if encoding fails.
     */
    public static Bitmap generateQrBitmap(String content, int sizePx) {
        if (!ValidationUtils.isNotBlank(content) || sizePx <= 0) {
            return null;
        }
        QRCodeWriter writer = new QRCodeWriter();
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 4);

        try {
            BitMatrix bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            int width = bitMatrix.getWidth();
            int height = bitMatrix.getHeight();
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                int offset = y * width;
                for (int x = 0; x < width; x++) {
                    pixels[offset + x] = bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
            return bitmap;
        } catch (WriterException | IllegalArgumentException e) {
            return null;
        }
    }
}
