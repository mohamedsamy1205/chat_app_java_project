package com.websocket.websocket.service;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Iterator;
import java.util.UUID;

import javax.imageio.*;
import javax.imageio.stream.FileImageOutputStream;
import javax.imageio.stream.ImageInputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import net.coobird.thumbnailator.Thumbnails;

@Service
@RequiredArgsConstructor
public class ImageService {

    private final String BASE_DIR = "E:/uploads";
    private final String LINK = "http://localhost:8080/uploads";

    // =========================
    // UPLOAD (FIXED)
    // =========================
    public String uploadImage(MultipartFile file, String role, String username) throws IOException {

        BufferedImage original = readImageSafe(file.getInputStream());

        Path userDir = buildUserDir(role, username);
        Files.createDirectories(userDir);

        BufferedImage processed = processImage(original);

        boolean hasAlpha = processed.getColorModel().hasAlpha();
        String format = hasAlpha ? "png" : "jpg";

        String fileName = UUID.randomUUID() + "." + format;
        Path output = userDir.resolve(fileName);

        if (hasAlpha) {
            ImageIO.write(processed, "png", output.toFile());
        } else {
            writeJpeg(processed, output.toFile(), calculateQuality(processed));
        }

        return buildDbPath(role, username, fileName);
    }

    // =========================
    // 🔥 SAFE IMAGE READER (FIX BUG)
    // =========================
    private BufferedImage readImageSafe(InputStream input) throws IOException {

        try (ImageInputStream iis = ImageIO.createImageInputStream(input)) {

            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);

            if (!readers.hasNext()) {
                throw new IOException("No ImageReader found");
            }

            ImageReader reader = readers.next();
            reader.setInput(iis, true, true);

            BufferedImage image = reader.read(0);

            // Normalize (kills colorspace issues)
            BufferedImage safe = new BufferedImage(
                    image.getWidth(),
                    image.getHeight(),
                    image.getColorModel().hasAlpha()
                            ? BufferedImage.TYPE_INT_ARGB
                            : BufferedImage.TYPE_INT_RGB);

            Graphics2D g = safe.createGraphics();
            g.drawImage(image, 0, 0, null);
            g.dispose();

            return safe;
        }
    }

    // =========================
    // PROCESS IMAGE
    // =========================
    private BufferedImage processImage(BufferedImage original) throws IOException {

        BufferedImage resized = Thumbnails.of(original)
        .size(900, 900)
        .keepAspectRatio(true)
        .asBufferedImage();

        BufferedImage output = new BufferedImage(
                resized.getWidth(),
                resized.getHeight(),
                original.getColorModel().hasAlpha()
                        ? BufferedImage.TYPE_INT_ARGB
                        : BufferedImage.TYPE_INT_RGB);

        Graphics2D g = output.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setComposite(AlphaComposite.Src); // 🔥 keeps transparency

        g.drawImage(resized, 0, 0, null);
        g.dispose();

        return output;
    }

    // =========================
    // JPEG WRITER
    // =========================
    private void writeJpeg(BufferedImage image, File file, float quality) throws IOException {

        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();

        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);

        try (FileImageOutputStream out = new FileImageOutputStream(file)) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), param);
        }

        writer.dispose();
    }

    // =========================
    // QUALITY
    // =========================
    private float calculateQuality(BufferedImage img) {

        int pixels = img.getWidth() * img.getHeight();

        if (pixels > 2_000_000)
            return 0.60f;
        if (pixels > 1_000_000)
            return 0.70f;
        return 0.80f;
    }

    // =========================
    // PATHS
    // =========================
    private Path buildUserDir(String role, String username) {
        return Paths.get(BASE_DIR, role.toLowerCase(), username);
    }

    private String buildDbPath(String role, String username, String fileName) {
        return  LINK + "/" + role.toLowerCase() + "/" + username + "/" + fileName;
    }
}
