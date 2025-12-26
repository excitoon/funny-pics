package com.fun;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    private static final Path INPUT = Path.of("src", "main", "java", "com", "fun", "Main.java");
    private static final Path OUTPUT = Path.of("example.png");

    private static final int[] PAL = new int[]{
        rgb(0,0,0),
        rgb(255,0,0),
        rgb(0,255,0),
        rgb(0,0,255),
        rgb(255,255,0),
        rgb(255,0,255),
        rgb(0,255,255),
        rgb(255,255,255)
    };

    private static int rgb(int r, int g, int b) { return (0xff << 24) | (r << 16) | (g << 8) | b; }

    public static void main(String[] args) throws IOException {
        byte[] data = Files.readAllBytes(INPUT);
        int size = data.length;
        if (size > 0xffffff) throw new IllegalArgumentException("File too large (max 16,777,215 bytes)");

        int chunks = (size + 2) / 3;
        int logicalPixels = 8 + chunks * 8;

        int side = (int) Math.ceil(Math.sqrt(logicalPixels));
        int width = side, height = side;

        BufferedImage img = new BufferedImage(width * 2, height * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0,0,0,0));
        g.fillRect(0,0,img.getWidth(), img.getHeight());

        PixelWriter pw = (lx, ly, color) -> {
            int sx = lx * 2, sy = ly * 2;
            img.setRGB(sx, sy, color);
            img.setRGB(sx+1, sy, color);
            img.setRGB(sx, sy+1, color);
            img.setRGB(sx+1, sy+1, color);
        };

        int[] header = emit24(size);
        int idx = 0;
        for (int v : header) putPixel(pw, idx++, v, width);

        for (int i = 0; i < chunks; i++) {
            int b0 = (i*3 < size) ? (data[i*3] & 0xFF) : 0;
            int b1 = (i*3+1 < size) ? (data[i*3+1] & 0xFF) : 0;
            int b2 = (i*3+2 < size) ? (data[i*3+2] & 0xFF) : 0;
            int[] sym = emit24((b0 << 16) | (b1 << 8) | b2);
            for (int v : sym) putPixel(pw, idx++, v, width);
        }

        g.dispose();
        ImageIO.write(img, "png", OUTPUT.toFile());
        System.out.println("Wrote: " + OUTPUT + " (" + img.getWidth() + "x" + img.getHeight() + ")");
    }

    private static int[] emit24(int v24) {
        int[] out = new int[8];
        for (int i = 0; i < 8; i++) {
            out[i] = (v24 >> i * 3) & 0x7;
        }
        return out;
    }

    private static void putPixel(PixelWriter pw, int idx, int val3, int width) {
        int x = idx % width;
        int y = idx / width;
        pw.set(x, y, PAL[val3 & 0x7]);
    }

    @FunctionalInterface
    interface PixelWriter { void set(int x, int y, int argb); }
}
