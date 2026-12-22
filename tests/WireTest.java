package io.github.jeffreyrijnsburger.winboxpad;

import java.nio.file.Files;
import java.nio.file.Paths;

public final class WireTest {
    public static void main(String[] args) throws Exception {
        Wire wire=new Wire("000102030405060708090a0b0c0d0e0f");
        if(args.length==1) {
            byte[] data=new byte[58];
            data[12]=1;
            wire.sign(data,1234567890L,true);
            Files.write(Paths.get(args[0]),data);
        } else {
            byte[] ack=Files.readAllBytes(Paths.get(args[1]));
            if(!wire.validAck(ack,ack.length,1234567890L))throw new AssertionError("reply");
            if(wire.validAck(ack,ack.length,1234567891L))throw new AssertionError("timestamp");
            ack[20]^=1;
            if(wire.validAck(ack,ack.length,1234567890L))throw new AssertionError("invalid tag");
        }
    }
}
