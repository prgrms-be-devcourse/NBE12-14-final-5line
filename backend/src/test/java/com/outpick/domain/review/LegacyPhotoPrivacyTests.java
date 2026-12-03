package com.outpick.domain.review;

import com.outpick.domain.review.repository.ReviewPhotoStore;
import com.outpick.domain.review.service.ReviewPhotoService;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class LegacyPhotoPrivacyTests {
    @ParameterizedTest
    @ValueSource(strings = {"jpeg", "png"})
    void legacyDeliveryKeepsPixelsButDropsCameraAndTextMetadata(String format) throws Exception {
        var encoded = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), format, encoded);
        byte[] original = encoded.toByteArray();
        var bytes = new ByteArrayOutputStream();
        var data = new DataOutputStream(bytes);
        if (format.equals("jpeg")) {
            // Insert a syntactically valid TIFF ImageDescription in APP1, after JFIF APP0.
            int offset = 4 + ((original[4] & 255) << 8) + (original[5] & 255);
            data.write(original, 0, offset);
            var exif = new ByteArrayOutputStream();
            var tiff = new DataOutputStream(exif);
            tiff.writeBytes("Exif\0\0MM"); tiff.writeShort(42); tiff.writeInt(8);
            tiff.writeShort(2); tiff.writeShort(274); tiff.writeShort(3); tiff.writeInt(1);
            tiff.writeShort(6); tiff.writeShort(0); tiff.writeShort(0x010e); tiff.writeShort(2);
            tiff.writeInt(13); tiff.writeInt(38); tiff.writeInt(0); tiff.writeBytes("private-note\0");
            data.writeShort(0xffe1); data.writeShort(exif.size() + 2); exif.writeTo(data);
            data.write(original, offset, original.length - offset);
        } else {
            int offset = original.length - 12;
            data.write(original, 0, offset);
            byte[] chunk = "tEXtComment\0private-note".getBytes(StandardCharsets.ISO_8859_1);
            data.writeInt(chunk.length - 4); data.write(chunk);
            var crc = new CRC32(); crc.update(chunk); data.writeInt((int) crc.getValue());
            data.write(original, offset, 12);
        }
        var store = mock(ReviewPhotoStore.class);
        when(store.publicPhoto(1L)).thenReturn(new ReviewPhotoStore.PhotoBytes("image/" + format, bytes.toByteArray(), false));
        var service = new ReviewPhotoService(null, store, null);
        byte[] published = service.publicPhoto(1).bytes();
        assertThat(new String(published, StandardCharsets.ISO_8859_1)).doesNotContain("private-note", "Exif");
        var image = ImageIO.read(new ByteArrayInputStream(published));
        assertThat(image.getWidth()).isEqualTo(format.equals("jpeg") ? 2 : 3);
        assertThat(image.getHeight()).isEqualTo(format.equals("jpeg") ? 3 : 2);
    }
}
