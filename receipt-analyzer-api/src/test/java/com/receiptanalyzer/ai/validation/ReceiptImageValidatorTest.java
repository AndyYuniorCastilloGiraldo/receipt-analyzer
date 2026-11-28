package com.receiptanalyzer.ai.validation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import javax.imageio.IIOImage;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.receiptanalyzer.shared.exception.BusinessException;

class ReceiptImageValidatorTest {

    private final ReceiptImageValidator validator = new ReceiptImageValidator();

    @Test
    void acceptsDecodablePngBasedOnItsContent() throws IOException {
        byte[] png = createPng();
        var image = new MockMultipartFile("image", "receipt.png", "image/png", png);

        ValidatedReceiptImage result = validator.validate(image);

        assertEquals("image/png", result.contentType());
        assertArrayEquals(png, result.bytes());
        assertEquals(1, ImageIO.read(new java.io.ByteArrayInputStream(result.bytes())).getWidth());
    }

    @Test
    void acceptsValidJpegThroughByteArrayValidation() throws IOException {
        byte[] jpeg = encodeImage(new BufferedImage(12, 8, BufferedImage.TYPE_INT_RGB), "image/jpeg");

        ValidatedReceiptImage result = validator.validate(jpeg, "image/jpeg");

        assertEquals("image/jpeg", result.contentType());
        assertArrayEquals(jpeg, result.bytes());
        assertEquals(12, ImageIO.read(new java.io.ByteArrayInputStream(result.bytes())).getWidth());
    }

    @Test
    void acceptsValidPngThroughByteArrayValidation() throws IOException {
        byte[] png = createPng();

        ValidatedReceiptImage result = validator.validate(png, "image/png");

        assertEquals("image/png", result.contentType());
        assertEquals(1, ImageIO.read(new java.io.ByteArrayInputStream(result.bytes())).getHeight());
    }

    @Test
    void acceptsAndOptimizesWebpImage() throws IOException {
        byte[] webp = encodeImage(new BufferedImage(2000, 1000, BufferedImage.TYPE_INT_RGB), "image/webp");
        var image = new MockMultipartFile("image", "receipt.webp", "image/webp", webp);

        ValidatedReceiptImage result = validator.validate(image);
        BufferedImage optimized = ImageIO.read(new java.io.ByteArrayInputStream(result.bytes()));

        assertEquals("image/webp", result.contentType());
        assertEquals(1600, optimized.getWidth());
        assertEquals(800, optimized.getHeight());
        assertTrue(result.bytes().length < webp.length);
    }

    @Test
    void rejectsEmptyImage() {
        var image = new MockMultipartFile("image", "empty.png", "image/png", new byte[0]);

        assertThrows(BusinessException.class, () -> validator.validate(image));
    }

    @Test
    void rejectsUnsupportedContentEvenWhenDeclaredAsPng() {
        var image = new MockMultipartFile(
                "image",
                "receipt.pdf",
                "image/png",
                "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));

        assertThrows(BusinessException.class, () -> validator.validate(image));
    }

    @Test
    void rejectsPngHeaderWithInvalidImagePayload() {
        byte[] spoofedPng = {
                (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A,
                0, 0, 0, 0
        };
        var image = new MockMultipartFile("image", "receipt.png", "image/png", spoofedPng);

        assertThrows(BusinessException.class, () -> validator.validate(image));
    }

    @Test
    void rejectsDamagedJpegThroughByteArrayValidation() {
        byte[] damagedJpeg = {
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x01, 0x02
        };

        assertThrows(BusinessException.class, () -> validator.validate(damagedJpeg, "image/jpeg"));
    }

    @Test
    void rejectsMimeTypeThatDoesNotMatchImageContent() throws IOException {
        var image = new MockMultipartFile("image", "receipt.jpg", "image/jpeg", createPng());

        assertThrows(BusinessException.class, () -> validator.validate(image));
    }

    @Test
    void rejectsMimeSpoofingThroughByteArrayValidation() throws IOException {
        byte[] png = createPng();

        assertThrows(BusinessException.class, () -> validator.validate(png, "image/jpeg"));
    }

    @Test
    void rejectsImagesOverTenMegabytes() {
        byte[] oversized = new byte[(int) ReceiptImageValidator.MAX_IMAGE_SIZE_BYTES + 1];
        var image = new MockMultipartFile("image", "large.png", "image/png", oversized);

        assertThrows(BusinessException.class, () -> validator.validate(image));
    }

    @Test
    void rejectsOversizedByteArrayBeforeTryingToDecodeIt() {
        byte[] oversized = new byte[(int) ReceiptImageValidator.MAX_IMAGE_SIZE_BYTES + 1];

        assertThrows(BusinessException.class, () -> validator.validate(oversized, "image/png"));
    }

    @Test
    void rejectsImageDimensionsAboveAllowedPixelLimit() throws IOException {
        byte[] pngWithOversizedDimensions = createPngHeader(7000, 6000);

        assertThrows(
                BusinessException.class,
                () -> validator.validate(pngWithOversizedDimensions, "image/png"));
    }

    @Test
    void resizesLargePngToMaximumDimensionAndPreservesAspectRatio() throws IOException {
        byte[] png = encodeImage(new BufferedImage(2400, 1200, BufferedImage.TYPE_INT_RGB), "image/png");
        var image = new MockMultipartFile("image", "large.png", "image/png", png);

        ValidatedReceiptImage result = validator.validate(image);
        BufferedImage optimized = ImageIO.read(new java.io.ByteArrayInputStream(result.bytes()));

        assertEquals("image/png", result.contentType());
        assertEquals(1600, optimized.getWidth());
        assertEquals(800, optimized.getHeight());
    }

    @Test
    void resizesLargeJpegToMaximumDimension() throws IOException {
        byte[] jpeg = encodeImage(new BufferedImage(1800, 2400, BufferedImage.TYPE_INT_RGB), "image/jpeg");
        var image = new MockMultipartFile("image", "large.jpg", "image/jpeg", jpeg);

        ValidatedReceiptImage result = validator.validate(image);
        BufferedImage optimized = ImageIO.read(new java.io.ByteArrayInputStream(result.bytes()));

        assertEquals("image/jpeg", result.contentType());
        assertEquals(1200, optimized.getWidth());
        assertEquals(1600, optimized.getHeight());
    }

    private byte[] createPng() throws IOException {
        return encodeImage(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "image/png");
    }

    private byte[] createPngHeader(int width, int height) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.write(new byte[] {
                    (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A
            });
            byte[] ihdr = ByteBuffer.allocate(13)
                    .putInt(width)
                    .putInt(height)
                    .put((byte) 8)
                    .put((byte) 2)
                    .put((byte) 0)
                    .put((byte) 0)
                    .put((byte) 0)
                    .array();
            writePngChunk(output, "IHDR", ihdr);
            writePngChunk(output, "IEND", new byte[0]);
        }
        return bytes.toByteArray();
    }

    private void writePngChunk(DataOutputStream output, String type, byte[] data) throws IOException {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        output.writeInt(data.length);
        output.write(typeBytes);
        output.write(data);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        output.writeInt((int) crc.getValue());
    }

    private byte[] encodeImage(BufferedImage image, String contentType) throws IOException {
        var writers = ImageIO.getImageWritersByMIMEType(contentType);
        if (!writers.hasNext()) {
            throw new IOException("No image writer for " + contentType);
        }
        ImageWriter writer = writers.next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream output = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(output);
            ImageWriteParam parameters = writer.getDefaultWriteParam();
            if (parameters.canWriteCompressed()) {
                parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                String[] compressionTypes = parameters.getCompressionTypes();
                if (compressionTypes != null && compressionTypes.length > 0) {
                    parameters.setCompressionType(compressionTypes[0]);
                }
                parameters.setCompressionQuality(0.95f);
            }
            writer.write(null, new IIOImage(image, null, null), parameters);
            output.flush();
            return bytes.toByteArray();
        } finally {
            writer.dispose();
        }
    }
}
