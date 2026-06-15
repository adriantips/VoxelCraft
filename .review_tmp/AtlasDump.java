import com.minecraft.texture.generated.TileTextures;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class AtlasDump {
    public static void main(String[] args) throws Exception {
        BufferedImage atlas = TileTextures.buildAtlas();
        // 4x upscale, nearest neighbor, so tiles are visible.
        int s = 4;
        BufferedImage big = new BufferedImage(256 * s, 256 * s, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 256 * s; y++) {
            for (int x = 0; x < 256 * s; x++) {
                big.setRGB(x, y, atlas.getRGB(x / s, y / s));
            }
        }
        ImageIO.write(big, "png", new File(".review_tmp/atlas.png"));
        System.out.println("written");
    }
}
