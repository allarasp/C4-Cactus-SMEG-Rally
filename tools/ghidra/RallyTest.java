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
        cpu.writeRegister("r4", OUTPUT);
        for (int step = 0; step < 20000; step++) {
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
