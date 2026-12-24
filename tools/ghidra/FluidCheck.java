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
        long reverse = 0, availability = 0;
        long oil = 0, water = 0, getter = 0, server = 0, setter = 0, speed = 0;
        for (String line : Files.readAllLines(Paths.get(getScriptArgs()[0]))) {
            String[] fields = line.split("\\s+");
            if (!fields[1].equals("T")) continue;
            long addr = Long.parseLong(fields[0], 16);
            String name = fields[2];
            if (name.endsWith("LENTES10GetRevGearEPi")) reverse = addr;
            if (name.contains("STT_ET_HY19GetStopAndStartData")) availability = addr;
            if (name.contains("TEMP_NIVEAU20GetFluidsTemperature")) oil = addr;
            if (name.contains("LENTES20GetFluidsTemperature")) water = addr;
            if (name.contains("VhlInfo_SERVER20GetFluidsTemperature")) server = addr;
            if (name.contains("27SetFluidsTemperature")) setter = addr;
            if (name.endsWith("RAPIDES12GetInstSpeedERtRb")) speed = addr;
            if (name.contains("28GetReceivedFluidsTemperature")) getter = addr;
        }
        if (reverse == 0 || availability == 0) throw new IllegalArgumentException("Missing status labels");
        if (server == 0 || setter == 0 || speed == 0 || oil == 0 || water == 0 || getter == 0) throw new IllegalArgumentException("Missing labels");
        EmulatorHelper cpu = new EmulatorHelper(currentProgram);
        try {
            cpu.writeRegister("xer_so", 0);
            for (int j = 0; j < 7; ++j) cpu.writeRegister("cr" + j, 0);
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
                // Server field copy only. The D-Bus transport is not emulated.
                cpu.writeRegister("r1", OUTPUT-8);
                cpu.writeRegister("r29", INPUT);
                cpu.writeMemory(toAddr(INPUT), new byte[8]);
                steps(cpu, server + 14*4, 8);
                cpu.writeMemory(toAddr(OUTPUT), new byte[]{0,0,0,85,0,0,0,42});
                cpu.writeRegister("r3", OUTPUT-96);
                cpu.writeRegister("r4", INPUT);
                steps(cpu, setter + 3*4, 12);
                cpu.writeMemory(toAddr(INPUT), new byte[8]);
                cpu.writeRegister("r3", OUTPUT-96);
                cpu.writeRegister("r4", INPUT);
                cpu.writeRegister("LR", INPUT+128);
                steps(cpu, getter, 10);
                if (!Arrays.equals(expected, cpu.readMemory(toAddr(INPUT),8)) ||
                    cpu.readRegister("r3").signum() != 0 || cpu.getExecutionAddress().getOffset() != INPUT+128)
                    throw new AssertionError("Getter mismatch at " + i);
            }
            println("PASS 512 conversions and 256 server/setter/getter checks");
            for (int raw : new int[]{0, 1, 99, 100, 101, 12345, 65534, 65535}) {
                for (int flag : new int[]{0, 1}) {
                    byte[] sample = new byte[8];
                    sample[2] = (byte)(raw >> 8);
                    sample[3] = (byte)raw;
                    sample[7] = (byte)(flag << 7);
                    cpu.writeMemory(toAddr(INPUT), sample);
                    cpu.writeMemoryValue(toAddr(INPUT+64),4,INPUT);
                    cpu.writeRegister("r31", INPUT+64-808);
                    cpu.writeRegister("r30", OUTPUT);
                    cpu.writeRegister("r29", OUTPUT+2);
                    steps(cpu, speed + 16*4, 24);
                    if (cpu.getExecutionAddress().getOffset() != speed + (raw == 65535 ? 43 : 40)*4)
                        throw new AssertionError("Unexpected speed branch");
                    if (raw != 65535) steps(cpu, speed + 40*4, 3);
                    steps(cpu, speed + 43*4, 6);
                    byte[] result = cpu.readMemory(toAddr(OUTPUT),3);
                    if (Short.toUnsignedInt(java.nio.ByteBuffer.wrap(result).getShort()) != raw/100 ||
                        result[2] != (raw == 65535 ? 0 : flag))
                        throw new AssertionError("Speed mismatch at " + raw);
                }
            }
            println("PASS 16 speed checks");
            // Test only extraction from synthetic in-memory objects. No traffic or control.
            for (int i = 0; i < 256; i++) {
                cpu.writeMemory(toAddr(INPUT), new byte[]{(byte)i});
                cpu.writeRegister("r31", INPUT-31);
                cpu.writeRegister("r29", OUTPUT);
                steps(cpu, reverse + 13*4, 4);
                if (java.nio.ByteBuffer.wrap(cpu.readMemory(toAddr(OUTPUT),4)).getInt() != (i >> 7))
                    throw new AssertionError("Reverse flag mismatch");
                cpu.writeRegister("r11", INPUT-3);
                cpu.writeRegister("r31", OUTPUT);
                steps(cpu, availability + 37*4, 5);
                if (java.nio.ByteBuffer.wrap(cpu.readMemory(toAddr(OUTPUT+4),4)).getInt() != (i >> 6))
                    throw new AssertionError("Availability field mismatch");
            }
            println("PASS 256 reverse and 256 availability extractions");
        } finally {
            cpu.dispose();
        }
    }
}
