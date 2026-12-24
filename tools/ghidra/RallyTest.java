// Exercise original project code only, with a synthetic stack and mock inputs.
import ghidra.app.script.GhidraScript;
import ghidra.app.emulator.EmulatorHelper;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class RallyTest extends GhidraScript {
    private static final long STACK = 0x30000000L, INPUT = STACK + 4096,
        OUTPUT = INPUT + 4096, RETURN = OUTPUT + 4096;

    private long call(EmulatorHelper cpu, String symbol, long arg) throws Exception {
        var labels = currentProgram.getSymbolTable().getGlobalSymbols(symbol);
        if (labels.size() != 1) throw new IllegalStateException(symbol);
        cpu.writeRegister(cpu.getPCRegister(), labels.get(0).getAddress().getOffset());
        cpu.writeRegister("LR", RETURN);
        cpu.writeRegister("r1", STACK);
        cpu.writeRegister("r3", arg);
        cpu.writeRegister("r4", symbol.equals("rally_bitmap") ? INPUT : OUTPUT);
        for (int step = 0; step < 50000; step++) {
            var pc = cpu.getExecutionAddress();
            if (pc.getOffset() == RETURN) {
                if (cpu.readRegister("r1").longValue() != STACK)
                    throw new AssertionError("Unbalanced stack");
                return cpu.readRegister("r3").longValue();
            }
            var block = currentProgram.getMemory().getBlock(pc);
            if (block == null || !block.isExecute() || !cpu.step(monitor))
                throw new AssertionError("Unexpected execution at " + pc);
        }
        throw new AssertionError("Instruction budget exceeded");
    }

    public void run() throws Exception {
        var cpu = new EmulatorHelper(currentProgram);
        try {
            for (int i = 0; i < 32; ++i) cpu.writeRegister("r" + i, 0);
            cpu.writeRegister("xer_so", 0);
            if (call(cpu, "rally_probe", 0x12345678) != 0x34567848)
                throw new AssertionError("Probe mismatch");
            byte[] oracle = Files.readAllBytes(Path.of(getScriptArgs()[2]));
            var frames = new ArrayList<String>();
            for (String line : Files.readAllLines(Path.of(getScriptArgs()[0]))) {
                String[] parts = line.split(" ", 2);
                byte[] sample = HexFormat.of().parseHex(parts[0]);
                if (sample.length != 11) throw new IllegalArgumentException("Input size");
                byte[] guard = new byte[130];
                Arrays.fill(guard, (byte)0xaa);
                cpu.writeMemory(toAddr(INPUT), sample);
                cpu.writeMemory(toAddr(OUTPUT-1), guard);
                cpu.writeRegister("r5", 0);
                if (call(cpu, "rally_render", INPUT) != 0 ||
                    !Arrays.equals(guard, cpu.readMemory(toAddr(OUTPUT-1), 130)))
                    throw new AssertionError("Painted without display grant");
                cpu.writeRegister("r5", 1);
                int n = Math.toIntExact(call(cpu, "rally_render", INPUT));
                byte[] expected = parts[1].replace('|','\n').getBytes(StandardCharsets.US_ASCII);
                if (n != expected.length || n > 128) throw new AssertionError("Output size " + n);
                System.arraycopy(expected, 0, guard, 1, n);
                if (!Arrays.equals(guard, cpu.readMemory(toAddr(OUTPUT-1), 130)) ||
                    !Arrays.equals(sample, cpu.readMemory(toAddr(INPUT), 11)))
                    throw new AssertionError("Frame mismatch " + frames.size());
                byte[] pixels = new byte[722];
                Arrays.fill(pixels, (byte)0xaa);
                cpu.writeMemory(toAddr(INPUT-1), pixels);
                cpu.writeRegister("r5", 0);
                if (call(cpu, "rally_bitmap", OUTPUT) != 0 ||
                    !Arrays.equals(pixels, cpu.readMemory(toAddr(INPUT-1), 722)))
                    throw new AssertionError("Pixels changed without grant");
                cpu.writeRegister("r5", 1);
                System.arraycopy(oracle, 720 * frames.size(), pixels, 1, 720);
                if (call(cpu, "rally_bitmap", OUTPUT) != 720 ||
                    !Arrays.equals(pixels, cpu.readMemory(toAddr(INPUT-1), 722)) ||
                    !Arrays.equals(guard, cpu.readMemory(toAddr(OUTPUT-1), 130)))
                    throw new AssertionError("Bitmap mismatch");
                var image = new java.awt.image.BufferedImage(720, 360, java.awt.image.BufferedImage.TYPE_INT_RGB);
                byte[] bitmap = cpu.readMemory(toAddr(INPUT), 720);
                for (int y = 0; y < 360; y++) {
                    int row = y / 60;
                    int bit = (y % 60 - 9) / 6;
                    for (int x = 0; x < 720; x++) {
                        boolean ink = y % 60 >= 9 && bit < 7 && (bitmap[row*120+x/6] & (1<<bit)) != 0;
                        int color = row == 0 ? 0x101419 : x < 360 ? 0xBDCAD4 : 0xBCF568;
                        int bg = row == 0 ? 0xBCF568 : row % 2 == 0 ? 0x202730 : 0x171D24;
                        image.setRGB(x, y, ink ? color : bg);
                    }
                }
                var png = Path.of(getScriptArgs()[1]).resolveSibling("frame-" + frames.size() + ".png");
                javax.imageio.ImageIO.write(image, "png", png.toFile());
                frames.add(new String(cpu.readMemory(toAddr(OUTPUT), n), StandardCharsets.US_ASCII));
            }
            if (frames.isEmpty()) throw new AssertionError("No fixtures");
            Files.writeString(Path.of(getScriptArgs()[1]), String.join("\n", frames));
            println("PASS native probe and " + frames.size() + " frames");
        } finally {
            cpu.dispose();
        }
    }
}
