package com.dssc.service.impl;

import com.dssc.service.ImageStorageService;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

/**
 * Default {@link ImageStorageService}.
 *
 * Storage layout (persistent, outside MySQL):
 *   DSSCReserve/images/classrooms/classroom-<uuid>.png
 *   DSSCReserve/images/equipment/equipment-<uuid>.png
 *
 * The database receives only the relative path. The folder is resolved from
 * -Ddssc.images.dir, then DSSC_IMAGES_DIR, then <user.home>/DSSCReserve/images,
 * so the same build keeps working after a restart on the same machine.
 *
 * Formats: JavaFX display formats (PNG/JPEG/BMP/GIF) are stored as-is when no
 * resizing is needed. All other formats decoded by ImageIO + the TwelveMonkeys
 * plugins (WebP, TIFF) are normalised to PNG. HEIC, AVIF and SVG are not
 * decodable by this stack; they are rejected with a clear English message.
 */
public class ImageStorageServiceImpl implements ImageStorageService {

    private static final int MAX_DIMENSION = 1600;
    private static final long MAX_FILE_BYTES = 20L * 1024 * 1024;

    private final File imagesRoot;
    private BufferedImage placeholderCache;

    public ImageStorageServiceImpl() {
        this.imagesRoot = resolveImagesRoot();
        ImageIO.scanForPlugins(); // loads TwelveMonkeys plugins when present
    }

    private static File resolveImagesRoot() {
        String configured = System.getProperty("dssc.images.dir");
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("DSSC_IMAGES_DIR");
        }
        if (configured != null && !configured.isBlank()) {
            return new File(configured);
        }
        return new File(System.getProperty("user.home"), "DSSCReserve/images");
    }

    @Override
    public File getCategoryDirectory(String category) {
        String folder = "equipment".equalsIgnoreCase(category) ? "equipment" : "classrooms";
        File directory = new File(imagesRoot, folder);
        if (!directory.exists() && !directory.mkdirs()) {
            System.err.println("Unable to create image directory: " + directory);
        }
        return directory;
    }

    // ------------------------------------------------------------------
    // SAVE
    // ------------------------------------------------------------------

    @Override
    public String saveImage(File sourceFile, String category)
            throws ImageStorageException {

        if (sourceFile == null || !sourceFile.isFile()) {
            throw new ImageStorageException("Please choose an image file to upload.");
        }
        if (sourceFile.length() > MAX_FILE_BYTES) {
            throw new ImageStorageException("The image is too large. Please choose a file smaller than 20 MB.");
        }

        BufferedImage decoded;
        String format;
        try (ImageInputStream input = ImageIO.createImageInputStream(sourceFile)) {
            if (input == null) {
                throw new ImageStorageException("The selected file is not a readable image.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new ImageStorageException(
                        "Unsupported or corrupted image. Use PNG, JPG, JPEG, BMP, GIF, WebP or TIFF.");
            }
            ImageReader reader = readers.next();
            format = reader.getFormatName().toLowerCase(Locale.ROOT);
            reader.setInput(input, true, true);
            decoded = reader.read(0);
            reader.dispose();
        } catch (IOException | RuntimeException exception) {
            throw new ImageStorageException(
                    "Unsupported or corrupted image. Use PNG, JPG, JPEG, BMP, GIF, WebP or TIFF.", exception);
        }

        if (decoded == null || decoded.getWidth() <= 0 || decoded.getHeight() <= 0) {
            throw new ImageStorageException("The selected image could not be read.");
        }

        // Proportional downscale only: no cropping, no stretching.
        boolean resized = false;
        int width = decoded.getWidth();
        int height = decoded.getHeight();
        if (width > MAX_DIMENSION || height > MAX_DIMENSION) {
            double scale = Math.min((double) MAX_DIMENSION / width, (double) MAX_DIMENSION / height);
            int targetWidth = Math.max(1, (int) Math.round(width * scale));
            int targetHeight = Math.max(1, (int) Math.round(height * scale));
            decoded = scale(decoded, targetWidth, targetHeight);
            resized = true;
        }

        boolean javafxFormat = switch (format) {
            case "png", "jpeg", "jpg", "bmp", "gif" -> true;
            default -> false;
        };

        File directory = getCategoryDirectory(category);
        String baseName = ("equipment".equalsIgnoreCase(category) ? "equipment-" : "classroom-")
                + UUID.randomUUID();

        try {
            if (javafxFormat && !resized) {
                String extension = "jpg".equals(format) ? "jpg" : format;
                File target = new File(directory, baseName + "." + extension);
                java.nio.file.Files.copy(sourceFile.toPath(), target.toPath());
                return relativePath(target);
            }
            File target = new File(directory, baseName + ".png");
            writePng(decoded, target);
            return relativePath(target);
        } catch (IOException exception) {
            throw new ImageStorageException("Failed to save the image file. Please try again.", exception);
        }
    }

    private BufferedImage scale(BufferedImage source, int width, int height) {
        int type = source.getColorModel().hasAlpha()
                ? BufferedImage.TYPE_INT_ARGB
                : BufferedImage.TYPE_INT_RGB;
        BufferedImage target = new BufferedImage(width, height, type);
        Graphics2D graphics = target.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        return target;
    }

    private void writePng(BufferedImage image, File target) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("png");
        if (!writers.hasNext()) {
            if (!ImageIO.write(image, "png", target)) {
                throw new IOException("No PNG encoder is available.");
            }
            return;
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(target)) {
            writer.setOutput(output);
            ImageWriteParam parameters = writer.getDefaultWriteParam();
            writer.write(null, new IIOImage(image, null, null), parameters);
        } finally {
            writer.dispose();
        }
    }

    /** Converts an absolute file path into the relative path stored in MySQL. */
    private String relativePath(File target) throws IOException {
        String rootPath = imagesRoot.getCanonicalFile().toPath().toString();
        String targetPath = target.getCanonicalFile().toPath().toString();
        String relative = targetPath;
        if (targetPath.startsWith(rootPath)) {
            relative = targetPath.substring(rootPath.length());
            relative = relative.replace(File.separatorChar, '/');
            if (relative.startsWith("/")) {
                relative = relative.substring(1);
            }
        }
        return "images/" + relative;
    }

    // ------------------------------------------------------------------
    // LOAD / DELETE
    // ------------------------------------------------------------------

    @Override
    public Image loadImage(String storedPath) {
        File file = resolveImageFile(storedPath);
        if (file == null) {
            return null;
        }
        try {
            Image image = new Image(file.toURI().toString(), false);
            return image.isError() ? null : image;
        } catch (RuntimeException exception) {
            System.err.println("Failed to load image: " + storedPath);
            return null;
        }
    }

    /**
     * Accepts a relative path ("images/classrooms/x.png"), a legacy
     * "/images/..." path, an absolute path or a classpath resource.
     * Used by every screen that displays a classroom or equipment image.
     */
    public File resolveImageFile(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return null;
        }
        String cleaned = storedPath.trim().replace('\\', '/');

        File direct = new File(cleaned);
        if (direct.isAbsolute() && direct.isFile()) {
            return direct;
        }

        String withoutRootSlash = cleaned.startsWith("/") ? cleaned.substring(1) : cleaned;

        // Relative to the images root (most common case).
        File fromImages = new File(imagesRoot, stripImagesPrefix(withoutRootSlash));
        if (fromImages.isFile()) {
            return fromImages;
        }

        // Relative to the DSSCReserve folder that contains /images.
        File projectRoot = imagesRoot.getParentFile();
        if (projectRoot != null) {
            File fromProject = new File(projectRoot, withoutRootSlash);
            if (fromProject.isFile()) {
                return fromProject;
            }
        }

        // Bundled classpath resources (e.g. /com.dssc/images/Equipment.png).
        URL resource = getClass().getResource("/" + withoutRootSlash);
        if (resource != null && "file".equals(resource.getProtocol())) {
            try {
                return new File(resource.toURI());
            } catch (Exception ignored) {
                return null;
            }
        }
        InputStream stream = getClass().getResourceAsStream("/" + withoutRootSlash);
        if (stream != null) {
            try (InputStream ignored = stream) {
                File temporary = File.createTempFile("dssc-image-", ".png");
                temporary.deleteOnExit();
                java.nio.file.Files.copy(ignored, temporary.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                return temporary;
            } catch (IOException exception) {
                return null;
            }
        }
        return null;
    }

    private String stripImagesPrefix(String path) {
        return path.startsWith("images/") ? path.substring("images/".length()) : path;
    }

    @Override
    public void deleteImage(String storedPath) {
        File file = resolveImageFile(storedPath);
        if (file == null) {
            return;
        }
        // Only delete files that live inside the managed images folder.
        try {
            String root = imagesRoot.getCanonicalPath();
            String target = file.getCanonicalPath();
            if (target.startsWith(root) && !file.delete()) {
                System.err.println("Unable to delete image: " + target);
            }
        } catch (IOException exception) {
            System.err.println("Unable to delete image: " + storedPath);
        }
    }

    // ------------------------------------------------------------------
    // PLACEHOLDER
    // ------------------------------------------------------------------

    @Override
    public Image getPlaceholder() {
        if (placeholderCache == null) {
            BufferedImage image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            graphics.setColor(new Color(0xE8, 0xEF, 0xF7));
            graphics.fillRect(0, 0, 400, 300);
            graphics.setColor(new Color(0xC5, 0xD4, 0xE6));
            graphics.fillRoundRect(120, 90, 160, 110, 14, 14);
            graphics.setColor(new Color(0x112A46));
            graphics.fillRoundRect(140, 110, 120, 40, 6, 6);
            graphics.setColor(new Color(0x8FA7C2));
            for (int row = 0; row < 2; row++) {
                for (int column = 0; column < 3; column++) {
                    graphics.fillRect(140 + column * 45, 160 + row * 18, 30, 10);
                }
            }
            graphics.dispose();
            placeholderCache = image;
        }
        return SwingFXUtils.toFXImage(placeholderCache, null);
    }
}
