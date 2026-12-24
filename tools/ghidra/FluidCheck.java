// Run only against the reviewed AUDIO_BT base in a read-only Ghidra project.
import ghidra.app.script.GhidraScript;
import ghidra.app.emulator.EmulatorHelper;
import java.nio.file.*;
import java.util.*;

public class FluidCheck extends GhidraScript {
    private static final String HASH = "dc3752f4924ef548009406f86699f7ddf3ac8ab044c5b8d6d062fd790d8d1554";
    private static final long INPUT = 0x30000000L, OUTPUT = INPUT + 4096;

    private void steps(EmulatorHelper cpu, long pc, int count) throws Exception {
        cpu.writeRegister(cpu.getPCRegister(), pc);
        for (int i = 0; i < count; ++i) {
            if (cpu.getExecutionAddress().getOffset() != pc + 4*i || !cpu.step(monitor))
                throw new IllegalStateException("Unexpected instruction flow");
        }
    }

    public void run() throws Exception {
        if (!HASH.equals(currentProgram.getExecutableSHA256()))
            throw new IllegalArgumentException("Unreviewed program");
        byte[] map = Files.readAllBytes(Paths.get(getScriptArgs()[0]));
        if (!HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(map))
                .equals("4f35f671d5bef9afed618446fa29412b02bbfd77cb51299af85e75439dfadb7c"))
            throw new IllegalArgumentException("Unreviewed map");
        long oil = 0, water = 0, getter = 0;
        for (String line : Files.readAllLines(Paths.get(getScriptArgs()[0]))) {
            String[] fields = line.split("\\s+");
            if (!fields[1].equals("T")) continue;
            long addr = Long.parseLong(fields[0], 16);
            String name = fields[2];
            if (name.contains("TEMP_NIVEAU20GetFluidsTemperature")) oil = addr;
            if (name.contains("LENTES20GetFluidsTemperature")) water = addr;
            if (name.contains("28GetReceivedFluidsTemperature")) getter = addr;
        }
        if (oil == 0 || water == 0 || getter == 0) throw new IllegalArgumentException("Missing labels");
        EmulatorHelper cpu = new EmulatorHelper(currentProgram);
        try {
            for (int i = 0; i < 256; ++i) {
                byte[] expected = {0,0,0,85,0,0,0,42};
                cpu.writeMemory(toAddr(OUTPUT), expected.clone());
                for (int j = 0; j < 2; ++j) {
                    int raw = j == 0 ? i : 255-i;
                    cpu.writeMemory(toAddr(INPUT), new byte[]{0,(byte)(255-i),(byte)i});
                    cpu.writeRegister("r9", INPUT);
                    cpu.writeRegister("r29", OUTPUT);
                    // Only the straight-line arithmetic and stores between external calls.
                    steps(cpu, (j == 0 ? oil : water) + 16*4, 17);
                    expected[4*j] = (byte)((raw-40) >> 8);
                    expected[4*j+1] = (byte)(raw-40);
                    expected[4*j+2] = (byte)(raw == 255 ? 0 : 1);
                }
                if (!Arrays.equals(expected, cpu.readMemory(toAddr(OUTPUT),8)))
                    throw new AssertionError("Decoder mismatch at " + i);
                cpu.writeRegister("r3", OUTPUT-96);
                cpu.writeRegister("r4", INPUT);
                cpu.writeRegister("LR", INPUT+128);
                steps(cpu, getter, 10);
                if (!Arrays.equals(expected, cpu.readMemory(toAddr(INPUT),8)) ||
                    cpu.readRegister("r3").signum() != 0 || cpu.getExecutionAddress().getOffset() != INPUT+128)
                    throw new AssertionError("Getter mismatch at " + i);
            }
            println("PASS 512 conversions and 256 getter returns");
        } finally {
            cpu.dispose();
        }
    }
}
