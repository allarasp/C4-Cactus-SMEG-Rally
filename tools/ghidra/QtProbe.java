// Reviewed, bounded paths in the reference AUDIO_BT application.
import ghidra.app.script.GhidraScript;
import ghidra.app.emulator.EmulatorHelper;
import java.nio.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

public class QtProbe extends GhidraScript {
    private static final long OBJECT = 0x30000000L, STACK = OBJECT+4096, RETURN = STACK+4096;
    private final Map<String,Long> labels = new HashMap<>();

    private int call(EmulatorHelper cpu, String suffix, int arg) throws Exception {
        return call(cpu, suffix, arg, 0);
    }

    private int call(EmulatorHelper cpu, String suffix, int arg, int y) throws Exception {
        long start = labels.get(suffix);
        cpu.writeRegister("LR", RETURN);
        cpu.writeRegister("r1", STACK);
        cpu.writeRegister("r3", OBJECT);
        cpu.writeRegister("r4", Integer.toUnsignedLong(arg));
        cpu.writeRegister("r5", y);
        cpu.writeRegister(cpu.getPCRegister(), start);
        for (int i=0; i<128; ++i) {
            long pc = cpu.getExecutionAddress().getOffset();
            if (pc == RETURN && cpu.readRegister("r1").longValue() == STACK)
                return cpu.readRegister("r3").intValue();
            boolean allowed = pc >= start && pc < start + labels.get(suffix+"Size");
            if (suffix.equals("QImage5pixelEii")) {
                for (String fn : List.of("QImage6heightEv","K6QImage8scanLineEi")) {
                    long base = labels.get(fn);
                    allowed |= pc >= base && pc < base + labels.get(fn+"Size");
                }
            }
            if (!allowed || !cpu.step(monitor))
                throw new AssertionError("Unexpected call or branch");
        }
        throw new AssertionError("Instruction limit");
    }

    public void run() throws Exception {
        byte[] map = Files.readAllBytes(Path.of(getScriptArgs()[0]));
        if (!"dc3752f4924ef548009406f86699f7ddf3ac8ab044c5b8d6d062fd790d8d1554".equals(currentProgram.getExecutableSHA256())
            || !"4f35f671d5bef9afed618446fa29412b02bbfd77cb51299af85e75439dfadb7c".equals(
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(map))))
            throw new IllegalArgumentException("Unreviewed program or table");
        var limits = Map.of("QColor6setRgbEj",76, "QColor3rgbEv",132,
            "QRect8containsERK6QPointb",200, "STTDataProxy11GetTimeHourEv",8,
            "STTDataProxy10GetTimeMinEv",8, "STTDataProxy10GetTimeSecEv",8,
            "QImage5pixelEii",1228, "QImage6heightEv",24, "K6QImage8scanLineEi",36);
        for (String line : new String(map, java.nio.charset.StandardCharsets.US_ASCII).lines().toList()) {
            String[] fields = line.split("\\s+");
            if (!fields[1].equals("T")) continue;
            for (String key : limits.keySet()) if (fields[2].endsWith(key)) {
                if (labels.put(key,Long.parseLong(fields[0],16)) != null) throw new AssertionError("Ambiguous");
                labels.put(key+"Size",limits.get(key).longValue());
            }
        }
        var cpu = new EmulatorHelper(currentProgram);
        try {
            for (int i=0; i<32; ++i) cpu.writeRegister("r"+i,0);
            for (int i=0; i<8; ++i) cpu.writeRegister("cr"+i,0);
            cpu.writeRegister("xer_so",0);
            for (int rgb : new int[]{0,0xffffff,0x82ad03,0x132952}) {
                call(cpu,"QColor6setRgbEj",rgb);
                if (call(cpu,"QColor3rgbEv",0) != (rgb|0xff000000)) throw new AssertionError("RGB");
            }
            for (int x : new int[]{-1,0,799,800}) for (int y : new int[]{-1,0,479,480}) {
                cpu.writeMemory(toAddr(OBJECT), ByteBuffer.allocate(24).putInt(0).putInt(0)
                    .putInt(799).putInt(479).putInt(x).putInt(y).array());
                if (call(cpu,"QRect8containsERK6QPointb",(int)OBJECT+16) !=
                    ((x>=0 && x<800 && y>=0 && y<480) ? 1 : 0)) throw new AssertionError("Geometry");
            }
            cpu.writeMemory(toAddr(OBJECT+124),new byte[]{1,23,45});
            if (call(cpu,"STTDataProxy11GetTimeHourEv",0)!=1 ||
                call(cpu,"STTDataProxy10GetTimeMinEv",0)!=23 ||
                call(cpu,"STTDataProxy10GetTimeSecEv",0)!=45) throw new AssertionError("HMI time");
            // Host decodes a pinned embedded PNG. Qt reads a synthetic ARGB32 object.
            byte[] png = Files.readAllBytes(Path.of(getScriptArgs()[1]));
            if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png))
                    .equals("10f28910a385ae4791e83c46ecc79bb8221522ab67f2abce10c36b6ceb8e8414"))
                throw new IllegalArgumentException("Unexpected icon");
            var icon = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
            var output = new java.awt.image.BufferedImage(16,16,java.awt.image.BufferedImage.TYPE_INT_ARGB);
            ByteBuffer memory = ByteBuffer.allocate(16*16*4);
            for (int y=0;y<16;y++) for (int x=0;x<16;x++) memory.putInt(icon.getRGB(x,y));
            cpu.writeMemory(toAddr(OBJECT+256), memory.array());
            cpu.writeMemoryValue(toAddr(OBJECT+8),4,OBJECT+32);
            cpu.writeMemory(toAddr(OBJECT+32),ByteBuffer.allocate(36).putInt(1)
                .putInt(16).putInt(16).putInt(32).putInt(1024).putInt(0)
                .putInt((int)OBJECT+256).putInt(5).putInt(64).array());
            for (int y=0;y<16;y++) for (int x=0;x<16;x++) {
                int pixel = call(cpu,"QImage5pixelEii",x,y);
                if (pixel != icon.getRGB(x,y)) throw new AssertionError("Pixel mismatch");
                output.setRGB(x,y,pixel);
            }
            javax.imageio.ImageIO.write(output,"png",Path.of(getScriptArgs()[2]).toFile());
            println("PASS 256 Qt pixel reads");
            println("PASS 4 Qt colors, 16 Qt hit tests, 3 HMI time getters");
        } finally { cpu.dispose(); }
    }
}
