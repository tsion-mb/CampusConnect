package campusconnect.ui;

import campusconnect.app.AppContext;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Regenerates resources/map/sit_campus_map.png from the database (used by the build). */
public final class MapAsset {
    private MapAsset() { }

    /**
     * Writes the reference map image.
     * @param args values for the placeholders
     */
    public static void main(String[] args) throws Exception {
        AppContext app = new AppContext(java.nio.file.Path.of(args[0]));
        try {
            Theme.apply("graphite", false, "medium");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        BufferedImage image = new BufferedImage(1000, 760, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(Theme.BG);
        g.fillRect(0, 0, 1000, 760);
        new MapRenderer(app.locations.findAll(), app.navigation.network())
                .draw(g, 1000, 760, null, 0, 1, new java.awt.geom.Point2D.Double());
        g.dispose();
        File out = new File(args[1]);
        out.getAbsoluteFile().getParentFile().mkdirs();
        ImageIO.write(image, "png", out);
    }
}
