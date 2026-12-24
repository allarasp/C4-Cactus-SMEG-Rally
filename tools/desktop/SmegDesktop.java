import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;

// Host controls only. All display pixels arrive from the emulator process.
public final class SmegDesktop {
    final JFrame window=new JFrame("SMEG+   /   5.4.B.R8    •    Offline PowerPC lab");
    final JLabel display=new JLabel();
    final JComboBox<String> page=new JComboBox<>(new String[]{"OSD font test","OSD label only","Qt frame","Rally PPC","Qt image button","Image clip","OSD grid","Trip fields"});
    final JCheckBox ignition=new JCheckBox("Ignition",true), warning=new JCheckBox("Warning priority");
    final JSpinner speed=number(72,0,240),rpm=number(2700,0,7000),
        oil=number(94,-40,214),coolant=number(86,-40,214);
    final JComboBox<String> gear=new JComboBox<>(new String[]{"R","N","1","2","3","4","5","6"});
    final JComboBox<String> eco=new JComboBox<>(new String[]{"Off","Enabled","Standby","Fault"});
    final JButton reset=new JButton("Reset"),capture=new JButton("Save PNG");
    final JToggleButton pause=new JToggleButton("Pause");
    final JTextArea log=new JTextArea(4,70);
    final BufferedReader replies=new BufferedReader(new InputStreamReader(System.in));
    final Path dir;
    final boolean smoke;
    boolean dirty=true,busy;
    int stage;
    BufferedImage image;

    static JSpinner number(int value,int min,int max){
        return new JSpinner(new SpinnerNumberModel(value,min,max,1));
    }

    SmegDesktop(Path folder,boolean test){
        dir=folder;smoke=test;
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setResizable(false);
        var root=new JPanel(new BorderLayout(12,10));
        root.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        window.setContentPane(root);
        display.setPreferredSize(new Dimension(800,480));
        display.setOpaque(true);
        display.setBackground(Color.BLACK);
        root.add(display,BorderLayout.CENTER);
        var tools=new JPanel(new FlowLayout(FlowLayout.LEFT));
        tools.add(new JLabel("Scene"));
        tools.add(page);tools.add(pause);tools.add(reset);tools.add(capture);
        tools.add(new JLabel("Click left / right half to change scene   •   No hardware tests"));
        root.add(tools,BorderLayout.NORTH);
        var side=new JPanel(new GridLayout(0,2,6,8));
        side.add(new JLabel("SIMULATION"));side.add(ignition);
        side.add(new JLabel("Speed km/h"));side.add(speed);
        side.add(new JLabel("RPM"));side.add(rpm);
        side.add(new JLabel("Oil °C"));side.add(oil);
        side.add(new JLabel("Coolant °C"));side.add(coolant);
        side.add(new JLabel("Gear"));side.add(gear);
        side.add(new JLabel("Start & Stop"));side.add(eco);
        side.add(new JLabel("Display"));side.add(warning);
        root.add(side,BorderLayout.EAST);
        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED,Font.PLAIN,13));
        root.add(new JScrollPane(log),BorderLayout.SOUTH);
        gear.setSelectedIndex(4);eco.setSelectedIndex(1);
        for(var box:new JComboBox[]{page,gear,eco})box.addActionListener(e->dirty=true);
        for(var box:new JCheckBox[]{ignition,warning})box.addActionListener(e->dirty=true);
        for(var spinner:new JSpinner[]{speed,rpm,oil,coolant})spinner.addChangeListener(e->dirty=true);
        pause.addActionListener(e->pause.setText(pause.isSelected()?"Resume":"Pause"));
        reset.addActionListener(e->{
            pause.setSelected(false);pause.setText("Pause");
            ignition.setSelected(true);warning.setSelected(false);
            page.setSelectedIndex(0);gear.setSelectedIndex(4);eco.setSelectedIndex(1);
            speed.setValue(72);rpm.setValue(2700);oil.setValue(94);coolant.setValue(86);
            dirty=true;
        });
        capture.addActionListener(e->{
            if(image==null)return;
            try{
                Path path=Files.createTempFile(dir,"capture-",".png");
                ImageIO.write(image,"png",path.toFile());
                note("Saved "+path);
            }catch(IOException ex){note(ex.toString());}
        });
        display.addMouseListener(new MouseAdapter(){
            public void mousePressed(MouseEvent e){
                if(!dirty && !busy && !pause.isSelected())send(e.getX(),e.getY());
            }
        });
        window.pack();window.setLocationRelativeTo(null);window.setVisible(true);
        new Timer(100,e->{if(dirty && !busy && !pause.isSelected())send(-1,-1);}).start();
        if(test){
            var deadline=new Timer(30000,e->System.exit(2));
            deadline.setRepeats(false);deadline.start();
        }
    }

    void note(String text){
        log.append(text+"\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    void send(int x,int y){
        busy=true;dirty=false;
        pause.setEnabled(false);
        String request=page.getSelectedIndex()+" "+(ignition.isSelected()?1:0)+" "+speed.getValue()+" "+
            rpm.getValue()+" "+oil.getValue()+" "+coolant.getValue()+" "+(gear.getSelectedIndex()-1)+" "+
            eco.getSelectedIndex()+" "+(warning.isSelected()?1:0)+" "+x+" "+y;
        new SwingWorker<BufferedImage,Void>(){
            String reply;
            protected BufferedImage doInBackground() throws Exception {
                System.out.println(request);
                reply=replies.readLine();
                if(reply==null)throw new EOFException("Emulator stopped");
                return ImageIO.read(dir.resolve("live.png").toFile());
            }
            protected void done(){
                try{
                    busy=false;pause.setEnabled(true);
                    var next=get();
                    if(dirty)return;
                    if(next.getWidth()!=800 || next.getHeight()!=480)throw new IOException("Frame size");
                    image=next;
                    display.setIcon(new ImageIcon(image));
                    page.setSelectedIndex(Integer.parseInt(reply.substring(0,1)));
                    dirty=false;
                    note(reply.substring(2));
                    if(smoke)check();
                }catch(Exception ex){
                    ex.printStackTrace();
                    display.setIcon(null);
                    if(!smoke)JOptionPane.showMessageDialog(window,"Session stopped. See private/hmi logs.");
                    System.exit(1);
                }
            }
        }.execute();
    }

    void check() throws Exception {
        boolean lit=false;
        for(int y=0;y<480;y++)for(int x=0;x<800;x++)lit|=(image.getRGB(x,y)&0xffffff)!=0;
        if(lit==(stage==2))throw new IOException("Unexpected pixels at stage "+stage);
        switch(stage++){
            case 0 -> page.setSelectedIndex(3);
            case 1 -> {
                if(page.getSelectedIndex()!=3)throw new IOException("Navigation");
                var shot=new BufferedImage(window.getWidth(),window.getHeight(),BufferedImage.TYPE_INT_RGB);
                Graphics g=shot.createGraphics();
                window.paint(g);g.dispose();
                ImageIO.write(shot,"png",dir.resolve("desktop.png").toFile());
                warning.doClick();
            }
            case 2 -> {pause.doClick();rpm.setValue(900);gear.setSelectedIndex(0);warning.doClick();pause.doClick();}
            case 3 -> display.dispatchEvent(new MouseEvent(display,MouseEvent.MOUSE_PRESSED,
                System.currentTimeMillis(),0,700,200,1,false));
            case 4 -> {
                if(page.getSelectedIndex()!=4 || image.getRGB(321,181)!=0xff000000)throw new IOException("Image button");
                display.dispatchEvent(new MouseEvent(display,MouseEvent.MOUSE_PRESSED,
                    System.currentTimeMillis(),0,400,240,1,false));
            }
            case 5 -> {
                if(image.getRGB(321,181)!=-1)throw new IOException("Button press");
                page.setSelectedIndex(5);
            }
            case 6 -> page.setSelectedIndex(6);
            case 7 -> {speed.setValue(51);page.setSelectedIndex(7);}
            case 8 -> display.dispatchEvent(new MouseEvent(display,MouseEvent.MOUSE_PRESSED,
                System.currentTimeMillis(),0,400,240,1,false));
            case 9 -> reset.doClick();
            case 10 -> System.exit(page.getSelectedIndex()==0 && rpm.getValue().equals(2700)?0:1);
        }
    }

    public static void main(String[] args){
        SwingUtilities.invokeLater(()->new SmegDesktop(Path.of(args[0]),args[1].equals("--smoke")));
    }
}
