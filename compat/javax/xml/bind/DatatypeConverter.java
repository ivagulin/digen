package javax.xml.bind;

import java.util.Base64;

/** The two DatatypeConverter methods PDGF calls. Removed from the JDK in Java 11. */
public final class DatatypeConverter {
    private DatatypeConverter() {
    }

    public static String printBase64Binary(byte[] val) {
        return Base64.getEncoder().encodeToString(val);
    }

    public static byte[] parseBase64Binary(String lexicalXSDBase64Binary) {
        return Base64.getMimeDecoder().decode(lexicalXSDBase64Binary);
    }
}
