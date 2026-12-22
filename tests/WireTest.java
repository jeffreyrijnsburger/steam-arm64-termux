package io.github.jeffreyrijnsburger.winboxpad;

import java.nio.file.Files;
import java.nio.file.Paths;

public final class WireTest {
    public static void main(String[] args) throws Exception {
        Wire wire=new Wire("000102030405060708090a0b0c0d0e0f");
        if(args.length==2) {
            byte[] data=new byte[58];
            data[12]=1;
            wire.sign(data,1234567890L,true);
            Files.write(Paths.get(args[0]),data);
            byte[] poll=new byte[44];
            wire.poll(poll,1234567890L);
            Files.write(Paths.get(args[1]),poll);
        } else {
            byte[] msg=Files.readAllBytes(Paths.get(args[3]));
            if(!wire.validRumble(msg,msg.length,1234567890L))throw new AssertionError("feedback");
            int motors=java.nio.ByteBuffer.wrap(msg).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt(12);
            if((motors&65535)!=32000 || (motors>>>16)!=54000)throw new AssertionError("motors");
            if(wire.validRumble(msg,msg.length,1234567891L))throw new AssertionError("stale");
            if(wire.validRumble(msg,47,1234567890L))throw new AssertionError("length");
            msg[15]^=1;
            if(wire.validRumble(msg,msg.length,1234567890L))throw new AssertionError("modified motor");
            byte[] ack=Files.readAllBytes(Paths.get(args[1]));
            if(!wire.validAck(ack,ack.length,1234567890L))throw new AssertionError("reply");
            if(wire.validAck(ack,ack.length,1234567891L))throw new AssertionError("timestamp");
            ack[20]^=1;
            if(wire.validAck(ack,ack.length,1234567890L))throw new AssertionError("invalid tag");
        }
    }
}
