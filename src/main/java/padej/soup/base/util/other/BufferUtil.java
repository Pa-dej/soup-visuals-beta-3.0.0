package padej.soup.base.util.other;

import com.google.common.collect.Maps;
import lombok.experimental.UtilityClass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.net.URL;
import java.util.Locale;
import java.util.Map;


@UtilityClass
public class BufferUtil {
    private final Map<String, Integer> dynamicIdCounters = Maps.newHashMap();

    public NativeImageBackedTexture getHeadFromURL(String url) throws IOException {
        if (url == null || url.isEmpty()) return null;

        return new NativeImageBackedTexture(parseHead(NativeImage.read(new URL(url).openStream())));
    }

    public NativeImage parseHead(NativeImage image) {
        if (image == null) return null;

        int imageWidth = 22;
        int imageHeight = 22;
        int imageSrcWidth = image.getWidth();
        int srcHeight = image.getHeight();

        for (int imageSrcHeight = image.getHeight(); imageWidth < imageSrcWidth || imageHeight < imageSrcHeight; imageHeight *= 2) {
            imageWidth *= 2;
        }

        NativeImage imgNew = new NativeImage(imageWidth, imageHeight, true);
        for (int x = 0; x < imageSrcWidth; x++) {
            for (int y = 0; y < srcHeight; y++) {
                imgNew.setColorArgb(x, y, image.getColorArgb(x, y));
            }
        }
        image.close();
        return imgNew;
    }

    public Identifier registerDynamicTexture(String prefix, NativeImageBackedTexture texture) {
        Integer integer = dynamicIdCounters.get(prefix);
        if (integer == null) {
            integer = 1;
        } else {
            integer = integer + 1;
        }

        dynamicIdCounters.put(prefix, integer);
        Identifier identifier = Identifier.ofVanilla(String.format(Locale.ROOT, "dynamic/%s_%d", prefix, integer));
        MinecraftClient.getInstance().getTextureManager().registerTexture(identifier, texture);
        return identifier;
    }
}
