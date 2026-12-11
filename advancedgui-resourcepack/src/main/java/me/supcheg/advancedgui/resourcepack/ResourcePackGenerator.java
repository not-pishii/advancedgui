package me.supcheg.advancedgui.resourcepack;

import com.google.common.io.BaseEncoding;
import lombok.RequiredArgsConstructor;
import me.supcheg.advancedgui.api.resource.LocalResourceSource;
import net.kyori.adventure.key.Key;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RequiredArgsConstructor
public final class ResourcePackGenerator {
    private static final int PACK_FORMAT = 55;
    private static final int BACKGROUND_HEIGHT = 256;
    private static final int BACKGROUND_ASCENT = 13;

    private final Collection<SpaceChar> spaceChars;

    public GeneratedResourcePack resourcePack(ResourceRegistry resourceRegistry) {
        var charAssignments = ResourcePackCharAssigner.assign(resourceRegistry.backgrounds().values().stream()
                .map(LocalResourceSource::key)
                .sorted(Comparator.comparing(Key::asString))
                .toList());

        byte[] zipBytes = buildZip(resourceRegistry, charAssignments);

        byte[] sha1 = sha1(zipBytes);
        String sha1Hex = BaseEncoding.base16().lowerCase().encode(sha1);
        UUID id = UUID.nameUUIDFromBytes(sha1);

        return new GeneratedResourcePack(id, zipBytes, sha1Hex, charAssignments);
    }

    private byte[] buildZip(ResourceRegistry resourceRegistry, Map<Key, Integer> charAssignments) {
        var baos = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(baos)) {
            writeEntry(zip, "pack.mcmeta", packMcmeta());
            writeEntry(zip, "assets/advancedgui/font/spaces.json", spacesFont());
            writeEntry(zip, "assets/advancedgui/font/interface_font.json", interfaceFont(charAssignments));

            for (LocalResourceSource bg : resourceRegistry.backgrounds().values()) {
                String texPath = "assets/advancedgui/textures/font/" + sanitizeKey(bg.key()) + ".png";
                writeEntry(zip, texPath, bg.data());
            }

            for (var button : resourceRegistry.buttons().values()) {
                Key key = button.key();
                String namespace = key.namespace();
                String value = key.value();

                writeEntry(zip, "assets/" + namespace + "/textures/item/" + value + ".png", button.data());
                writeEntry(zip, "assets/" + namespace + "/models/item/" + value + ".json", itemModel(key));
                writeEntry(zip, "assets/" + namespace + "/items/" + value + ".json", itemDefinition(key));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return baos.toByteArray();
    }

    private static void writeEntry(ZipOutputStream zip, String path, byte[] data) throws IOException {
        var entry = new ZipEntry(path);
        entry.setLastModifiedTime(FileTime.fromMillis(0));
        zip.putNextEntry(entry);
        zip.write(data);
        zip.closeEntry();
    }

    private static void writeEntry(ZipOutputStream zip, String path, String json) throws IOException {
        writeEntry(zip, path, json.getBytes(StandardCharsets.UTF_8));
    }

    private static String packMcmeta() {
        return """
                {"pack":{"pack_format":%d,"description":"advancedgui generated assets"}}""".formatted(PACK_FORMAT);
    }

    private String spacesFont() {
        var advances = spaceChars.stream()
                .map(spaceChar -> """
                        "%s":%d""".formatted(escapeForJson(String.valueOf(spaceChar.character())), spaceChar.value()))
                .collect(Collectors.joining(","));
        return """
                {"providers":[{"type":"space","advances":{%s}}]}""".formatted(advances);
    }

    private static String interfaceFont(Map<Key, Integer> charAssignments) {
        if (charAssignments.isEmpty()) {
            return """
                    {"providers":[]}""";
        }
        StringBuilder providers = new StringBuilder();
        boolean first = true;
        for (Map.Entry<Key, Integer> entry : charAssignments.entrySet()) {
            if (!first) providers.append(',');
            first = false;
            String texturePath = "advancedgui:font/" + sanitizeKey(entry.getKey());
            String ch = new String(Character.toChars(entry.getValue()));
            providers.append("""
                    {"type":"bitmap","file":"%s.png","height":%d,"ascent":%d,"chars":["%s"]}"""
                    .formatted(texturePath, BACKGROUND_HEIGHT, BACKGROUND_ASCENT, escapeForJson(ch)));
        }
        return "{\"providers\":[" + providers + "]}";
    }

    private static String itemModel(Key key) {
        return """
                {"parent":"item/generated","textures":{"layer0":"%s:item/%s"}}"""
                .formatted(key.namespace(), key.value());
    }

    private static String itemDefinition(Key key) {
        return """
                {"model":{"type":"minecraft:model","model":"%s:item/%s"}}"""
                .formatted(key.namespace(), key.value());
    }

    private static String sanitizeKey(Key key) {
        return key.namespace() + "/" + key.value().replace("_", "__").replace('/', '_').replace(':', '_');
    }

    private static String escapeForJson(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c < 0x20 || c > 0x7e) {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static byte[] sha1(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-1").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
