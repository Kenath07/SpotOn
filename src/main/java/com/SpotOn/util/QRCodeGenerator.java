package com.SpotOn.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Utility class for generating QR codes on the server side This provides a
 * backup when client-side QR generation fails
 */
public class QRCodeGenerator {

    /**
     * Generate QR code as byte array (PNG format)
     *
     * @param text The text to encode in QR code
     * @param width Width of the QR code image
     * @param height Height of the QR code image
     * @return byte array of PNG image
     * @throws WriterException if QR code generation fails
     * @throws IOException if image creation fails
     */
    public static byte[] generateQRCodeImage(String text, int width, int height)
            throws WriterException, IOException {

        QRCodeWriter qrCodeWriter = new QRCodeWriter();

        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 2);

        BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, width, height, hints);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();

        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, width, height);
        graphics.setColor(Color.BLACK);

        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                if (bitMatrix.get(i, j)) {
                    graphics.fillRect(i, j, 1, 1);
                }
            }
        }

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ImageIO.write(image, "PNG", outputStream);

        graphics.dispose();

        return outputStream.toByteArray();
    }

    /**
     * Generate QR code with default size (300x300)
     *
     * @param text The text to encode in QR code
     * @return byte array of PNG image
     * @throws WriterException if QR code generation fails
     * @throws IOException if image creation fails
     */
    public static byte[] generateQRCodeImage(String text) throws WriterException, IOException {
        return generateQRCodeImage(text, 300, 300);
    }

    /**
     * Generate simple QR code data URL for direct embedding in HTML
     *
     * @param text The text to encode
     * @return Base64 data URL string
     */
    public static String generateQRCodeDataURL(String text) {
        try {
            byte[] imageBytes = generateQRCodeImage(text, 200, 200);
            String base64 = java.util.Base64.getEncoder().encodeToString(imageBytes);
            return "data:image/png;base64," + base64;
        } catch (Exception e) {
            System.err.println("Failed to generate QR code data URL: " + e.getMessage());
            return null;
        }
    }
}
