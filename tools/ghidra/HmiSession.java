// Isolated emulator for reviewed 5.4 AUDIO_BT paths. Never writes to the project.
import ghidra.app.script.GhidraScript;
import ghidra.app.emulator.EmulatorHelper;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import javax.imageio.ImageIO;

public class HmiSession extends GhidraScript {
    static final long RAM=0x30000000L, FONT=RAM, ITEM=RAM+256, TEXT=RAM+512,
        DISPLAY=RAM+1024, TABLE=RAM+1280, POINT=RAM+1536, STACK=RAM+65536,
        EXIT=RAM+131072, PRINT=EXIT+4;
    EmulatorHelper cpu;
    final TreeMap<Long,String> code=new TreeMap<>();
    final Map<String,Long> address=new HashMap<>();
    final Map<Long,String> services=new HashMap<>();
    final List<int[]> placements=new ArrayList<>();
    final Map<Long,Integer> allocations=new HashMap<>();
    static final long WIDGET=RAM+2048, DATA=WIDGET+128, GEOMETRY=DATA+512, STYLE=GEOMETRY+128;
    final Set<Long> nested=new HashSet<>();
    long heap, vertices, uv;
    int[] bounds;
    final List<int[]> outlines=new ArrayList<>();
    int lines, rectangles;
    byte[] tuner;
    boolean visible;
    int steps,tunerX,tunerY;
    byte[] atlas;
    BufferedImage frame;
    Path folder;

    void symbols(Path file, String hash, boolean app) throws Exception {
        byte[] bytes=Files.readAllBytes(file);
        if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(hash))
            throw new IllegalArgumentException("Unreviewed map");
        for (String line:new String(bytes,StandardCharsets.US_ASCII).lines().toList()) {
            String[] f=line.split("\\s+");
            if (!f[1].equals("T") && !(app && f[1].equals("W") && f[2].contains("qt_memfill_template"))) continue;
            long a=Long.parseLong(f[0],16);
            if (app) code.put(a,f[2]);
            address.put(f[2],a);
        }
    }

    final Map<String,Long> cache=new HashMap<>();
    long lookupSymbol(String suffix) {
        if(cache.containsKey(suffix)) return cache.get(suffix);
        var hits=address.entrySet().stream().filter(e->e.getKey().endsWith(suffix)).toList();
        if (hits.size()!=1) throw new IllegalArgumentException("Ambiguous or missing "+suffix);
        cache.put(suffix,hits.get(0).getValue());
        return hits.get(0).getValue();
    }

    long reg(int i) {return cpu.readRegister("r"+i).longValue() & 0xffffffffL;}
    void put(long p,long v) {cpu.writeMemoryValue(toAddr(p),4,v);}
    int word(long p) {return ByteBuffer.wrap(cpu.readMemory(toAddr(p),4)).getInt();}
    int octet(long p) {return cpu.readMemoryByte(toAddr(p)) & 255;}
    void require(boolean ok,String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    void service(String op) {
        long a=reg(3), b=reg(4), result=0;
        switch(op) {
        case "strlen":
            require(a==TEXT,"Unexpected input pointer");
            while(result<80 && octet(a+result)!=0) result++;
            require(result<80,"String limit");
            break;
        case "strcpy":
            require(b==TEXT && allocations.containsKey(a),"Copy arguments");
            byte[] data=cpu.readMemory(toAddr(b),allocations.get(a));
            require(data[data.length-1]==0,"String termination");
            cpu.writeMemory(toAddr(a),data);
            result=a;
            break;
        case "alloc":
            require(a>0 && a<=6400 && heap+a<RAM+32000,"Allocation limit");
            result=heap;
            allocations.put(heap,(int)a);
            heap+=(a+15)&~15L;
            break;
        case "free":
            require(allocations.remove(a)!=null,"Invalid release");
            break;
        case "instance": result=DISPLAY; break;
        case "present": result=1; break;
        case "clear": tuner=null; visible=false; break;
        case "show": visible=true; break;
        case "noop": break;
        case "style": result=STYLE; break;
        case "option":
            cpu.writeMemory(toAddr(a),new byte[72]);
            break;
        case "control":
            require(b==47,"Unexpected Qt control");
            long p=reg(5);
            bounds=new int[]{word(p+16),word(p+20),word(p+24),word(p+28),word(p+44)};
            break;
        case "rects":
            require(reg(5)==1,"Unexpected rectangle count");
            // A one-pixel aliased pen reaches the far edge at origin + width/height.
            int x=word(b),y=word(b+4),x2=word(b+8)+1,y2=word(b+12)+1;
            require(x>=0 && x2<800 && x<=x2 && y>=0 && y2<480 && y<=y2,"Invalid Qt bounds");
            println("Painter rect "+x+" "+y+" "+x2+" "+y2);
            outlines.add(new int[]{x,y,x2,y2});
            rectangles++;
            break;
        case "label":
            require(a==DISPLAY && reg(6)>=currentProgram.getMinAddress().getOffset() &&
                reg(6)<=currentProgram.getMaxAddress().getOffset(),"Unexpected label");
            int len=0;
            while(len<64 && octet(reg(6)+len)!=0)len++;
            require(len>0 && len<64,"Bad label");
            tuner=cpu.readMemory(toAddr(reg(6)),len);
            tunerX=(int)b; tunerY=(int)reg(5);
            break;
        case "enqueue":
            require(a==DISPLAY && reg(6)>=STACK-48 && reg(6)<STACK,"Unexpected display object");
            placements.add(new int[]{(int)b,(int)reg(5),octet(reg(6))});
            break;
        case "enable": case "disable": break;
        case "vertices": vertices=reg(6); break;
        case "texture": uv=reg(6); break;
        case "draw": draw((int)reg(5)); break;
        default: throw new IllegalStateException(op);
        }
        cpu.writeRegister("r3",result);
        cpu.writeRegister(cpu.getPCRegister(),cpu.readRegister("LR").longValue());
    }

    int call(String suffix,int budget,long... args) throws Exception {
        long start=lookupSymbol(suffix), end=code.higherKey(start);
        cpu.writeRegister("LR",EXIT);
        cpu.writeRegister("r1",STACK);
        for(int i=0;i<args.length;i++) cpu.writeRegister("r"+(3+i),args[i]);
        cpu.writeRegister(cpu.getPCRegister(),start);
        for(int i=0;i<budget;i++){
            long pc=cpu.getExecutionAddress().getOffset();
            if(pc==EXIT){
                require(reg(1)==STACK,"Unbalanced stack");
                return (int)reg(3);
            }
            String op=services.get(pc);
            if(op!=null){service(op);continue;}
            if(pc<start || pc>=end){
                var label=code.floorEntry(pc);
                require(label!=null && (nested.contains(label.getKey()) ||
                    (label.getValue().contains("C_FontOSD") &&
                    label.getValue().contains("Get") && pc-label.getKey()<8)),
                    "Unresolved dependency in "+suffix+" at "+Long.toHexString(pc));
            }
            steps++;
            require(cpu.step(monitor),"PPC failure "+cpu.getLastError());
        }
        throw new IllegalStateException("Instruction limit in "+suffix);
    }

    void init(Path p) throws Exception {
        require("dc3752f4924ef548009406f86699f7ddf3ac8ab044c5b8d6d062fd790d8d1554".equals(currentProgram.getExecutableSHA256()),"Wrong application");
        symbols(p.resolve("AUDIO_BTabs_symbols_base.txt"),"4f35f671d5bef9afed618446fa29412b02bbfd77cb51299af85e75439dfadb7c",true);
        symbols(p.resolve("AUDIO_BTsymbols_bsp.txt"),"92da34964b2570af2c2edc21f3a8134c1923fbe4322cad4e61e04f474887ed62",false);
        for(String[] pair:new String[][]{{"strlen","strlen"},{"strcpy","strcpy"},{"_ZnajRKSt9nothrow_t","alloc"},{"_ZdaPv","free"},
                {"glEnableClientState","enable"},{"glDisableClientState","disable"},{"glVertexPointer","vertices"},
                {"glTexCoordPointer","texture"},{"glDrawArrays","draw"}})
            services.put(Objects.requireNonNull(address.get(pair[0]),pair[0]),pair[1]);
        services.put(lookupSymbol("OnScreenDisplay11HasInstanceEv"),"present");
        services.put(lookupSymbol("OnScreenDisplay8InstanceEv"),"instance");
        services.put(PRINT,"enqueue");
        for(int i=0;i<32;i++){cpu.writeRegister("r"+i,0);cpu.writeRegister("f"+i,0);}
        for(int i=0;i<8;i++)cpu.writeRegister("cr"+i,0);
        cpu.writeRegister("xer_so",0);
        for(var register:currentProgram.getLanguage().getRegisters())
            if(register.getName().startsWith("fp_"))cpu.writeRegister(register,0);
        put(DISPLAY,TABLE);put(TABLE+28,PRINT);
        call("9C_FontOSDC1Ev",64,FONT);
        require(call("FontOSD10InitializeEv",128,FONT)==1,"Font initialization");
        require(word(FONT+4)==256 && word(FONT+8)==256,"Unexpected atlas");
        atlas=cpu.readMemory(toAddr(call("FontOSD7GetDataEv",8,FONT)),65536);
        call("C_OnScreenDisplay_DisplayFont",10000);
        require(placements.size()==255,"Unexpected character count "+placements.size());
        println("Firmware placed "+placements.size()+" glyphs");
        services.put(PRINT,"label");
        services.put(PRINT+4,"show"); services.put(PRINT+8,"clear");
        put(TABLE+8,PRINT+4);put(TABLE+12,PRINT+8);
        services.put(lookupSymbol("I_OnScreenDisplay4InitEv"),"instance");
        nested.add(lookupSymbol("9CMMStringC1Ev"));
        nested.add(lookupSymbol("9CMMStringD1Ev"));
        call("AFTT_DisplayOsdInformationEv",256,WIDGET);
        require(visible && tuner!=null,"Missing original label");
        for(String suffix:new String[]{"6QFrame9drawFrameEP8QPainter","6QFrame9frameRectEv","7QWidget12contentsRectEv"})
            nested.add(lookupSymbol(suffix));
        for(String suffix:new String[]{"8QPainterC1EP12QPaintDevice","8QPainterD1Ev","12QStyleOption4initEPK7QWidget",
            "12QStyleOptionD2Ev","K8QPainter3penEv","4QPenC1ERKS_","K8QPainter5brushEv","6QBrushC1ERKS_",
            "8QPainter6setPenERK6QColor","8QPainter8setBrushEN2Qt10BrushStyleE","8QPainter6setPenERK4QPen",
            "8QPainter8setBrushERK6QBrush","6QBrushD1Ev","4QPenD1Ev"})
            services.put(lookupSymbol(suffix),"noop");
        services.put(lookupSymbol("19QStyleOptionFrameV3C1Ev"),"option");
        services.put(lookupSymbol("K7QWidget5styleEv"),"style");
        services.put(lookupSymbol("8QPainter9drawRectsEPK5QRecti"),"rects");
        services.put(PRINT+12,"control");
        cpu.writeMemory(toAddr(WIDGET),new byte[1024]);
        put(WIDGET+4,DATA);put(WIDGET+16,GEOMETRY);
        put(STYLE,STYLE+16);put(STYLE+16+92,PRINT+12);
    }

    void line(int x,int y,byte[] text,double scale) throws Exception {
        heap=RAM+4096;
        cpu.writeMemory(toAddr(TEXT),Arrays.copyOf(text,text.length+1));
        call("StringOSDC1Ev",64,ITEM);
        cpu.writeRegister("f1",Double.doubleToLongBits(scale));
        call("StringOSD3SetEhhhPKhfmmPKNS_9I_FontOSDE",20000,ITEM,x,y,0,TEXT,0xff000000L,0xffffffffL,FONT);
        call("StringOSD10DisplayBoxEv",128,ITEM);
        call("StringOSD11DisplayTextEv",128,ITEM);
        call("StringOSDD1Ev",128,ITEM);
        require(allocations.isEmpty(),"Leaked allocation");
    }

    void draw(int n) {
        require(reg(3)==5 && reg(4)==0 && n%4==0 && n<=320,"Unsupported GL draw");
        if(uv==0){
            require(vertices==ITEM+24 && n==4,"Box geometry");
            return; // the software surface is already black
        }
        require(allocations.getOrDefault(uv,0)==20*n && vertices==uv+8,"Vertex bounds");
        var data=ByteBuffer.wrap(cpu.readMemory(toAddr(uv),20*n));
        for(int i=0;i<n;i+=4){
            int p=i*20;
            int x=Math.round(data.getFloat(p+8)), y=Math.round(data.getFloat(p+32));
            int w=Math.round(data.getFloat(p+48))-x, h=Math.round(data.getFloat(p+12))-y;
            int u=Math.round(data.getFloat(p)*256),v=Math.round(data.getFloat(p+24)*256);
            int tw=Math.round(data.getFloat(p+40)*256)-u,th=Math.round(data.getFloat(p+4)*256)-v;
            require(w>0 && w<=64 && h>0 && h<=128 && tw==8 && th==16 &&
                u>=0 && v>=0 && u+tw<=256 && v+th<=256,"Unsupported glyph");
            for(int j=0;j<h;j++) for(int k=0;k<w;k++){
                if(x+k<0 || y+j<0 || x+k>=800 || y+j>=480)continue;
                int a=atlas[(v+j*th/h)*256+u+k*tw/w]&255;
                frame.setRGB(x+k,y+j,a*0x010101);
            }
        }
        lines++;
        uv=0;
    }

    void qtFrame(int width,int height,int thickness) throws Exception {
        put(GEOMETRY+24,width-1);put(GEOMETRY+28,height-1);
        put(DATA+280,0x11); // plain box
        cpu.writeMemoryValue(toAddr(DATA+284),2,thickness);
        bounds=null; rectangles=0; outlines.clear();
        call("6QFrame10paintEventEP11QPaintEvent",512,WIDGET,0);
        require(bounds!=null,"No style dispatch");
        println("Qt control "+Arrays.toString(bounds));
        call("qDrawPlainRectP8QPainteriiiiRK6QColoriPK6QBrush",1024,
            STYLE,bounds[0],bounds[1],bounds[2]-bounds[0]+1,bounds[3]-bounds[1]+1,STYLE,bounds[4],0);
        require(rectangles==thickness,"Missing primitive");
        // Finish the guest paint call before re-entering PowerPC for each span.
        for(int[] r:outlines){
            span(r[0],r[1],r[2]-r[0]+1,1,0);
            span(r[0],r[3],r[2]-r[0]+1,1,0);
            span(r[0],r[1],r[3]-r[1]+1,0,1);
            span(r[2],r[1],r[3]-r[1]+1,0,1);
        }
    }

    void span(int x,int y,int length,int dx,int dy) throws Exception {
        long buffer=RAM+72000;
        cpu.writeMemory(toAddr(buffer),new byte[length*4]);
        call("qt_memfill_templateIjjEvPT_T0_i",5000,buffer,0xffffffffL,length);
        var pixels=ByteBuffer.wrap(cpu.readMemory(toAddr(buffer),length*4));
        for(int i=0;i<length;i++){
            int pixel=pixels.getInt();
            require(pixel==-1,"Qt span mismatch");
            frame.setRGB(x+i*dx,y+i*dy,pixel);
        }
    }

    void begin(){frame=new BufferedImage(800,480,BufferedImage.TYPE_INT_RGB);lines=0;}

    void save(String name) throws Exception {
        ImageIO.write(frame,"png",folder.resolve(name+".png").toFile());
    }

    void verifyWrites() {
        // Ghidra also reports p-code temporaries and CPU registers.
        for(var range:cpu.getTrackedMemoryWriteSet().getAddressRanges()){
            if(!range.getMinAddress().isMemoryAddress())continue;
            require(range.getMinAddress().getOffset()>=RAM && range.getMaxAddress().getOffset()<EXIT,
                "Write outside simulation arena: "+range);
        }
    }

    // Load only the freshly built project ELF into a separate emulated address range.
    long rallyStart, rallyEnd, rallyEntry;
    static final long SIGNAL=RAM+33000, RESULT=SIGNAL+512;
    void loadPanel(Path folder) throws Exception {
        byte[] image=Files.readAllBytes(folder.resolve("panel.elf"));
        var elf=ByteBuffer.wrap(image);
        require(elf.getInt(0)==0x7f454c46 && elf.get(4)==1 && elf.get(5)==2 &&
            elf.getShort(18)==20 && elf.getShort(42)==32,"Expected PowerPC ELF32 BE");
        for(int i=0;i<elf.getShort(44);i++){
            int h=elf.getInt(28)+i*32;
            if(elf.getInt(h)!=1)continue;
            int offset=elf.getInt(h+4),start=elf.getInt(h+8),size=elf.getInt(h+16),length=elf.getInt(h+20);
            require(start>=0x10000000 && start<0x10100000 && size>=0 && length>=size &&
                length<131072 && offset>=0 && offset<=image.length-size,"Invalid panel segment");
            byte[] data=new byte[length];
            System.arraycopy(image,offset,data,0,size);
            cpu.writeMemory(toAddr(start),data);
            if((elf.getInt(h+24)&1)!=0){rallyStart=start;rallyEnd=start+size;}
        }
        for(String row:Files.readAllLines(folder.resolve("exports.txt")))
            if(row.endsWith(" T rally_render")) rallyEntry=Long.parseLong(row.split(" ")[0],16);
        require(rallyEntry>=rallyStart && rallyEntry<rallyEnd,"Missing native renderer");
    }

    String nativeText(byte[] sample,boolean granted) throws Exception {
        cpu.writeMemory(toAddr(SIGNAL),sample);
        cpu.writeMemory(toAddr(RESULT),new byte[128]);
        cpu.writeRegister("r1",STACK);
        cpu.writeRegister("r3",SIGNAL);
        cpu.writeRegister("r4",RESULT);
        cpu.writeRegister("r5",granted?1:0);
        cpu.writeRegister("LR",EXIT);
        cpu.writeRegister(cpu.getPCRegister(),rallyEntry);
        for(int i=0;i<20000;i++){
            long pc=cpu.getExecutionAddress().getOffset();
            if(pc==EXIT){
                require(reg(1)==STACK && reg(3)<=128 && (reg(3)>0)==granted,"Renderer return");
                require(Arrays.equals(cpu.readMemory(toAddr(SIGNAL),sample.length),sample),"Modified snapshot");
                if(!granted)return "";
                return new String(cpu.readMemory(toAddr(RESULT),(int)reg(3)),StandardCharsets.US_ASCII);
            }
            require(pc>=rallyStart && pc<rallyEnd,"Unexpected renderer call");
            steps++;
            require(cpu.step(monitor),"Renderer execution failed");
        }
        throw new IllegalStateException("Native instruction limit");
    }

    record Snapshot(boolean ignition,int speed,int rpm,int oil,int coolant,int gear,int eco) {
        Snapshot {
            if(speed<0 || speed>240 || rpm<0 || rpm>7000 || oil< -40 || oil>214 ||
                coolant< -40 || coolant>214 || gear< -1 || gear>6 || eco<0 || eco>3)
                throw new IllegalArgumentException("Invalid simulation input");
        }
    }

    // Value-level stand-in for a received D-Bus update. No connection or bus messages.
    byte[] readSnapshot(Snapshot s) throws Exception {
        put(SIGNAL+44,s.ignition()?1:0);
        int off=call("ProxySystemStatus8IsAPCOffEv",16,SIGNAL);
        require((off==0)==s.ignition(),"Ignition proxy");
        var pair=ByteBuffer.allocate(8).putShort((short)s.oil()).putShort((short)256)
            .putShort((short)s.coolant()).putShort((short)256);
        cpu.writeMemory(toAddr(SIGNAL+96),pair.array());
        call("28GetReceivedFluidsTemperatureER21t_fluids_temperatures",32,SIGNAL,RESULT);
        var received=ByteBuffer.wrap(cpu.readMemory(toAddr(RESULT),8));
        require(Arrays.equals(pair.array(),received.array()),"Fluid cache");
        byte q=(byte)(off==0?1:0);
        return new byte[]{q,(byte)(received.getShort(0)+40),q,(byte)(received.getShort(4)+40),
            q,(byte)(s.speed()*100>>8),(byte)(s.speed()*100),q,(byte)(s.gear()==-1?1:0),q,(byte)s.eco()};
    }

    String rally(Snapshot s,boolean grant) throws Exception {
        String text=nativeText(readSnapshot(s),grant);
        if(grant){
            int y=1;
            for(String row:text.split("\n")){
                line(2,y,row.getBytes(StandardCharsets.US_ASCII),2);
                y+=2;
            }
        }
        return text;
    }

    int touch(int page,int x,int y) throws Exception {
        require(x>=0 && x<800 && y>=0 && y<480,"Touch outside display");
        put(POINT,0);put(POINT+4,0);put(POINT+8,399);put(POINT+12,479);
        put(POINT+16,x);put(POINT+20,y);
        int left=call("QRect8containsERK6QPointb",200,POINT,POINT+16,0);
        require(left==(x<400?1:0),"Unexpected hit test");
        return (page+(left==1?3:1))%4;
    }

    BufferedImage fontFrame;
    String render(int page,Snapshot sample,boolean warning) throws Exception {
        begin();
        String status;
        if(warning || !sample.ignition()){
            require(rally(sample,false).isEmpty() && lines==0,"Display not released");
            status=warning?"Simulated warning owns display":"Simulated ignition off";
        } else switch(page){
            case 0 -> {frame=fontFrame;status="Original font test (cached)";}
            case 1 -> {line(tunerX,tunerY,tuner,2);status="Original label only. No tuner test running.";}
            case 2 -> {qtFrame(800,480,3);status="Original QFrame with host style and painter";}
            case 3 -> {
                rally(sample,true);
                String gear=switch(sample.gear()){case -1 -> "R"; case 0 -> "N"; default -> ""+sample.gear();};
                String sim="SIM RPM  "+sample.rpm()+"   GEAR "+gear;
                line(2,13,sim.getBytes(StandardCharsets.US_ASCII),2);
                status="Rally PPC + firmware OSD. Synthetic inputs and host RPM/gear row.";
            }
            default -> throw new IllegalArgumentException("Invalid page");
        }
        verifyWrites();
        return status;
    }

    void desktop(String classes,String mode) throws Exception {
        var child=new ProcessBuilder("/usr/bin/java","-cp",classes,"SmegDesktop",folder.toString(),mode)
            .redirectError(folder.resolve("desktop.log").toFile()).start();
        try(var requests=child.inputReader(); var replies=new PrintWriter(child.getOutputStream(),true)){
            String request;
            int count=0;
            while((request=requests.readLine())!=null){
                int before=steps;
                int[] v=Arrays.stream(request.split(" ")).mapToInt(Integer::parseInt).toArray();
                require(v.length==11,"Bad desktop request");
                int page=v[0];
                var s=new Snapshot(v[1]==1,v[2],v[3],v[4],v[5],v[6],v[7]);
                boolean warning=v[8]==1;
                if(v[9]>=0 && !warning && s.ignition())page=touch(page,v[9],v[10]);
                String status=render(page,s,warning)+"  |  "+(steps-before)+" PPC steps";
                save("live");
                println(request+" -> "+status);
                replies.println(page+" "+status);
                count++;
            }
            require(child.waitFor()==0 && (!mode.equals("--smoke") || count>=5),"Desktop failed, see desktop.log");
        } finally {child.destroy();}
    }

    public void run() throws Exception {
        cpu=new EmulatorHelper(currentProgram);
        try {
            folder=Path.of(getScriptArgs()[1]);
            loadPanel(Path.of(getScriptArgs()[2]));
            cpu.enableMemoryWriteTracking(true);
            init(Path.of(getScriptArgs()[0]));
            begin();line(tunerX,tunerY,tuner,2);save("tuner");
            begin();qtFrame(107,73,2);
            require(frame.getRGB(106,72)==-1 && frame.getRGB(107,72)==0xff000000,"Qt extent");
            begin();qtFrame(800,480,3);save("frame");
            begin();
            for(int[] item:placements)line(item[0],item[1],new byte[]{(byte)item[2]},1.5);
            save("font");fontFrame=frame;
            require(lines==255 && placements.get(64)[2]==65,"Missing glyphs");
            begin();
            Snapshot demo=new Snapshot(true,72,2700,94,86,3,1);
            String text=rally(demo,true);
            require(text.contains("94 C") && text.contains("72 km/h") && lines==6,"Native transfer");

            require(rally(demo,false).isEmpty() && lines==6,"Revocation failed");
            require(touch(0,399,0)==3 && touch(3,400,479)==0,"Touch boundary");
            render(3,demo,true);
            require(Arrays.stream(((java.awt.image.DataBufferInt)frame.getRaster().getDataBuffer()).getData())
                .allMatch(p->p==0),"Stale pixels");
            render(3,new Snapshot(false,0,0,0,0,0,0),false);
            begin();
            String reverse=rally(new Snapshot(true,0,800,-15,75,-1,3),true);
            require(reverse.contains("YES") && reverse.contains("FAULT") && reverse.contains("-15 C"),"Reverse test");
            render(3,demo,false);
            save("rally");
            if(!getScriptArgs()[4].equals("--test"))desktop(getScriptArgs()[3],getScriptArgs()[4]);
            println("PASS original OSD and Qt frame, steps="+steps);
        } finally {cpu.dispose();}
    }
}
