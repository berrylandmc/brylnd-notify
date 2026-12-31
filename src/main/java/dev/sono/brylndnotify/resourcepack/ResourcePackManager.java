package dev.sono.brylndnotify.resourcepack;

import dev.sono.brylndnotify.BrylndNotifyPlugin;
import dev.sono.brylndnotify.background.Background;
import dev.sono.brylndnotify.background.ConfiguredCharacter;
import dev.sono.brylndnotify.background.OffsetFont;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ResourcePackManager {

    private final BrylndNotifyPlugin plugin;
    private final dev.sono.brylndnotify.background.BackgroundManager backgroundManager;

    public ResourcePackManager(BrylndNotifyPlugin plugin, dev.sono.brylndnotify.background.BackgroundManager backgroundManager) {
        this.plugin = plugin;
        this.backgroundManager = backgroundManager;
    }

    public void generate() {
        File dataFolder = plugin.getDataFolder();
        File packFolder = new File(dataFolder, "ResourcePack");
        deleteDirectory(packFolder);
        if (!packFolder.mkdirs()) {
            plugin.getLogger().warning("Could not create ResourcePack folder.");
            return;
        }

        String namespace = plugin.settings().resourcePackNamespace();
        String fontName = plugin.settings().resourcePackFont();
        String color = plugin.settings().resourcePackTransparentBossBarColor().toLowerCase(java.util.Locale.ROOT);

        // folders
        File fontFolder = new File(packFolder, "assets" + File.separator + namespace + File.separator + "font");
        File texturesFolder = new File(packFolder, "assets" + File.separator + namespace + File.separator + "textures" + File.separator + "font" + File.separator + "backgrounds");
        File bossBarFolder = new File(packFolder, "assets" + File.separator + "minecraft" + File.separator + "textures" + File.separator + "gui" + File.separator + "sprites" + File.separator + "boss_bar");
        fontFolder.mkdirs();
        texturesFolder.mkdirs();
        bossBarFolder.mkdirs();

        // transparent boss bar sprites
        saveTransparentBossBar(bossBarFolder, color);

        // copy background tile images
        File bgSource = new File(dataFolder, "contents" + File.separator + "backgrounds");
        if (bgSource.exists()) {
            for (File f : bgSource.listFiles((d, n) -> n.toLowerCase().endsWith(".png"))) {
                copyFile(f, new File(texturesFolder, f.getName()));
            }
        }

        // pack.mcmeta
        copyResource("ResourcePack/pack.mcmeta", new File(packFolder, "pack.mcmeta"));
        // pack.png
        copyResource("ResourcePack/pack.png", new File(packFolder, "pack.png"));

        // font json
        try {
            JsonObject fontJson = new JsonObject();
            JsonArray providers = new JsonArray();
            fontJson.add("providers", providers);

            // space provider with negative/positive shifts
            JsonObject space = new JsonObject();
            space.addProperty("type", "space");
            JsonObject advances = new JsonObject();
            for (OffsetFont of : OffsetFont.values()) {
                advances.addProperty(String.valueOf(of.character()), of.advance());
            }
            space.add("advances", advances);
            providers.add(space);

            // background bitmap glyphs
            for (Background bg : backgrounds()) {
                addBgGlyph(providers, namespace, bg.left());
                addBgGlyph(providers, namespace, bg.width_1());
                addBgGlyph(providers, namespace, bg.width_2());
                addBgGlyph(providers, namespace, bg.width_4());
                addBgGlyph(providers, namespace, bg.width_8());
                addBgGlyph(providers, namespace, bg.width_16());
                addBgGlyph(providers, namespace, bg.width_32());
                addBgGlyph(providers, namespace, bg.width_64());
                addBgGlyph(providers, namespace, bg.width_128());
                addBgGlyph(providers, namespace, bg.right());
            }

            File fontFile = new File(fontFolder, fontName + ".json");
            Files.writeString(fontFile.toPath(), fontJson.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to write font json: " + e.getMessage());
        }

        // zip
        try {
            zipDirectory(packFolder.toPath(), dataFolder.toPath().resolve("resourcepack.zip"));
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to zip resourcepack: " + e.getMessage());
        }

        plugin.getLogger().info("Generated resource pack at " + packFolder.getAbsolutePath());
    }

    private void addBgGlyph(JsonArray providers, String namespace, ConfiguredCharacter cc) {
        JsonObject jo = new JsonObject();
        jo.addProperty("type", "bitmap");
        jo.addProperty("file", namespace + ":font/backgrounds/" + cc.imageFile().getName());
        jo.addProperty("ascent", cc.ascent());
        jo.addProperty("height", cc.height());
        JsonArray chars = new JsonArray();
        chars.add(new JsonPrimitive(String.valueOf(cc.character())));
        jo.add("chars", chars);
        providers.add(jo);
    }

    private void saveTransparentBossBar(File folder, String color) {
        try {
            BufferedImage img = new BufferedImage(182, 5, BufferedImage.TYPE_INT_ARGB);
            javax.imageio.ImageIO.write(img, "png", new File(folder, color + "_background.png"));
            javax.imageio.ImageIO.write(img, "png", new File(folder, color + "_progress.png"));
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to write transparent boss bar sprites: " + e.getMessage());
        }
    }

    private void copyResource(String resourcePath, File dest) {
        try (InputStream in = plugin.getResource(resourcePath)) {
            if (in == null) {
                plugin.getLogger().warning("Missing resource: " + resourcePath);
                return;
            }
            dest.getParentFile().mkdirs();
            try (OutputStream out = new FileOutputStream(dest)) {
                in.transferTo(out);
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to copy resource " + resourcePath + ": " + e.getMessage());
        }
    }

    private void copyFile(File src, File dest) {
        try {
            dest.getParentFile().mkdirs();
            Files.copy(src.toPath(), dest.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to copy " + src + ": " + e.getMessage());
        }
    }

    private void deleteDirectory(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) deleteDirectory(f);
                else f.delete();
            }
        }
        dir.delete();
    }

    private void zipDirectory(Path sourceDir, Path zipPath) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipPath.toFile()))) {
            Files.walk(sourceDir).filter(Files::isRegularFile).forEach(p -> {
                String entryName = sourceDir.relativize(p).toString().replace('\\', '/');
                try {
                    zos.putNextEntry(new ZipEntry(entryName));
                    Files.copy(p, zos);
                    zos.closeEntry();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    // expose backgrounds list (BackgroundManager has ids only; add accessor)
    private java.util.List<Background> backgrounds() {
        // BackgroundManager doesn't expose list; reflect via ids + lookup
        java.util.List<Background> list = new java.util.ArrayList<>();
        for (String id : backgroundManager.ids()) {
            Background b = backgroundManager.backgroundById(id);
            if (b != null) list.add(b);
        }
        return list;
    }
}