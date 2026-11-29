package com.ferry;

import com.ferry.util.QrCodeUtil;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** 二维码必须能被标准解码器读回，保证手机和扫码枪可以识别。 */
public class QrCodeUtilTest {

    @Test
    public void renderedPngCanBeDecoded() throws Exception {
        String token = QrCodeUtil.newToken();
        byte[] png = QrCodeUtil.toPng(token, 320);
        assertTrue(png.length > 200);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        LuminanceSource source = new RGBLuminanceSource(width, height, pixels);
        Result result = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source)));
        assertEquals(token, result.getText());
    }

    @Test
    public void legacyPayloadCanAlsoBeEncoded() throws Exception {
        String payload = "FERRY-FD20261129123000123-88";
        byte[] png = QrCodeUtil.toPng(payload, 260);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        LuminanceSource source = new RGBLuminanceSource(width, height, pixels);
        Result result = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source)));
        assertEquals(payload, result.getText());
    }

    @Test(expected = IllegalArgumentException.class)
    public void blankContentIsRejected() throws Exception {
        QrCodeUtil.toPng("   ", 200);
    }
}
