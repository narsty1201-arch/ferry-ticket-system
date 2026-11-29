package com.ferry.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.EnumMap;
import java.util.Map;

/** 船票二维码：短票码生成与 PNG 渲染，运行时不依赖外网。 */
public final class QrCodeUtil {

    /** 票码前缀，用于区分历史票码并便于识别。 */
    public static final String TOKEN_PREFIX = "FT1-";
    private static final char[] BASE32 = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
    private static final int TOKEN_BODY_LENGTH = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private QrCodeUtil() {
    }

    /** 生成不可猜测的票码，例如 FT1-7KQ2M9XZ4A5B6C7D。 */
    public static String newToken() {
        StringBuilder sb = new StringBuilder(TOKEN_PREFIX.length() + TOKEN_BODY_LENGTH);
        sb.append(TOKEN_PREFIX);
        for (int i = 0; i < TOKEN_BODY_LENGTH; i++) {
            sb.append(BASE32[RANDOM.nextInt(BASE32.length)]);
        }
        return sb.toString();
    }

    /** 把票码渲染为正方形 PNG，带标准静区，方便手机和扫码枪识别。 */
    public static byte[] toPng(String content, int size) throws IOException {
        String value = content == null ? "" : content.trim();
        if (value.isEmpty()) throw new IllegalArgumentException("二维码内容不能为空");
        int pixels = Math.max(160, Math.min(size, 800));
        Map<EncodeHintType, Object> hints = new EnumMap<EncodeHintType, Object>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 4);
        try {
            BitMatrix matrix = new QRCodeWriter().encode(
                    value, BarcodeFormat.QR_CODE, pixels, pixels, hints);
            int width = matrix.getWidth();
            int height = matrix.getHeight();
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    image.setRGB(x, y, matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (WriterException e) {
            throw new IOException("生成二维码失败", e);
        }
    }
}
