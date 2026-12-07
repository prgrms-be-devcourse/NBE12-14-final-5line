package com.outpick.domain.review.service;

import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Read only the orientation tag; no metadata is transferred to the displayed raster. */
final class PhotoOrientation {
    private PhotoOrientation() {}

    static int read(byte[] data, boolean png) {
        ByteBuffer input = ByteBuffer.wrap(data);
        if (png) {
            for (int at = 8; at <= data.length - 12;) {
                int size = input.getInt(at);
                if (size < 0 || size > data.length - at - 12) break;
                if (input.getInt(at + 4) == 0x65584966) return tiff(input, at + 8, size);
                at += 12 + size;
            }
        } else {
            int at = 2;
            while (at < data.length && (data[at++] & 255) == 255) {
                while (at < data.length && (data[at] & 255) == 255) at++;
                if (at >= data.length) break;
                int marker = data[at++] & 255;
                if (marker == 0xda || marker == 0xd9 || at > data.length - 2) break;
                int size = Short.toUnsignedInt(input.getShort(at));
                if (size < 2 || size > data.length - at) break;
                if (marker == 0xe1 && size >= 8 && input.getInt(at + 2) == 0x45786966
                        && input.getShort(at + 6) == 0) return tiff(input, at + 8, size - 8);
                at += size;
            }
        }
        return 1;
    }

    private static int tiff(ByteBuffer source, int start, int size) {
        if (size < 8) return 1;
        var tiff = source.slice(start, size);
        short endian = tiff.getShort(0);
        if (endian != 0x4949 && endian != 0x4d4d) return 1;
        if (endian == 0x4949) tiff.order(ByteOrder.LITTLE_ENDIAN);
        if (tiff.getShort(2) != 42) return 1;
        int ifd = tiff.getInt(4);
        if (ifd < 8 || ifd > size - 2) return 1;
        int count = Short.toUnsignedInt(tiff.getShort(ifd));
        if (count > (size - ifd - 2) / 12) return 1;
        for (int entry = ifd + 2; count-- > 0; entry += 12) {
            if (tiff.getShort(entry) == 274 && tiff.getShort(entry + 2) == 3 && tiff.getInt(entry + 4) == 1) {
                int value = tiff.getShort(entry + 8);
                return value >= 1 && value <= 8 ? value : 1;
            }
        }
        return 1;
    }

    static BufferedImage raster(BufferedImage source, int orientation) {
        int w = source.getWidth();
        int h = source.getHeight();
        var transform = switch (orientation) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, w, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, w, h);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, h);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, h, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, h, w);
            case 8 -> new AffineTransform(0, -1, 1, 0, 0, w);
            default -> new AffineTransform();
        };
        var clean = new BufferedImage(orientation >= 5 ? h : w, orientation >= 5 ? w : h,
                source.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        var graphics = clean.createGraphics();
        try {
            graphics.drawImage(source, transform, null);
        } finally {
            graphics.dispose();
        }
        return clean;
    }
}
