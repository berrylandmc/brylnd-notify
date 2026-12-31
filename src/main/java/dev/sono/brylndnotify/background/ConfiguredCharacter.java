package dev.sono.brylndnotify.background;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public final class ConfiguredCharacter {

    private final char character;
    private final File imageFile;
    private final int ascent;
    private final int height;
    private float advance;

    private static char nextChar = '\uD001';

    public static char getAndIncrease() {
        return nextChar++;
    }

    public static void reset(char initial) {
        nextChar = initial;
    }

    public static ConfiguredCharacter create(File imageFile, int ascent, int height) {
        return new ConfiguredCharacter(getAndIncrease(), imageFile, ascent, height);
    }

    public ConfiguredCharacter(char character, File imageFile, int ascent, int height) {
        this.character = character;
        this.imageFile = imageFile;
        this.ascent = ascent;
        this.height = height;
        if (this.ascent > this.height) {
            // ascent higher than height; ignore
        }
        try {
            BufferedImage bufferedImage = ImageIO.read(imageFile);
            int imageHeight = bufferedImage.getHeight();
            int imageWidth = bufferedImage.getWidth();
            float scale = (float) height / imageHeight;
            int i;
            outer:
            for (i = imageWidth - 1; i >= 0; --i) {
                for (int k = 0; k < imageHeight; ++k) {
                    int rgb = bufferedImage.getRGB(i, k);
                    int alpha = (rgb >> 24) & 0xff;
                    if (alpha != 0) {
                        break outer;
                    }
                }
            }
            advance = (float) Math.round((i + 1) * scale) + 1f;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load " + imageFile.toPath(), e);
        }
    }

    public ConfiguredCharacter(char character, File imageFile, int ascent, int height, float advance) {
        this.character = character;
        this.imageFile = imageFile;
        this.ascent = ascent;
        this.height = height;
        this.advance = advance;
    }

    public char character() { return character; }
    public File imageFile() { return imageFile; }
    public int ascent() { return ascent; }
    public int height() { return height; }
    public float advance() { return advance; }
}