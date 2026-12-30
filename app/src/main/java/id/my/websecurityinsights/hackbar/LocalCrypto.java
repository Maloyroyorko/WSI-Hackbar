package id.my.websecurityinsights.hackbar;

import java.security.GeneralSecurityException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Authenticated storage envelope bound to the logical record name. */
public final class LocalCrypto {
    private LocalCrypto(){}
    public static String seal(SecretKey key,String record,String value)throws GeneralSecurityException{
        if(value==null||value.length()>180000)throw new IllegalArgumentException("Storage value limit");
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key);
        byte[] iv=cipher.getIV();if(iv.length!=12)throw new GeneralSecurityException("Invalid IV length");
        cipher.updateAAD(record.getBytes(StandardCharsets.UTF_8));
        byte[] ciphertext=cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        Base64.Encoder b64=Base64.getEncoder();
        return "v1."+b64.encodeToString(iv)+"."+b64.encodeToString(ciphertext);
    }
    public static String open(SecretKey key,String record,String envelope)throws GeneralSecurityException{
        if(envelope==null||envelope.length()>1000000)throw new IllegalArgumentException("Storage envelope limit");
        String[] parts=envelope.split("\\.",-1);if(parts.length!=3||!parts[0].equals("v1"))throw new IllegalArgumentException("Storage format");
        byte[] iv=Base64.getDecoder().decode(parts[1]), data=Base64.getDecoder().decode(parts[2]);
        if(iv.length!=12||data.length<16)throw new GeneralSecurityException("Invalid envelope");
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,iv));cipher.updateAAD(record.getBytes(StandardCharsets.UTF_8));
        return new String(cipher.doFinal(data),StandardCharsets.UTF_8);
    }
}
