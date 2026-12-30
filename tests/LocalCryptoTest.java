import id.my.websecurityinsights.hackbar.LocalCrypto;
import id.my.websecurityinsights.hackbar.WorkspacePolicy;
import javax.crypto.KeyGenerator;
import java.security.GeneralSecurityException;
import java.util.Base64;
public class LocalCryptoTest {
    static void ok(boolean b){if(!b)throw new AssertionError("privacy regression");}
    interface Task{void run()throws Exception;}
    static void rejects(Task task)throws Exception{try{task.run();}catch(GeneralSecurityException|IllegalArgumentException expected){return;}throw new AssertionError("expected rejection");}
    public static void main(String[] args)throws Exception{
        KeyGenerator gen=KeyGenerator.getInstance("AES");gen.init(256);var key=gen.generateKey();
        String one=LocalCrypto.seal(key,"bookmarks","private fixture"),two=LocalCrypto.seal(key,"bookmarks","private fixture");
        ok(!one.equals(two));ok(!one.contains("private fixture"));ok(LocalCrypto.open(key,"bookmarks",one).equals("private fixture"));
        rejects(()->LocalCrypto.open(key,"plugin",one));var other=gen.generateKey();rejects(()->LocalCrypto.open(other,"bookmarks",one));
        String[] fields=one.split("\\.");byte[] payload=Base64.getDecoder().decode(fields[2]);payload[0]^=1;String tampered=fields[0]+"."+fields[1]+"."+Base64.getEncoder().encodeToString(payload);
        rejects(()->LocalCrypto.open(key,"bookmarks",tampered));rejects(()->LocalCrypto.open(key,"bookmarks","plaintext"));
        ok(WorkspacePolicy.bookmarkUrl("https://example.com/demo?q=private#fragment").equals("https://example.com/demo"));
        ok(!WorkspacePolicy.validHttps("https://example.com/"+"x".repeat(4096)));
        String large="a".repeat(180000);ok(LocalCrypto.open(key,"large",LocalCrypto.seal(key,"large",large)).equals(large));rejects(()->LocalCrypto.seal(key,"large",large+"x"));
        System.out.println("Privacy regression tests passed: authenticated storage, tampering, cross-record binding, URL minimization and storage bounds.");
    }
}
