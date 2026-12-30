package id.my.websecurityinsights.hackbar;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class AdvancedTools {
    private AdvancedTools(){}
    public static final int LIMIT=65536;
    private static void check(String text){if(text==null||text.length()>LIMIT)throw new IllegalArgumentException("Input is too large.");}
    public static String hex(byte[] bytes){
        StringBuilder out=new StringBuilder(bytes.length*2);
        for(byte b:bytes){int n=b&255;out.append(Character.forDigit(n>>>4,16)).append(Character.forDigit(n&15,16));}
        return out.toString();
    }
    public static String hash(String text,String alg)throws GeneralSecurityException{
        check(text);if(!Arrays.asList("SHA-256","SHA-384","SHA-512").contains(alg))throw new IllegalArgumentException("Unsupported hash.");
        return hex(MessageDigest.getInstance(alg).digest(text.getBytes(StandardCharsets.UTF_8)));
    }
    public static String compare(String left,String right){
        check(left);check(right);if(left.equals(right))return "Identical text";
        String[] a=left.split("\\r?\\n",-1), b=right.split("\\r?\\n",-1);
        StringBuilder out=new StringBuilder("Different text · positional line comparison\n");int changes=0;
        for(int i=0;i<Math.max(a.length,b.length);i++){
            String x=i<a.length?a[i]:null,y=i<b.length?b[i]:null;if(Objects.equals(x,y))continue;
            changes++;if(changes<=50)out.append("Line ").append(i+1).append("\n- ").append(shorten(x)).append("\n+ ").append(shorten(y)).append('\n');
        }
        return out.append("Changed positions: ").append(changes).toString();
    }
    private static String shorten(String s){return s==null?"[absent]":s.length()>240?s.substring(0,240)+"…":s;}
    public static String certificate(String pem)throws GeneralSecurityException{
        check(pem);
        byte[] cert=decodePem(pem,"CERTIFICATE");
        ByteArrayInputStream stream=new ByteArrayInputStream(cert);
        X509Certificate c=(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(stream);
        if(stream.available()!=0)throw new IllegalArgumentException("Extra certificate data.");
        String validity;
        try{c.checkValidity();validity="Within validity dates";}catch(java.security.cert.CertificateExpiredException e){validity="Expired";}catch(java.security.cert.CertificateNotYetValidException e){validity="Not yet valid";}
        return "Subject: "+c.getSubjectX500Principal().getName()+"\nIssuer: "+c.getIssuerX500Principal().getName()+"\nSerial: "+c.getSerialNumber().toString(16)+"\nValid from: "+c.getNotBefore()+"\nValid until: "+c.getNotAfter()+"\nSignature algorithm: "+c.getSigAlgName()+"\nSHA-256: "+hex(MessageDigest.getInstance("SHA-256").digest(c.getEncoded()))+"\nDate status: "+validity+"\nTrust chain: Not evaluated. No certificate installation.";
    }
    static byte[] decodePem(String pem,String label){
        check(pem);String begin="-----BEGIN "+label+"-----",end="-----END "+label+"-----";String t=pem.trim();
        if(!t.startsWith(begin)||!t.endsWith(end))throw new IllegalArgumentException("Expected a single "+label+" PEM block.");
        String content=t.substring(begin.length(),t.length()-end.length()).replaceAll("\\s","");
        return Base64.getDecoder().decode(content);
    }
    public static String[] jwtParts(String token){
        check(token);String[] p=token.split("\\.",-1);
        if(p.length!=3)throw new IllegalArgumentException("Expected a three-part signed JWT.");
        for(String x:p)if(x.isEmpty()||!x.matches("[A-Za-z0-9_-]+"))throw new IllegalArgumentException("Malformed JWT segment.");
        return p;
    }
    public static String jwtText(String part){return new String(Base64.getUrlDecoder().decode(part),StandardCharsets.UTF_8);}
    public static boolean verifySignature(String token,String algorithm,String key)throws GeneralSecurityException{
        check(key);String[] p=jwtParts(token);byte[] signed=(p[0]+"."+p[1]).getBytes(StandardCharsets.US_ASCII), sig=Base64.getUrlDecoder().decode(p[2]);
        if("HS256".equals(algorithm)){
            byte[] material=key.getBytes(StandardCharsets.UTF_8);if(material.length<32)throw new IllegalArgumentException("HS256 verification requires a key of at least 32 UTF-8 bytes.");
            try{Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(material,"HmacSHA256"));return MessageDigest.isEqual(m.doFinal(signed),sig);}finally{Arrays.fill(material,(byte)0);}
        }
        if("RS256".equals(algorithm)){
            PublicKey pub=KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decodePem(key,"PUBLIC KEY")));
            if(((java.security.interfaces.RSAPublicKey)pub).getModulus().bitLength()<2048)throw new IllegalArgumentException("RSA public key must be at least 2048 bits.");
            Signature verifier=Signature.getInstance("SHA256withRSA");verifier.initVerify(pub);verifier.update(signed);return verifier.verify(sig);
        }
        throw new IllegalArgumentException("Unsupported algorithm.");
    }
    public static String cookieSummary(String input){
        check(input);StringBuilder out=new StringBuilder("Local cookie metadata (values omitted)\n");int count=0;
        for(String raw:input.split(";")){
            String s=raw.trim();if(s.isEmpty())continue;if(++count>100)break;
            String name=s.split("=",2)[0].trim();
            if(!name.matches("[A-Za-z0-9!#$%&'*+.^_`|~-]{1,100}")){out.append("[invalid name omitted]\n");continue;}
            out.append(name).append(s.contains("=")?" = [redacted]":" (flag)").append('\n');
        }
        return out.toString();
    }
}
