package com.algorithmlx.dimore.client;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

public final class OreOverlay {
    private static final int HOST_COLOR_TOLERANCE = 14;

    private OreOverlay() {}

    public static BufferedImage read(InputStream input) throws IOException {
        var image = ImageIO.read(input);
        if (image == null || image.getHeight() != image.getWidth())
            throw new IOException("Expected a square block texture");
        return image;
    }

    public static byte[] layer(BufferedImage overlay, BufferedImage base) throws IOException {
        int size = Math.max(overlay.getWidth(), base.getWidth());
        var result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        var graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.drawImage(base, 0, 0, size, size, null);
            graphics.drawImage(overlay, 0, 0, size, size, null);
        } finally {
            graphics.dispose();
        }
        return encode(result);
    }

    public static byte[] compose(BufferedImage ore, BufferedImage host, BufferedImage base) throws IOException {
        int size = Math.max(ore.getWidth(), base.getWidth());
        var result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        var background = palette(host);
        int pixels = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int pixel = sample(ore, x, y, size);
                if ((pixel >>> 24) == 0 || isHost(pixel, background)) {
                    pixel = sample(base, x, y, size);
                } else {
                    pixels++;
                }
                result.setRGB(x, y, pixel);
            }
        }
        if (pixels == 0 || pixels == size * size)
            throw new IOException("Cannot separate ore from host");
        return encode(result);
    }

    private static byte[] encode(BufferedImage result) throws IOException {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(result, "png", bytes);
        return bytes.toByteArray();
    }

    private static boolean isHost(int pixel, Set<Integer> colors) {
        if (colors.contains(pixel)) return true;
        if (colors.size() > 256) return false;
        for (int color : colors) {
            if (close(pixel, color, 16) && close(pixel, color, 8) && close(pixel, color, 0)) return true;
        }
        return false;
    }

    private static boolean close(int a, int b, int shift) {
        return Math.abs(((a >> shift) & 255) - ((b >> shift) & 255)) <= HOST_COLOR_TOLERANCE;
    }

    private static int sample(BufferedImage image, int x, int y, int size) {
        int u = x * image.getWidth() / size;
        int v = y * image.getHeight() / size;
        if (image.getType() == BufferedImage.TYPE_BYTE_GRAY)
            return 0xff000000 | image.getRaster().getSample(u, v, 0) * 0x010101;
        return image.getRGB(u, v);
    }

    private static Set<Integer> palette(BufferedImage host) {
        var colors = new HashSet<Integer>();
        for (int y = 0; y < host.getHeight(); y++)
            for (int x = 0; x < host.getWidth(); x++)
                colors.add(sample(host, x, y, host.getWidth()));
        return colors;
    }
}
