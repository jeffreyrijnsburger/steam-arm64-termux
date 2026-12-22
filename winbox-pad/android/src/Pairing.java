package io.github.jeffreyrijnsburger.winboxpad;

/** Parse a local manual pairing code. Never report the supplied text. */
final class Pairing {
    private Pairing() {}
    static String normalize(CharSequence text) {
        if (text == null || text.length() > 128) return "";
        StringBuilder out = new StringBuilder(32);
        for (int i=0; i<text.length(); i++) {
            char c = text.charAt(i);
            if (c==' ' || c=='-' || c=='\n' || c=='\r' || c=='\t') continue;
            if (c>='A' && c<='F') c = (char)(c + ('a' - 'A'));
            if (out.length()==32 || !((c>='0' && c<='9') || (c>='a' && c<='f'))) return "";
            out.append(c);
        }
        return out.length()==32 ? out.toString() : "";
    }
}
