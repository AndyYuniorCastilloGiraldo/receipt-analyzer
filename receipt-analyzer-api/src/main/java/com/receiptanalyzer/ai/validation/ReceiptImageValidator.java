package com.receiptanalyzer.ai.validation;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

import javax.imageio.ImageIO;
import javax.imageio.IIOImage;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.receiptanalyzer.shared.exception.BusinessException;

@Component
public class ReceiptImageValidator {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReceiptImageValidator.class);

    public static final long MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024;
    public static final int MAX_IMAGE_DIMENSION = 1600;
    private static final long MAX_IMAGE_PIXELS = 40_000_000L;
    private static final int SMALL_IMAGE_FAST_PATH_BYTES = 500 * 1024;
    private static final int COMPRESS_IF_LARGER_THAN_BYTES = 1024 * 1024;
    private static final Set<String> SUPPORTED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    public ValidatedReceiptImage validate(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new BusinessException("Receipt image must not be empty.", HttpStatus.BAD_REQUEST);
        }
        if (image.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new BusinessException("Receipt image must not exceed 10 MB.", HttpStatus.PAYLOAD_TOO_LARGE);
        }

        byte[] bytes;
        long readStartedAt = System.nanoTime();
        try {
            bytes = image.getBytes();
        } catch (IOException exception) {
            LOGGER.info(
                    "receipt.image.multipart_read.completed outcome=failure elapsed_ms={}",
                    (System.nanoTime() - readStartedAt) / 1_000_000);
            throw new BusinessException("Receipt image could not be read.", HttpStatus.BAD_REQUEST);
        }
        LOGGER.info(
                "receipt.image.multipart_read.completed outcome=success elapsed_ms={} source_bytes={}",
                (System.nanoTime() - readStartedAt) / 1_000_000,
                bytes.length);

        return validate(bytes, image.getContentType());
    }

    public ValidatedReceiptImage validate(byte[] bytes, String contentType) {
        if (bytes == null || bytes.length == 0) {
            throw new BusinessException("Receipt image must not be empty.", HttpStatus.BAD_REQUEST);
        }
        if (bytes.length > MAX_IMAGE_SIZE_BYTES) {
            throw new BusinessException("Receipt image must not exceed 10 MB.", HttpStatus.PAYLOAD_TOO_LARGE);
        }

        long validationStartedAt = System.nanoTime();
        boolean valid = false;
        String detectedType;
        try {
            detectedType = detectContentType(bytes);
            String declaredType = normalizeContentType(contentType);
            if (!SUPPORTED_TYPES.contains(declaredType) || !declaredType.equals(detectedType)) {
                throw new BusinessException(
                        "Image content must match the declared JPEG, PNG, or WebP content type.",
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE);
            }
            valid = true;
        } finally {
            LOGGER.info(
                    "receipt.image.content_validation.completed outcome={} elapsed_ms={} source_bytes={}",
                    valid ? "success" : "failure",
                    (System.nanoTime() - validationStartedAt) / 1_000_000,
                    bytes.length);
        }
        return optimizeImage(bytes, detectedType);
    }

    private String detectContentType(byte[] bytes) {
        if (isPng(bytes)) {
            return "image/png";
        }
        if (isJpeg(bytes)) {
            return "image/jpeg";
        }
        if (isWebp(bytes)) {
            validateWebpContainer(bytes);
            return "image/webp";
        }
        throw new BusinessException(
                "Only valid JPEG, PNG, and WebP receipt images are supported.",
                HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    private ValidatedReceiptImage optimizeImage(byte[] bytes, String type) {
        long processingStartedAt = System.nanoTime();
        long decodeMillis = 0;
        long resizeMillis = 0;
        long encodeMillis = 0;
        int width = 0;
        int height = 0;
        int outputBytes = 0;
        boolean successful = false;
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) {
                throw invalidImage(type);
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw invalidImage(type);
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(input, false, true);
                width = reader.getWidth(0);
                height = reader.getHeight(0);
                validateDimensions(width, height);

                if (bytes.length <= SMALL_IMAGE_FAST_PATH_BYTES
                        && Math.max(width, height) <= MAX_IMAGE_DIMENSION) {
                    outputBytes = bytes.length;
                    successful = true;
                    return new ValidatedReceiptImage(bytes, type);
                }

                long decodeStartedAt = System.nanoTime();
                BufferedImage decoded = reader.read(0);
                if (decoded == null) {
                    throw invalidImage(type);
                }
                decodeMillis = (System.nanoTime() - decodeStartedAt) / 1_000_000;

                long resizeStartedAt = System.nanoTime();
                BufferedImage optimized = resizeIfNeeded(decoded);
                boolean resized = optimized != decoded;
                resizeMillis = (System.nanoTime() - resizeStartedAt) / 1_000_000;
                if (!resized && bytes.length <= COMPRESS_IF_LARGER_THAN_BYTES) {
                    outputBytes = bytes.length;
                    successful = true;
                    return new ValidatedReceiptImage(bytes, type);
                }
                long encodeStartedAt = System.nanoTime();
                byte[] encoded = encode(optimized, type);
                encodeMillis = (System.nanoTime() - encodeStartedAt) / 1_000_000;
                if (!resized && encoded.length >= bytes.length) {
                    outputBytes = bytes.length;
                    successful = true;
                    return new ValidatedReceiptImage(bytes, type);
                }
                outputBytes = encoded.length;
                successful = true;
                return new ValidatedReceiptImage(encoded, type);
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new BusinessException(
                    "Receipt image could not be decoded or optimized.",
                    HttpStatus.BAD_REQUEST);
        } finally {
            LOGGER.info(
                    "receipt.image.processing.completed outcome={} elapsed_ms={} decode_ms={} resize_ms={} encode_ms={} width={} height={} source_bytes={} output_bytes={}",
                    successful ? "success" : "failure",
                    (System.nanoTime() - processingStartedAt) / 1_000_000,
                    decodeMillis,
                    resizeMillis,
                    encodeMillis,
                    width,
                    height,
                    bytes.length,
                    outputBytes);
        }
    }

    private void validateDimensions(int width, int height) {
        if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
            throw new BusinessException(
                    "Receipt image dimensions are invalid or too large.",
                    HttpStatus.BAD_REQUEST);
        }
    }

    private BufferedImage resizeIfNeeded(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int largestDimension = Math.max(width, height);
        if (largestDimension <= MAX_IMAGE_DIMENSION) {
            return source;
        }

        double scale = (double) MAX_IMAGE_DIMENSION / largestDimension;
        int targetWidth = Math.max(1, (int) Math.round(width * scale));
        int targetHeight = Math.max(1, (int) Math.round(height * scale));
        int imageType = source.getColorModel().hasAlpha()
                ? BufferedImage.TYPE_INT_ARGB
                : BufferedImage.TYPE_INT_RGB;
        BufferedImage resized = new BufferedImage(targetWidth, targetHeight, imageType);
        Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return resized;
    }

    private byte[] encode(BufferedImage image, String type) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType(type);
        if (!writers.hasNext()) {
            throw new IOException("No image encoder is available for " + type);
        }

        ImageWriter writer = writers.next();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream imageOutput = new MemoryCacheImageOutputStream(output)) {
            writer.setOutput(imageOutput);
            ImageWriteParam parameters = writer.getDefaultWriteParam();
            if (parameters.canWriteCompressed()) {
                parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                String[] compressionTypes = parameters.getCompressionTypes();
                if (compressionTypes != null && compressionTypes.length > 0) {
                    parameters.setCompressionType(compressionTypes[0]);
                }
                parameters.setCompressionQuality(compressionQuality(type));
            }
            writer.write(null, new IIOImage(image, null, null), parameters);
            imageOutput.flush();
            return output.toByteArray();
        } finally {
            writer.dispose();
        }
    }

    private float compressionQuality(String type) {
        return switch (type) {
            case "image/jpeg" -> 0.92f;
            case "image/webp" -> 0.95f;
            default -> 0.75f;
        };
    }

    private void validateWebpContainer(byte[] bytes) {
        if (bytes.length < 20) {
            throw invalidImage("image/webp");
        }
        long riffSize = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, 4, 4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .getInt());
        if (riffSize + 8 != bytes.length) {
            throw invalidImage("image/webp");
        }

        int chunkOffset = 12;
        boolean hasImageData = false;
        while (chunkOffset < bytes.length) {
            if (chunkOffset + 8 > bytes.length) {
                throw invalidImage("image/webp");
            }
            String chunkType = ascii(bytes, chunkOffset, 4);
            long chunkSize = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, chunkOffset + 4, 4)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .getInt());
            long dataOffset = (long) chunkOffset + 8;
            long nextOffset = dataOffset + chunkSize + (chunkSize & 1);
            if (nextOffset > bytes.length) {
                throw invalidImage("image/webp");
            }

            int payloadOffset = chunkOffset + 8;
            if ("VP8 ".equals(chunkType)) {
                if (chunkSize < 10
                        || bytes[payloadOffset + 3] != (byte) 0x9D
                        || bytes[payloadOffset + 4] != 0x01
                        || bytes[payloadOffset + 5] != 0x2A) {
                    throw invalidImage("image/webp");
                }
                hasImageData = true;
            } else if ("VP8L".equals(chunkType)) {
                if (chunkSize < 5 || bytes[payloadOffset] != 0x2F) {
                    throw invalidImage("image/webp");
                }
                hasImageData = true;
            } else if ("VP8X".equals(chunkType) && chunkSize < 10) {
                throw invalidImage("image/webp");
            }
            chunkOffset = (int) nextOffset;
        }
        if (!hasImageData) {
            throw invalidImage("image/webp");
        }
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        int parameterIndex = contentType.indexOf(';');
        String mediaType = parameterIndex >= 0 ? contentType.substring(0, parameterIndex) : contentType;
        return mediaType.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isPng(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 'P'
                && bytes[2] == 'N'
                && bytes[3] == 'G'
                && (bytes[4] & 0xFF) == 0x0D
                && (bytes[5] & 0xFF) == 0x0A
                && (bytes[6] & 0xFF) == 0x1A
                && (bytes[7] & 0xFF) == 0x0A;
    }

    private boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    private boolean isWebp(byte[] bytes) {
        return bytes.length >= 12 && hasAscii(bytes, 0, "RIFF") && hasAscii(bytes, 8, "WEBP");
    }

    private boolean hasAscii(byte[] bytes, int offset, String value) {
        return offset >= 0 && offset + value.length() <= bytes.length && ascii(bytes, offset, value.length())
                .equals(value);
    }

    private String ascii(byte[] bytes, int offset, int length) {
        return new String(bytes, offset, length, java.nio.charset.StandardCharsets.US_ASCII);
    }

    private BusinessException invalidImage(String type) {
        return new BusinessException("The uploaded " + type + " file is not a valid image.", HttpStatus.BAD_REQUEST);
    }
}
