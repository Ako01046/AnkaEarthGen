package tr.anka;

import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.generator.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.noise.SimplexOctaveGenerator;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.*;

public class AnkaEarthGen extends JavaPlugin implements CommandExecutor, TabCompleter {

    private static final double OLCEK = 120.0; // 1 derece = 120 blok (43200 x 21600 blok - Istanbul Bogazi net gorunur)
    private static BufferedImage haritaResmi;

    private final Map<String, double[]> konumlar = Map.of(
        "turkiye", new double[]{39.0, 35.0},
        "bogaz", new double[]{41.04, 29.02},
        "istanbul", new double[]{41.01, 28.97},
        "adana", new double[]{37.0, 35.32},
        "kozan", new double[]{37.45, 35.81},
        "avrupa", new double[]{48.85, 2.35},
        "italya", new double[]{41.90, 12.49},
        "amerika", new double[]{40.71, -74.00},
        "asya", new double[]{35.67, 139.65},
        "afrika", new double[]{30.04, 31.23}
    );

    @Override
    public void onEnable() {
        try (InputStream is = getResource("earth.jpg")) {
            if (is != null) haritaResmi = ImageIO.read(is);
        } catch (Exception e) {
            getLogger().warning("Harita resmi yuklenemedi: " + e.getMessage());
        }
        PluginCommand cmd = getCommand("dunya");
        if (cmd != null) { cmd.setExecutor(this); cmd.setTabCompleter(this); }
    }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        return new DunyaJenerator();
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(String worldName, String id) {
        return new DunyaBiyomSaglayici();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String... args) {
        List<String> a = Arrays.asList(args);
        List<String> liste = new ArrayList<>();
        if (a.size() == 1) liste.addAll(List.of("gps", "git"));
        else if (a.size() == 2 && a.get(0).equalsIgnoreCase("git")) liste.addAll(konumlar.keySet());
        String son = a.get(a.size() - 1).toLowerCase();
        return liste.stream().filter(s -> s.startsWith(son)).toList();
    }
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String... args) {
        if (!(sender instanceof Player p)) return true;
        List<String> a = Arrays.asList(args);
        String prf = "§8[§2AnkaEarth§8] ";

        if (a.isEmpty()) {
            p.sendMessage(prf + "§e/dunya gps §7- Gercek dunya koordinatini gosterir");
            p.sendMessage(prf + "§e/dunya git <ulke/sehir> §7- Gercek konuma isinlar");
            return true;
        }
        if (a.get(0).equalsIgnoreCase("gps")) {
            double boylam = p.getLocation().getX() / OLCEK;
            double enlem = -p.getLocation().getZ() / OLCEK;
            int tip = araziTipiBul(enlem, boylam);
            String durum = (tip == 0) ? "Deniz / Okyanus / Bogaz" : "Kara";
            p.sendMessage(prf + String.format("§aEnlem: §f%.3f°  §aBoylam: §f%.3f°  §e(%s)", enlem, boylam, durum));
            return true;
        }
        if (a.get(0).equalsIgnoreCase("git") && a.size() >= 2) {
            double[] k = konumlar.get(a.get(1).toLowerCase());
            if (k == null) {
                p.sendMessage(prf + "§cKonum bulunamadi! Ornek: bogaz, istanbul, turkiye, adana, kozan, italya, avrupa, amerika, asya, afrika");
                return true;
            }
            int x = (int) (k * OLCEK);
            int z = (int) (-k * OLCEK);
            int y = p.getWorld().getHighestBlockYAt(x, z) + 1;
            p.teleport(new Location(p.getWorld(), x + 0.5, y, z + 0.5));
            p.sendMessage(prf + "§aIsinlandin: §e" + a.get(1).toUpperCase() + " §7(" + k + "°, " + k + "°)");
        }
        return true;
    }

    // 0: Deniz/Bogaz, 1: Orman/Ova, 2: Col, 3: Kar/Buzul
    private static int araziTipiBul(double lat, double lon) {
        if (haritaResmi == null) return 1;
        double normLon = ((lon + 180.0) % 360.0 + 360.0) % 360.0;
        double normLat = Math.max(-90.0, Math.min(90.0, lat));

        int px = (int) ((normLon / 360.0) * (haritaResmi.getWidth() - 1));
        int py = (int) (((90.0 - normLat) / 180.0) * (haritaResmi.getHeight() - 1));

        Color c = new Color(haritaResmi.getRGB(px, py));
        int r = c.getRed(), g = c.getGreen(), b = c.getBlue();

        // Mavi baskinsa (Deniz, Okyanus, Istanbul Bogazi, Goller)
        if (b > r + 15 && b > g + 5) return 0;
        // Cok parlak beyazsa (Buzul / Kar)
        if (r > 215 && g > 215 && b > 215) return 3;
        // Sari / Turuncu tonlariysa (Col)
        if (r > 175 && g > 135 && b < 120) return 2;
        return 1;
    }
    static class DunyaBiyomSaglayici extends BiomeProvider {
        @Override
        public Biome getBiome(WorldInfo worldInfo, int x, int y, int z) {
            double lon = x / OLCEK;
            double lat = -z / OLCEK;
            int tip = araziTipiBul(lat, lon);
            if (tip == 0) return Math.abs(lat) > 65 ? Biome.FROZEN_OCEAN : Biome.OCEAN;
            if (tip == 3) return Biome.SNOWY_TAIGA;
            if (tip == 2) return Biome.DESERT;
            if (Math.abs(lat) < 15) return Biome.JUNGLE;
            return Math.abs(lat) > 45 ? Biome.FOREST : Biome.PLAINS;
        }

        @Override
        public List<Biome> getBiomes(WorldInfo worldInfo) {
            return List.of(Biome.OCEAN, Biome.FROZEN_OCEAN, Biome.SNOWY_TAIGA, Biome.FOREST, Biome.PLAINS, Biome.DESERT, Biome.JUNGLE);
        }
    }

    static class DunyaJenerator extends ChunkGenerator {
        @Override
        public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
            SimplexOctaveGenerator noise = new SimplexOctaveGenerator(new Random(worldInfo.getSeed()), 4);
            noise.setScale(0.015);
            int denizSeviyesi = 62;

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int dunyaX = chunkX * 16 + x;
                    int dunyaZ = chunkZ * 16 + z;
                    double lon = dunyaX / OLCEK;
                    double lat = -dunyaZ / OLCEK;

                    chunkData.setBlock(x, -64, z, Material.BEDROCK);
                    double dalga = noise.noise(dunyaX, dunyaZ, 0.5, 0.5) * 12.0;
                    int tip = araziTipiBul(lat, lon);

                    if (tip != 0) {
                        int yuzey = denizSeviyesi + 2 + (int) Math.abs(dalga);
                        Material ust = Material.GRASS_BLOCK;
                        Material alt = Material.DIRT;
                        if (tip == 3) { ust = Material.SNOW_BLOCK; alt = Material.DIRT; }
                        else if (tip == 2) { ust = Material.SAND; alt = Material.SANDSTONE; }

                        for (int y = -63; y < yuzey - 3; y++) {
                            chunkData.setBlock(x, y, z, y < 0 ? Material.DEEPSLATE : Material.STONE);
                        }
                        for (int y = yuzey - 3; y < yuzey; y++) chunkData.setBlock(x, y, z, alt);
                        chunkData.setBlock(x, yuzey, z, ust);
                    } else {
                        int taban = denizSeviyesi - 10 + (int) (dalga * 0.3);
                        for (int y = -63; y < taban; y++) {
                            chunkData.setBlock(x, y, z, y < 0 ? Material.DEEPSLATE : Material.STONE);
                        }
                        chunkData.setBlock(x, taban, z, Material.SAND);
                        for (int y = taban + 1; y <= denizSeviyesi; y++) {
                            chunkData.setBlock(x, y, z, (y == denizSeviyesi && Math.abs(lat) > 65) ? Material.ICE : Material.WATER);
                        }
                    }
                }
            }
        }
        @Override
        public boolean shouldGenerateDecorations() { return true; }

        @Override
        public boolean shouldGenerateCaves() { return true; }

        @Override
        public boolean shouldGenerateStructures() { return true; }
    }
}
