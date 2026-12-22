package io.github.jeffreyrijnsburger.winboxpad;
public final class PairingTest {
    public static void main(String[] args) {
        String expected="0123456789abcdef0123456789abcdef";
        for (String x : new String[]{expected, "0123 4567 89AB CDEF\n0123 4567 89AB CDEF",
                "0123-4567-89ab-cdef-0123-4567-89ab-cdef\t"})
            if (!Pairing.normalize(x).equals(expected)) throw new AssertionError("format");
        for (String x : new String[]{null, "",expected.substring(1),expected+"f",expected+"!",
                " ".repeat(129)+expected, expected.replace('a','Ａ'),expected.replace('b','g')})
            if (!Pairing.normalize(x).isEmpty()) throw new AssertionError("validation");
        System.out.println("Manual pairing input validation OK");
    }
}
