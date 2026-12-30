package org.bloodlang.ui;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;

/**
 * Pure-JDK verifier for OmniDash release APKs: ECDSA P-256 SHA256withECDSA (DER)
 * over the file, matching helper/update.go verifySignature.
 */
final class ReleaseVerifier {
    private static volatile PublicKey cachedKey;

    private ReleaseVerifier() {}

    private static PublicKey publicKey() throws Exception {
        PublicKey k = cachedKey;
        if (k != null) return k;
        String hex = ReleasePublicKey.POINT_HEX;
        byte[] raw = new byte[hex.length() / 2];
        for (int i = 0; i < raw.length; i++) {
            raw[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        if (raw.length != 65 || raw[0] != 4) throw new Exception("bad key");
        BigInteger x = new BigInteger(1, java.util.Arrays.copyOfRange(raw, 1, 33));
        BigInteger y = new BigInteger(1, java.util.Arrays.copyOfRange(raw, 33, 65));
        AlgorithmParameters params = AlgorithmParameters.getInstance("EC");
        params.init(new ECGenParameterSpec("secp256r1"));
        ECParameterSpec ec = params.getParameterSpec(ECParameterSpec.class);
        PublicKey pk = KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(new ECPoint(x, y), ec));
        cachedKey = pk;
        return pk;
    }

    static boolean verifySignature(File f, byte[] sigDer) {
        if (f == null || sigDer == null || sigDer.length == 0 || sigDer.length > 8192) return false;
        try {
            Signature s = Signature.getInstance("SHA256withECDSA");
            s.initVerify(publicKey());
            InputStream in = new FileInputStream(f);
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) != -1) {
                    s.update(buf, 0, n);
                }
            } finally {
                try { in.close(); } catch (Throwable ignored) { }
            }
            return s.verify(sigDer);
        } catch (Throwable t) {
            return false;
        }
    }
}
