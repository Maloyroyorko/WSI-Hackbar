import id.my.websecurityinsights.hackbar.PluginPackage;
import id.my.websecurityinsights.hackbar.PluginRegistry;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.zip.*;

public class PluginTest {
    static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    static void ok(boolean b){if(!b)throw new AssertionError("plugin test failed");}
    interface Checked {void go()throws Exception;}
    static void rejects(Checked c)throws Exception{try{c.go();}catch(IllegalArgumentException|GeneralSecurityException|IOException expected){return;}throw new AssertionError("expected rejection");}
    static String hex(byte[] b)throws Exception{return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
    static byte[] zip(Map<String,byte[]> files)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream z=new ZipOutputStream(out)){for(var entry:files.entrySet()){z.putNextEntry(new ZipEntry(entry.getKey()));z.write(entry.getValue());z.closeEntry();}}return out.toByteArray();
    }
    static Map<String,byte[]> files(KeyPair k,String version,String op,String caps,boolean duplicate)throws Exception{
        Map<String,byte[]> f=new LinkedHashMap<>();
        String manifest="{\"schemaVersion\":1,\"id\":\"wsi.test.plugin\",\"name\":\"Test\",\"author\":\"Fixture\",\"version\":\""+version+"\",\"apiVersion\":1,\"entrypoint\":\"definition.json\",\"capabilities\":"+caps+(duplicate?",\"name\":\"Duplicate\"":"")+"}";
        String def="{\"operation\":\""+op+"\",\"input\":{\"type\":\"text\",\"label\":\"Input\"},\"output\":{\"type\":\"text\",\"label\":\"Output\"},\"options\":{}}";
        f.put("manifest.json",bytes(manifest));f.put("definition.json",bytes(def));f.put("README.md",bytes("Fixture"));
        f.put("integrity.json",bytes("{\"manifest.json\":\""+hex(f.get("manifest.json"))+"\",\"definition.json\":\""+hex(f.get("definition.json"))+"\",\"README.md\":\""+hex(f.get("README.md"))+"\"}"));
        f.put("public-key.pem",bytes("-----BEGIN PUBLIC KEY-----\n"+Base64.getEncoder().encodeToString(k.getPublic().getEncoded())+"\n-----END PUBLIC KEY-----"));
        Signature s=Signature.getInstance("SHA256withRSA");s.initSign(k.getPrivate());s.update(f.get("integrity.json"));f.put("signature.sig",s.sign());return f;
    }
    public static void main(String[] args)throws Exception{
        PluginPackage bundled=PluginPackage.read(Files.readAllBytes(Path.of("app/src/main/assets/json-pretty.wsi-plugin")));
        ok(bundled.operation.equals("json.format"));
        PluginRegistry manager=new PluginRegistry();manager.install(bundled);rejects(()->manager.run(bundled.id,"{}"));manager.setEnabled(bundled.id,true);
        ok(manager.run(bundled.id,"{\"a\":1}").contains("\n  \"a\": 1"));rejects(()->manager.run(bundled.id,"{\"a\":1,\"a\":2}"));rejects(()->manager.run(bundled.id,"x".repeat(32769)));
        manager.setEnabled(bundled.id,false);rejects(()->manager.run(bundled.id,"{}"));manager.remove(bundled.id);ok(manager.all().isEmpty());
        KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA");generator.initialize(2048);KeyPair original=generator.generateKeyPair(),other=generator.generateKeyPair();String caps="[\"text.read\",\"text.write\"]";
        PluginPackage one=PluginPackage.read(zip(files(original,"1.0.0","text.upper",caps,false)));manager.install(one);manager.setEnabled(one.id,true);ok(manager.run(one.id,"demo").equals("DEMO"));
        PluginPackage two=PluginPackage.read(zip(files(original,"1.1.0","text.lower",caps,false)));manager.install(two);ok(!manager.enabled(two.id));rejects(()->manager.install(one));
        PluginPackage changed=PluginPackage.read(zip(files(other,"2.0.0","text.upper",caps,false)));rejects(()->manager.install(changed));
        rejects(()->PluginPackage.read(zip(files(original,"1.0.0","network.request",caps,false))));
        rejects(()->PluginPackage.read(zip(files(original,"1.0.0","text.upper","[\"text.read\",\"network\"]",false))));
        rejects(()->PluginPackage.read(zip(files(original,"1.0.0","text.upper",caps,true))));
        Map<String,byte[]> tampered=files(original,"1.0.0","text.upper",caps,false);tampered.put("README.md",bytes("changed"));rejects(()->PluginPackage.read(zip(tampered)));
        Map<String,byte[]> badSig=files(original,"1.0.0","text.upper",caps,false);badSig.get("signature.sig")[0]^=1;rejects(()->PluginPackage.read(zip(badSig)));
        Map<String,byte[]> extra=files(original,"1.0.0","text.upper",caps,false);extra.put("../outside",bytes("bad"));rejects(()->PluginPackage.read(zip(extra)));
        Map<String,byte[]> large=files(original,"1.0.0","text.upper",caps,false);large.put("README.md",new byte[70000]);rejects(()->PluginPackage.read(zip(large)));
        rejects(()->PluginPackage.read(new byte[PluginPackage.MAX_PACKAGE+1]));
        System.out.println("Plugin tests passed: bundled package, approval lifecycle, execution, upgrade, rollback denial, signer mismatch, capability rejection, tampering, bounds, malformed packages.");
    }
}
