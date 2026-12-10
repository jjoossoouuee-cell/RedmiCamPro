package br.com.cosmocamera;

final class SkyStack {
    final int width, height;
    final int[] reference;
    private final int[] red, green, blue;
    private final byte[] counts;
    int accepted = 1;

    SkyStack(int[] reference, int width, int height) {
        this.width = width;
        this.height = height;
        this.reference = reference;
        red = new int[reference.length];
        green = new int[reference.length];
        blue = new int[reference.length];
        counts = new byte[reference.length];
        accumulate(reference, 0, 0);
    }

    boolean add(int[] pixels) {
        // Compare small patches around actual bright points from the first frame.
        int[] points = new int[80];
        int count = 0;
        for (int y = 22; y < height - 22 && count < points.length; y += 20) {
            for (int x = 22; x < width - 22 && count < points.length; x += 20) {
                int strongest = 0, position = 0;
                for (int j = 0; j < 6; j++) for (int i = 0; i < 6; i++) {
                    int p = (y + j) * width + x + i;
                    int g = contrast(reference, p);
                    if (g > strongest) { strongest = g; position = p; }
                }
                if (strongest >= 10) points[count++] = position;
            }
        }
        if (count < 5) {
            accumulate(pixels, 0, 0);
        } else {
            int best = Integer.MAX_VALUE, dx = 0, dy = 0;
            for (int y = -12; y <= 12; y++) for (int x = -12; x <= 12; x++) {
                int error = 0;
                for (int k = 0; k < count; k++) {
                    int p = points[k];
                    error += Math.min(80, Math.abs(contrast(reference, p)
                            - contrast(pixels, p + y * width + x)));
                }
                error = error * 8 + Math.abs(x) + Math.abs(y);
                if (error < best) { best = error; dx = x; dy = y; }
            }
            if (best > count * 130 || Math.abs(dx) == 12 || Math.abs(dy) == 12) return false;
            accumulate(pixels, dx, dy);
        }
        accepted++;
        return true;
    }

    private int contrast(int[] pixels, int p) {
        return light(pixels[p]) - (light(pixels[p - 2]) + light(pixels[p + 2])
                + light(pixels[p - 2 * width]) + light(pixels[p + 2 * width])) / 4;
    }

    private static int light(int p) {
        return ((p >> 16 & 255) * 77 + (p >> 8 & 255) * 150 + (p & 255) * 29) >> 8;
    }

    private void accumulate(int[] pixels, int dx, int dy) {
        for (int y = Math.max(0, -dy); y < Math.min(height, height - dy); y++) {
            for (int x = Math.max(0, -dx); x < Math.min(width, width - dx); x++) {
                int i = y * width + x;
                int p = pixels[i + dy * width + dx];
                red[i] += p >> 16 & 255;
                green[i] += p >> 8 & 255;
                blue[i] += p & 255;
                counts[i]++;
            }
        }
    }

    int[] finish() {
        int[] pixels = new int[reference.length];
        for (int i = 0; i < pixels.length; i++) {
            int n = counts[i];
            pixels[i] = 0xff000000 | ((red[i] + n / 2) / n << 16)
                    | ((green[i] + n / 2) / n << 8) | (blue[i] + n / 2) / n;
        }
        return pixels;
    }
}
