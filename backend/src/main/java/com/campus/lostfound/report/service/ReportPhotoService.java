package com.campus.lostfound.report.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportPhotoService {
    private static final int MAX_DIMENSION = 1600;
    private static final long MAX_PIXELS = 40_000_000L;
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    public List<byte[]> prepare(List<MultipartFile> files) {
        List<byte[]> images = new ArrayList<>();
        if (files == null) return images;
        for (MultipartFile file : files) {
            if (file.isEmpty() || file.getSize() > MAX_FILE_SIZE) throw invalid("每张图片须小于10MB");
            images.add(convert(file));
        }
        return images;
    }

    private byte[] convert(MultipartFile file) {
        try (var stream = file.getInputStream();
                ImageInputStream imageStream = ImageIO.createImageInputStream(stream)) {
            if (imageStream == null) throw invalid("图片格式无效");
            var readers = ImageIO.getImageReaders(imageStream);
            if (!readers.hasNext()) throw invalid("仅支持 JPEG、PNG 图片");
            var reader = readers.next();
            try {
                reader.setInput(imageStream, true, true);
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("JPEG") && !format.equalsIgnoreCase("PNG"))
                    throw invalid("仅支持 JPEG、PNG 图片");
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_PIXELS)
                    throw invalid("图片尺寸过大");
                BufferedImage original = reader.read(0);
                double scale = Math.min(1.0, (double) MAX_DIMENSION / Math.max(width, height));
                BufferedImage image =
                        new BufferedImage(
                                Math.max(1, (int) (width * scale)),
                                Math.max(1, (int) (height * scale)),
                                BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                try {
                    g.setColor(Color.WHITE);
                    g.fillRect(0, 0, image.getWidth(), image.getHeight());
                    g.setRenderingHint(
                            RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(original, 0, 0, image.getWidth(), image.getHeight(), null);
                } finally {
                    g.dispose();
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                if (!ImageIO.write(image, "JPEG", out)) throw invalid("图片处理失败");
                return out.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw invalid("图片读取失败，请重新选择图片");
        }
    }

    private ResponseStatusException invalid(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }
}
