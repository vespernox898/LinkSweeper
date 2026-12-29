package app.linksweeper.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.Test;

public class CharacterPackTest {
    private static final String INFO = "{\"format\":1,\"name\":\"Bot\",\"by\":\"someone\",\"frames\":{\"walk\":4},\"mouth\":[30,12],\"say\":{\"en\":{\"none\":\"Clean.\",\"done\":\"{n} done\"},\"zh\":{\"none\":\"干净\",\"done\":\"没有数字\"}}}";

    private static byte[] png(int w, int h) {
        return ByteBuffer.allocate(40).put(new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13, 'I', 'H', 'D', 'R'}).putInt(w).putInt(h).array();
    }

    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> e : files.entrySet()) { z.putNextEntry(new ZipEntry(e.getKey())); z.write(e.getValue()); }
        }
        return out.toByteArray();
    }

    private static byte[] pack(String info, byte[] walk) throws IOException { return zip(new TreeMap<>(Map.of("character.json", info.getBytes(StandardCharsets.UTF_8), "walk.png", walk))); }

    private static CharacterPack read(byte[] b) throws Exception { return CharacterPack.read(new ByteArrayInputStream(b)); }

    private static void refused(byte[] b, String why) throws Exception {
        try { read(b); fail("accepted, expected: " + why); } catch (CharacterPack.Unusable e) { assertTrue(e.getMessage(), e.getMessage().contains(why)); }
    }

    @Test public void readsPack() throws Exception {
        CharacterPack p = read(pack(INFO, png(400, 120)));
        assertEquals("Bot", p.name());
        assertEquals("someone", p.by());
        assertEquals(4, p.strip(CharacterPack.WORK).frames());
        assertEquals(100, p.height());
        assertEquals("Clean.", p.words("ja").none());
        assertEquals("干净", p.words("zh-Hant-TW").none());
        assertEquals("a sentence without the number is dropped", "", p.words("zh").done());
        assertNull(read(pack("{\"format\":1,\"name\":\"a\"}", png(9, 9))).words("en"));
    }

    @Test public void folderAroundTheFilesIsFine() throws Exception {
        assertEquals("Bot", read(zip(new TreeMap<>(Map.of("bot/character.json", INFO.getBytes(StandardCharsets.UTF_8), "bot/walk.png", png(4, 4), "bot/readme.txt", new byte[9])))).name());
    }

    @Test public void refusesBadFiles() throws Exception {
        refused("hello".getBytes(StandardCharsets.UTF_8), "character.json is missing");
        refused(new byte[0], "character.json is missing");
        refused(pack(INFO, "GIF89a and so on, long enough to have a header".getBytes(StandardCharsets.UTF_8)), "not a PNG");
        refused(pack(INFO, png(30000, 30000)), "pixels");
        refused(pack(INFO, png(-4, 100)), "pixels");
        refused(pack(INFO, png(401, 100)), "divided");
        refused(pack(INFO.replace("\"format\":1", "\"format\":2"), png(4, 4)), "newer");
        refused(pack(INFO.replace("\"walk\":4", "\"walk\":0"), png(4, 4)), "walk must be");
        refused(pack(INFO.replace("[30,12]", "[3000,12]"), png(4, 4)), "mouth");
        refused(pack(INFO.replace("Bot", "\\u202e \\u200b"), png(4, 4)), "name is empty");
        refused(pack("{", png(4, 4)), "character.json");
        refused(pack("[".repeat(49_000), png(4, 4)), "character.json");
        refused(zip(Map.of("character.json", INFO.getBytes(StandardCharsets.UTF_8))), "walk.png is missing");
    }

    @Test public void pathsAreNotFollowed() throws Exception {
        refused(zip(Map.of("../../character.json", INFO.getBytes(StandardCharsets.UTF_8))), "missing");
    }

    @Test public void stopsUnpackingBombs() throws Exception {
        refused(zip(Map.of("other.bin", new byte[CharacterPack.MOST_BYTES + 1])), "MB");
        Map<String, byte[]> many = new TreeMap<>();
        for (int i = 0; i <= CharacterPack.MOST_ENTRIES; i++) many.put("f" + i, new byte[1]);
        refused(zip(many), "files");
    }

    @Test public void exampleInDocsWorks() throws Exception {
        CharacterPack p = read(Files.readAllBytes(new File("../docs/example-character.zip").toPath()));
        assertEquals(4, p.strips().size());
        assertTrue(p.words("ja").done().contains("{n}"));
    }
}
