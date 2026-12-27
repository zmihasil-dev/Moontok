package cat.narezany.margyt;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;

final class MoonGrant {
    final String id, code;
    final long revision, expires;
    final int badges, frame;
    static String id(String uid) {
        if(uid==null || !uid.matches("[1-9][0-9]{0,23}")) return "";
        return digest("MID-","moontok:v1:"+uid);
    }
    static String ref(String id){return id.isEmpty()?"":digest("PUB-",id);}
    private static String digest(String prefix,String value){
        try {
            byte[] raw=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            String digits="0123456789ABCDEF";
            StringBuilder result=new StringBuilder(prefix);
            for(int i=0;i<16;i++)result.append(digits.charAt((raw[i]&255)>>4)).append(digits.charAt(raw[i]&15));
            return result.toString();
        } catch(GeneralSecurityException e){throw new IllegalStateException(e);}
    }
    MoonGrant(String code, byte[] key, byte[] signature) throws GeneralSecurityException {
        String[] parts=code.split("\\.",-1);
        if(parts.length!=7 || !code.matches("M1\\.PUB-[A-F0-9]{32}\\.[1-9][0-9]{0,15}\\.[0-7]\\.[0-3]\\.[0-9]{10}\\.[a-zA-Z0-9_-]{80,110}"))
            throw new SignatureException();
        Signature verifier=Signature.getInstance("SHA256withECDSA");
        verifier.initVerify(KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(key)));
        verifier.update(code.substring(0,code.lastIndexOf('.')).getBytes(StandardCharsets.US_ASCII));
        if(!verifier.verify(signature))throw new SignatureException();
        this.code=code; id=parts[1]; revision=Long.parseLong(parts[2]);
        badges=Integer.parseInt(parts[3]); frame=Integer.parseInt(parts[4]); expires=Long.parseLong(parts[5]);
    }
    boolean permanent(){return expires==9999999999L;}
    boolean valid(){return permanent()||expires>System.currentTimeMillis()/1000;}
}
