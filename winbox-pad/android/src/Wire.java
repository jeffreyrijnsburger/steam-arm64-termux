package io.github.jeffreyrijnsburger.winboxpad;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** One authenticated controller snapshot. No key material goes on the wire. */
final class Wire {
    private final Mac mac;
    Wire(String code) throws GeneralSecurityException {
        if (!code.matches("[0-9a-fA-F]{32}")) throw new IllegalArgumentException("Invalid code");
        byte[] key = new byte[16];
        for (int i=0; i<key.length; i++) key[i]=(byte)Integer.parseInt(code.substring(2*i,2*i+2),16);
        mac=Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key,"HmacSHA256"));
        Arrays.fill(key,(byte)0);
    }
    void sign(byte[] msg, long ticks, boolean requestAck) throws GeneralSecurityException {
        if (msg.length != 58) throw new IllegalArgumentException();
        ByteBuffer b=ByteBuffer.wrap(msg).order(ByteOrder.LITTLE_ENDIAN);
        b.put((byte)'W').put((byte)'B').put((byte)'P').put((byte)'2').putLong(ticks);
        if (requestAck) msg[13]|=(byte)128;
        mac.update(msg,0,26);
        mac.doFinal(msg,26);
    }
    boolean validAck(byte[] reply, int length, long ticks) {
        if (length!=44 || reply[0]!='W' || reply[1]!='B' || reply[2]!='A' || reply[3]!='2' ||
                ByteBuffer.wrap(reply).order(ByteOrder.LITTLE_ENDIAN).getLong(4)!=ticks) return false;
        mac.update(reply,0,12);
        return MessageDigest.isEqual(mac.doFinal(),Arrays.copyOfRange(reply,12,44));
    }
}
