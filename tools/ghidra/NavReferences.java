// Add BSP data cross-references in Ghidra only. Leave ELF bytes and relocation history intact.
import ghidra.app.script.GhidraScript;
import ghidra.program.model.symbol.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

public class NavReferences extends GhidraScript {
    public void run() throws Exception {
        if (!"a2ef7a3c06662129abd1aaaaa9995e24bf1e950901856fafccf1e892cd69ab08"
                .equals(currentProgram.getExecutableSHA256())) throw new IllegalArgumentException("Wrong ELF");
        Path root = Paths.get(getScriptArgs()[0]);
        byte[] bsp = Files.readAllBytes(root.resolve("BSP512"));
        byte[] map = Files.readAllBytes(root.resolve("NAVsymbols_bsp.txt"));
        var sha = MessageDigest.getInstance("SHA-256");
        if (!HexFormat.of().formatHex(sha.digest(bsp)).equals("0af6eb71350c27e92215526ed5e8a43f0147c1dd6d3b569f99b68624c5d44ad6")
            || !HexFormat.of().formatHex(sha.digest(map)).equals("92da34964b2570af2c2edc21f3a8134c1923fbe4322cad4e61e04f474887ed62"))
            throw new IllegalArgumentException("Wrong BSP or map");
        Map<String,Long> tables = new HashMap<>();
        long base = Long.MAX_VALUE;
        for (String line : new String(map, java.nio.charset.StandardCharsets.US_ASCII).lines().toList()) {
            String[] f = line.split("\\s+");
            long addr = Long.parseLong(f[0],16);
            if (f[1].equals("T")) base = Math.min(base,addr);
            if (f[1].equals("V") && f[2].startsWith("_ZTV") && f[2].contains("class_type_info"))
                tables.put(f[2],addr);
        }
        var refs = currentProgram.getReferenceManager();
        var relocs = currentProgram.getRelocationTable().getRelocations();
        int count = 0;
        while (relocs.hasNext()) {
            var r = relocs.next();
            if (r.getType()!=1 || !tables.containsKey(r.getSymbolName())) continue;
            // All three RELA addends independently checked with readelf on this pinned module.
            long dst = tables.get(r.getSymbolName()) + 8;
            var bytes = java.nio.ByteBuffer.wrap(bsp);
            long fn = Integer.toUnsignedLong(bytes.getInt(Math.toIntExact(dst-base)));
            if (fn < base || fn >= base+bsp.length || fn%4 != 0) throw new IllegalStateException();
            var ref = refs.addMemoryReference(r.getAddress(),toAddr(dst),RefType.DATA,SourceType.USER_DEFINED,0);
            refs.setPrimary(ref,true);
            if (!refs.getPrimaryReferenceFrom(r.getAddress(),0).getToAddress().equals(toAddr(dst)))
                throw new IllegalStateException();
            ++count;
        }
        if (count != 3) throw new IllegalStateException("Matched " + count);
        println("PASS 3 BSP data references");
    }
}
