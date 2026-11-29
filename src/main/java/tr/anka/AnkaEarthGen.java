package tr.anka;

import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.generator.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.noise.SimplexOctaveGenerator;
import java.util.*;

public class AnkaEarthGen extends JavaPlugin implements CommandExecutor, TabCompleter {

    private static final double OLCEK = 60.0;

    private final Map<String, double[]> konumlar = Map.of(
        "turkiye", new double[]{39.0, 35.0},
        "adana", new double[]{37.0, 35.3},
        "kozan", new double[]{37.45, 35.81},
        "istanbul", new double[]{41.0, 29.0},
        "avrupa", new double[]{48.0, 10.0},
        "amerika", new double[]{39.0, -98.0},
        "guneyamerika", new double[]{-15.0, -55.0},
        "afrika", new double[]{5.0, 20.0},
        "asya", new double[]{35.0, 100.0},
        "avustralya", new double[]{-25.0, 135.0}
    );

    @Override
    public void onEnable() {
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
            p.sendMessage(prf + "§e/dunya git <ulke/kita> §7- Gercek konuma isinlar");
            return true;
        }
        if (a.get(0).equalsIgnoreCase("gps")) {
            double boylam = p.getLocation().getX() / OLCEK;
            double enlem = -p.getLocation().getZ() / OLCEK;
            String bolge = bolgeBul(enlem, boylam);
            p.sendMessage(prf + String.format("§aEnlem: §f%.2f°  §aBoylam: §f%.2f°  §e(%s)", enlem, boylam, bolge));
            return true;
        }
        if (a.get(0).equalsIgnoreCase("git") && a.size() >= 2) {
            double[] k = konumlar.get(a.get(1).toLowerCase());
            if (k == null) { p.sendMessage(prf + "§cKonum bulunamadi! Ornek: turkiye, adana, kozan, istanbul, avrupa, amerika, asya, afrika, avustralya"); return true; }
            int x = (int) (k[1] * OLCEK);
            int z = (int) (-k[0] * OLCEK);
            int y = p.getWorld().getHighestBlockYAt(x, z) + 1;
            p.teleport(new Location(p.getWorld(), x + 0.5, y, z + 0.5));
            p.sendMessage(prf + "§aIsinlandin: §e" + a.get(1).toUpperCase() + " §7(" + k[0] + "°, " + k[1] + "°)");
        }
        return true;
    }

    private static boolean karaMi(double lat, double lon) {
        if (lat < -65) return true;
        if (lat > 60 && lat < 83 && lon > -55 && lon < -18) return true;
        if (lat > 50 && lat < 59 && lon > -10 && lon < 2) return true;
        if (lat > 31 && lat < 46 && lon > 129 && lon < 146) return true;
        if (lat > -47 && lat < -34 && lon > 166 && lon < 179) return true;
        if (lat > -25 && lat < -12 && lon > 43 && lon < 51) return true;

        if (lat > 15 && lat < 71 && lon > -165 && lon < -55) {
            if (lat < 30 && lon > -85) return false;
            return true;
        }
        if (lat > -55 && lat < 12 && lon > -81 && lon < -35) {
            if (lat < -20 && lon < -64 && lon > -75) return true;
            if (lat > -25 && lon > -78 && lon < -36) return true;
        }
        if (lat > 36 && lat < 71 && lon > -9 && lon < 60) {
            if (lat < 41 && lon > 26 && lon < 45) return true;
            if (lat > 41 && lat < 47 && lon > 28 && lon < 42) return false;
            if (lat > 35 && lat < 40 && lon > -5 && lon < 35) return false;
            return true;
        }
        if (lat > -35 && lat < 37 && lon > -17 && lon < 51) {
            if (lat > 15 && lon > 33 && lon < 44) return false;
            if (lat < 5 && lon < 8) return false;
            return true;
        }
        if (lat > 8 && lat < 75 && lon >= 35 && lon < 175) {
            if (lat < 24 && lon > 55 && lon < 68) return false;
            if (lat < 21 && lon > 80 && lon < 95) return false;
            return true;
        }
        if (lat > -39 && lat < -11 && lon > 113 && lon < 154) return true;
        return false;
    }

    private static String bolgeBul(double lat, double lon) {
        if (!karaMi(lat, lon)) return "Okyanus / Deniz";
        if (lat > 36 && lat < 42 && lon > 26 && lon < 45) return "Turkiye";
        if (lat > 36 && lat < 71 && lon > -10 && lon < 45) return "Avrupa";
        if (lat > -35 && lat < 37 && lon > -18 && lon < 52) return "Afrika";
        if (lat > 15 && lat < 72 && lon > -168 && lon < -52) return "Kuzey Amerika";
        if (lat > -56 && lat < 13 && lon > -82 && lon < -34) return "Guney Amerika";
        if (lat > -40 && lat < -10 && lon > 112 && lon < 155) return "Avustralya";
        if (lat < -65) return "Antarktika";
        return "Asya";
    }

    static class DunyaBiyomSaglayici extends BiomeProvider {
        @Override
        public Biome getBiome(WorldInfo worldInfo, int x, int y, int z) {
            double lon = x / OLCEK;
            double lat = -z / OLCEK;
            if (!karaMi(lat, lon)) return Math.abs(lat) > 62 ? Biome.FROZEN_OCEAN : Biome.OCEAN;
            double mutlakEnlem = Math.abs(lat);
            if (mutlakEnlem > 60) return Biome.SNOWY_TAIGA;
            if (mutlakEnlem > 46) return Biome.FOREST;
            if (mutlakEnlem > 34) return Biome.PLAINS;
            if (mutlakEnlem > 16) return Biome.DESERT;
            return Biome.JUNGLE;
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
            noise.setScale(0.012);
            int denizSeviyesi = 62;

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int dunyaX = chunkX * 16 + x;
                    int dunyaZ = chunkZ * 16 + z;
                    double lon = dunyaX / OLCEK;
                    double lat = -dunyaZ / OLCEK;

                    chunkData.setBlock(x, -64, z, Material.BEDROCK);
                    double yukseklikDalga = noise.noise(dunyaX, dunyaZ, 0.5, 0.5) * 14.0;

                    if (karaMi(lat, lon)) {
                        int yuzey = denizSeviyesi + 3 + (int) Math.abs(yukseklikDalga);
                        double mutlakEnlem = Math.abs(lat);
                        Material ust = Material.GRASS_BLOCK;
                        Material alt = Material.DIRT;
                        if (mutlakEnlem > 60) { ust = Material.SNOW_BLOCK; alt = Material.DIRT; }
                        else if (mutlakEnlem > 16 && mutlakEnlem <= 34) { ust = Material.SAND; alt = Material.SANDSTONE; }

                        for (int y = -63; y < yuzey - 3; y++) {
                            chunkData.setBlock(x, y, z, y < 0 ? Material.DEEPSLATE : Material.STONE);
                        }
                        for (int y = yuzey - 3; y < yuzey; y++) chunkData.setBlock(x, y, z, alt);
                        chunkData.setBlock(x, yuzey, z, ust);
                    } else {
                        int taban = denizSeviyesi - 12 + (int) (yukseklikDalga * 0.4);
                        for (int y = -63; y < taban; y++) {
                            chunkData.setBlock(x, y, z, y < 0 ? Material.DEEPSLATE : Material.STONE);
                        }
                        chunkData.setBlock(x, taban, z, Material.SAND);
                        for (int y = taban + 1; y <= denizSeviyesi; y++) {
                            chunkData.setBlock(x, y, z, (y == denizSeviyesi && Math.abs(lat) > 62) ? Material.ICE : Material.WATER);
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
