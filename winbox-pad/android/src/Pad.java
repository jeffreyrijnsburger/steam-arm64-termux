package io.github.jeffreyrijnsburger.winboxpad;
import android.view.*;
import android.widget.*;
import android.os.*;
import java.net.*;
import java.nio.*;
import static android.view.KeyEvent.*;
import static android.view.MotionEvent.*;

final class Pad {
    private final TextView label;
    private final String leftStick,rightStick;
    private TextView deviceLabel, inputLabel;
    private boolean ps;
    void details(TextView device,TextView input){deviceLabel=device;inputLabel=input;}
    void playstation(boolean value){ps=value;}
    private static void update(TextView view,String text){
        if(!android.text.TextUtils.equals(view.getText(),text))view.setText(text);
    }
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final short[] axes={0,0,0,0,-32768,-32768};
    private int buttons,hat,dev=-1;
    private Controls touch;
    private Runnable repaint;
    void connect(Controls c,Runnable callback){touch=c;repaint=callback;}
    int buttons(){return touch==null?buttons|hat:touch.buttons(buttons|hat);}
    short axis(int i){
        short physical=(short)((i==4&&lt||i==5&&rt)?32767:axes[i]);
        return touch==null?physical:touch.axis(i,physical);
    }
    void changed(){send();}
    void resetInput(){if(touch!=null)touch.reset();clear();}
    private boolean lt,rt,dirty,enabled,focused=true;
    private final Rumble rumble=new Rumble();
    private volatile int feedbackDevice=-1;
    private volatile long lastFeedback;
    void focus(boolean value){
        focused=value;
        if(!value)resetInput();
        refreshOutput();
    }
    void enableRumble(boolean value){enabled=value;refreshOutput();}
    private void refreshOutput(){
        int next=active&&enabled&&focused&&rumble.select(dev)?dev:-1;
        if(next!=feedbackDevice){
            rumble.stop();lastFeedback=0;feedbackDevice=next;
        }
    }
    private String text(int id){return label.getContext().getString(id);}
    String testRumble(){
        if(dev<0)return text(R.string.no_pad_found);
        if(!rumble.select(dev))return text(R.string.no_motor_api);
        return rumble.apply(0x60006000)?text(R.string.test_sent):text(R.string.test_unavailable);
    }
    private volatile boolean active;
    private long sent;
    private volatile long ack;
    private volatile int issue;
    private ControllerChoice selected;
    private long nextScan;
    private boolean waitingForChoice;
    void selectController(){
        android.content.Context ctx=label.getContext();
        ControllerChoice next=Controllers.resolve(ctx,Controllers.connected(),dev);
        waitingForChoice=next==null&&!Controllers.preferred(ctx).isEmpty();
        if(selected!=null && (next==null || !selected.accepts(next.id,next.descriptor))){
            feedbackDevice=-1;
            rumble.disconnect();
            lastFeedback=0;
            clear();
        }
        selected=next;
        dev=next==null?-1:next.id;
        refreshOutput();
    }
    private boolean accepts(InputDevice device){
        return selected!=null && device!=null && selected.accepts(device.getId(),device.getDescriptor())
            && !device.isVirtual() && device.getKeyboardType()!=InputDevice.KEYBOARD_TYPE_ALPHABETIC;
    }
    private final Object lock=new Object();
    private final byte[] packet=new byte[26];
    private final ByteBuffer buf=ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN);
    private final Runnable render=new Runnable(){
        public void run(){
            if(!active)return;
            long now=SystemClock.elapsedRealtime();
            if(now>=nextScan || (dev>=0 && InputDevice.getDevice(dev)==null)){
                selectController();
                nextScan=now+1000;
            }
            refreshOutput();
            boolean ok=ack!=0 && now-ack<1400;
            int problem=issue;
            String state=text(problem!=0?problem:ok?R.string.connected:R.string.waiting);
            if(deviceLabel!=null){
                update(deviceLabel,selected==null?text(waitingForChoice?R.string.chosen_offline:R.string.no_controller):selected.name);
                String input=PadLabels.input(buttons|hat,axes,ps,leftStick,rightStick);
                if(input.isEmpty()){
                    if(dev<0)input=text(waitingForChoice?R.string.reconnect_choice:R.string.osd_or_pad);
                    else if(!focused)input=text(R.string.focus_pad);
                    else if(enabled&&feedbackDevice<0)input=text(R.string.no_motor);
                    else if(enabled&&ok&&now-lastFeedback>1500)input=text(R.string.no_feedback);
                    else input=text(R.string.press_button);
                }
                update(inputLabel,input);
            }
            update(label,state);
            label.setTextColor(ok&&problem==0?0xff72edd4:0xffffce82);
            send();ui.postDelayed(this,250);
        }
    };
    Pad(TextView v){
        label=v;
        leftStick=v.getContext().getString(R.string.left_stick);
        rightStick=v.getContext().getString(R.string.right_stick);
        enabled=v.getContext().getSharedPreferences("private-pad",0).getBoolean("rumble",false);
    }
    static String code(android.content.Context ctx){
        return ctx.getSharedPreferences("private-pad",0).getString("pairing","");
    }
    void start(){
        if(active)return;
        if(!code(label.getContext()).matches("[0-9a-fA-F]{32}")){
            label.setText(text(R.string.not_paired));return;
        }
        active=true;new Thread(this::stream,"Pad local").start();render.run();
    }
    void stop(){
        feedbackDevice=-1;rumble.disconnect();
        resetInput();
        ui.removeCallbacks(render);
        synchronized(lock){active=false;lock.notifyAll();}
    }
    static boolean isPad(InputDevice d){
        return Controllers.score(d)>0;
    }
    private void clear(){buttons=hat=0;lt=rt=false;for(int i=0;i<6;i++)axes[i]=(short)(i<4?0:-32768);send();}
    private void send(){
        if(repaint!=null)repaint.run();
        synchronized(lock){
            buf.position(12);
            buf.putShort((short)buttons());
            for(int i=0;i<6;i++)buf.putShort(axis(i));
            dirty=true;lock.notifyAll();
        }
    }
    private void stream(){
        try{
            while(active){
                try{
                    connected();
                    return;
                }catch(java.io.IOException transientError){
                    ack=0;
                    issue=R.string.retrying;
                    for(int i=0;i<10 && active;i++)Thread.sleep(100);
                }
            }
        }catch(InterruptedException stopped){
            Thread.currentThread().interrupt();
        }catch(Exception fatal){
            issue=R.string.failed;
        }
    }
    private void connected() throws Exception {
        try(DatagramSocket socket=new DatagramSocket(null)){
            InetAddress ip=InetAddress.getByAddress(new byte[]{127,0,0,1});
            Wire wire=new Wire(code(label.getContext()));
            socket.bind(new InetSocketAddress(ip,0));
            socket.connect(ip,44784);
            issue=0;
            sent=0;
            byte[] copy=new byte[58],reply=new byte[49],question=new byte[44];
            DatagramPacket query=new DatagramPacket(question,question.length,ip,44784);
            long polled=0;
            DatagramPacket tx=new DatagramPacket(copy,copy.length,ip,44784),rx=new DatagramPacket(reply,reply.length);
            while(true){
                boolean end;
                synchronized(lock){
                    while(!dirty&&active){
                        if(feedbackDevice<0)lock.wait();
                        else{
                            long delay=polled+40-SystemClock.elapsedRealtime();
                            if(delay<=0)break;
                            lock.wait(delay);
                        }
                    }
                    end=!active;dirty=false;
                    System.arraycopy(packet,0,copy,0,packet.length);
                }
                boolean confirm=SystemClock.elapsedRealtime()-sent>240;
                long ticks=SystemClock.elapsedRealtimeNanos();
                wire.sign(copy,ticks,confirm);
                try { socket.send(tx); } catch(PortUnreachableException absent) { if(end) break; Thread.sleep(80); continue; }
                if(end)break;
                if(confirm){
                    sent=SystemClock.elapsedRealtime();
                    try{
                        // Drain delayed acknowledgements without accepting stale ones.
                        for (int i=0;i<8;i++) {
                            long left=sent+24-SystemClock.elapsedRealtime();
                            if(left<=0) break;
                            socket.setSoTimeout((int)left);
                            rx.setLength(reply.length);
                            socket.receive(rx);
                            if(wire.validAck(reply,rx.getLength(),ticks)){
                                ack=SystemClock.elapsedRealtime();
                                break;
                            }
                        }
                    }catch(SocketTimeoutException | PortUnreachableException ignored){}
                }
                final int target=feedbackDevice;
                if(target>=0 && active && SystemClock.elapsedRealtime()-polled>=40){
                    polled=SystemClock.elapsedRealtime();
                    final long stamp=SystemClock.elapsedRealtimeNanos();
                    wire.poll(question,stamp);
                    try{
                        socket.send(query);
                        for(int i=0;i<6;i++){
                            long left=polled+18-SystemClock.elapsedRealtime();
                            if(left<=0)break;
                            socket.setSoTimeout((int)left);
                            rx.setLength(reply.length);
                            socket.receive(rx);
                            if(!wire.validRumble(reply,rx.getLength(),stamp))continue;
                            final int value=ByteBuffer.wrap(reply).order(ByteOrder.LITTLE_ENDIAN).getInt(12);
                            lastFeedback=SystemClock.elapsedRealtime();
                            ui.post(()->{
                                if(active&&feedbackDevice==target&&dev==target&&
                                   SystemClock.elapsedRealtimeNanos()-stamp<150000000L)rumble.apply(value);
                            });
                            break;
                        }
                    }catch(SocketTimeoutException|PortUnreachableException ignored){}
                }
                Thread.sleep(8);
            }
        }
    }
    boolean key(KeyEvent e){
        if(!active || !accepts(e.getDevice()))return false;
        if(!e.isFromSource(InputDevice.SOURCE_GAMEPAD) && !e.isFromSource(InputDevice.SOURCE_JOYSTICK)
           && !e.isFromSource(InputDevice.SOURCE_DPAD))return false;
        if(e.getAction()!=KeyEvent.ACTION_DOWN && e.getAction()!=KeyEvent.ACTION_UP)return false;
        int idx;
        switch(e.getKeyCode()){
            case KEYCODE_BUTTON_A:idx=0;break; case KEYCODE_BUTTON_B:idx=1;break;
            case KEYCODE_BUTTON_X:idx=2;break; case KEYCODE_BUTTON_Y:idx=3;break;
            case KEYCODE_BUTTON_SELECT:case KEYCODE_BACK:idx=4;break;
            case KEYCODE_BUTTON_MODE:idx=5;break; case KEYCODE_BUTTON_START:idx=6;break;
            case KEYCODE_BUTTON_THUMBL:idx=7;break; case KEYCODE_BUTTON_THUMBR:idx=8;break;
            case KEYCODE_BUTTON_L1:idx=9;break; case KEYCODE_BUTTON_R1:idx=10;break;
            case KEYCODE_DPAD_UP:idx=11;break; case KEYCODE_DPAD_DOWN:idx=12;break;
            case KEYCODE_DPAD_LEFT:idx=13;break; case KEYCODE_DPAD_RIGHT:idx=14;break;
            case KEYCODE_BUTTON_L2:idx=15;break; case KEYCODE_BUTTON_R2:idx=16;break;
            default:return false;
        }
        if(e.getRepeatCount()!=0)return true;
        boolean down=e.getAction()==KeyEvent.ACTION_DOWN;
        if(idx==15)lt=down;else if(idx==16)rt=down;
        else if(down)buttons|=1<<idx;else buttons&=~(1<<idx);
        send();return true;
    }
    private short stick(float v){return (short)(Math.abs(v)<0.065?0:Math.round(Math.max(-1,Math.min(1,v))*32767));}
    private short trigger(float v){return (short)(Math.round(65535*Math.max(0,Math.min(1,v)))-32768);}
    boolean motion(MotionEvent e){
        if(!active || !e.isFromSource(InputDevice.SOURCE_JOYSTICK)||e.getAction()!=ACTION_MOVE||!accepts(e.getDevice()))return false;
        InputDevice d=e.getDevice();
        axes[0]=stick(e.getAxisValue(AXIS_X));axes[1]=stick(e.getAxisValue(AXIS_Y));
        axes[2]=stick(e.getAxisValue(d.getMotionRange(AXIS_Z)!=null?AXIS_Z:AXIS_RX));
        axes[3]=stick(e.getAxisValue(d.getMotionRange(AXIS_RZ)!=null?AXIS_RZ:AXIS_RY));
        axes[4]=trigger(Math.max(e.getAxisValue(AXIS_LTRIGGER),e.getAxisValue(AXIS_BRAKE)));
        axes[5]=trigger(Math.max(e.getAxisValue(AXIS_RTRIGGER),e.getAxisValue(AXIS_GAS)));
        float x=e.getAxisValue(AXIS_HAT_X),y=e.getAxisValue(AXIS_HAT_Y);
        hat=(x<-.5?8192:x>.5?16384:0)|(y<-.5?2048:y>.5?4096:0);
        send();return true;
    }
}
