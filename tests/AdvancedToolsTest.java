import id.my.websecurityinsights.hackbar.AdvancedTools;
import id.my.websecurityinsights.hackbar.PracticeService;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class AdvancedToolsTest{
    static void ok(boolean b){if(!b)throw new AssertionError("utility check failed");}
    static String b64(byte[] b){return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
    static String b64(String s){return b64(s.getBytes(StandardCharsets.UTF_8));}
    public static void main(String[] args)throws Exception{
        ok(AdvancedTools.hash("abc","SHA-256").equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"));
        ok(AdvancedTools.compare("a","a").equals("Identical text"));
        ok(AdvancedTools.compare("a\nb","a\nc").contains("Changed positions: 1"));
        ok(!AdvancedTools.cookieSummary("demo=secret; Secure; HttpOnly").contains("secret"));
        var session=new PracticeService.Session();for(int i=0;i<105;i++)session.repeat(new PracticeService.Request(PracticeService.Exercise.REST_PROFILE,"Synthetic"));
        ok(session.history().size()==100);ok(!session.history().get(0).summary().contains("Synthetic"));session.clearHistory();ok(session.history().isEmpty());
        String key="fixture-only-key-0123456789-012345";
        String prefix=b64("{\"alg\":\"HS256\"}")+"."+b64("{\"sub\":\"demo\"}");
        Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
        String jwt=prefix+"."+b64(mac.doFinal(prefix.getBytes(StandardCharsets.US_ASCII)));
        ok(AdvancedTools.verifySignature(jwt,"HS256",key));ok(!AdvancedTools.verifySignature(jwt,"HS256",key+"wrong"));
        KeyPairGenerator gen=KeyPairGenerator.getInstance("RSA");gen.initialize(2048);KeyPair pair=gen.generateKeyPair();
        String rsaPrefix=b64("{\"alg\":\"RS256\"}")+"."+b64("{\"sub\":\"demo\"}");
        Signature sign=Signature.getInstance("SHA256withRSA");sign.initSign(pair.getPrivate());sign.update(rsaPrefix.getBytes(StandardCharsets.US_ASCII));
        String pem="-----BEGIN PUBLIC KEY-----\n"+Base64.getEncoder().encodeToString(pair.getPublic().getEncoded())+"\n-----END PUBLIC KEY-----";
        ok(AdvancedTools.verifySignature(rsaPrefix+"."+b64(sign.sign()),"RS256",pem));
        try{AdvancedTools.jwtParts("abc.def.");throw new AssertionError("bad JWT");}catch(IllegalArgumentException expected){}
        ok(AdvancedTools.certificate(java.nio.file.Files.readString(java.nio.file.Path.of("tests/fixtures/test-cert.pem"))).contains("WSI Practice Fixture"));
        try{AdvancedTools.certificate("not a certificate");throw new AssertionError("bad PEM");}catch(IllegalArgumentException expected){}
        System.out.println("Advanced utility tests passed: digest, compare, cookie redaction, history bounds, HS256/RS256 verification and invalid input.");
    }
}
