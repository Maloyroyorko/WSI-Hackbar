package id.my.websecurityinsights.hackbar;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import java.util.zip.*;

/** Signed, data-only plugin bundle. No extraction, code loading, or network access. */
public final class PluginPackage {
    public static final int MAX_PACKAGE=131072;
    private static final int MAX_ENTRY=65536;
    private static final Set<String> FILES=Collections.unmodifiableSet(new HashSet<>(Arrays.asList("manifest.json","definition.json","README.md","integrity.json","signature.sig","public-key.pem")));
    private static final Set<String> OPERATIONS=Collections.unmodifiableSet(new HashSet<>(Arrays.asList("json.format","text.upper","text.lower","text.urlencode","hash.sha256")));
    public final String id,name,version,author,operation,fingerprint,readme;
    private final byte[] archive;
    private PluginPackage(String id,String name,String version,String author,String operation,String fingerprint,String readme,byte[] archive){
        this.id=id;this.name=name;this.version=version;this.author=author;this.operation=operation;this.fingerprint=fingerprint;this.readme=readme;this.archive=archive.clone();
    }
    public byte[] bytes(){return archive.clone();}
    public static PluginPackage read(byte[] data)throws IOException,GeneralSecurityException{
        if(data==null||data.length==0||data.length>MAX_PACKAGE)throw new IllegalArgumentException("Package size limit");
        Map<String,byte[]> files=new HashMap<>();
        int total=0;
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(data))){
            ZipEntry e;while((e=zip.getNextEntry())!=null){
                String name=e.getName();if(e.isDirectory()||!FILES.contains(name)||files.containsKey(name))throw new IllegalArgumentException("Unexpected or duplicate package entry");
                ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[4096];int n;
                while((n=zip.read(buffer))!=-1){total+=n;if(total>MAX_PACKAGE||out.size()+n>MAX_ENTRY)throw new IllegalArgumentException("Expanded package size limit");out.write(buffer,0,n);}
                files.put(name,out.toByteArray());zip.closeEntry();
            }
        }
        if(!files.keySet().equals(FILES))throw new IllegalArgumentException("Missing package entry");
        Map<String,Object> integrity=PluginJson.object(PluginJson.parse(utf8(files.get("integrity.json"))));
        PluginJson.fields(integrity,"manifest.json","definition.json","README.md");
        for(String f:integrity.keySet())if(!digest(files.get(f)).equals(PluginJson.str(integrity,f)))throw new IllegalArgumentException("Integrity mismatch: "+f);
        String pem=utf8(files.get("public-key.pem"));byte[] key=AdvancedTools.decodePem(pem,"PUBLIC KEY");
        PublicKey pub=KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(key));
        int bits=((RSAPublicKey)pub).getModulus().bitLength();if(bits<2048||bits>4096)throw new IllegalArgumentException("RSA key size must be 2048–4096 bits");
        Signature sig=Signature.getInstance("SHA256withRSA");sig.initVerify(pub);sig.update(files.get("integrity.json"));
        if(!sig.verify(files.get("signature.sig")))throw new IllegalArgumentException("Invalid package signature");
        Map<String,Object> m=PluginJson.object(PluginJson.parse(utf8(files.get("manifest.json"))));
        PluginJson.fields(m,"schemaVersion","id","name","version","author","apiVersion","entrypoint","capabilities");
        if(!PluginJson.integer(m.get("schemaVersion"),1)||!PluginJson.integer(m.get("apiVersion"),1)||!"definition.json".equals(PluginJson.str(m,"entrypoint")))throw new IllegalArgumentException("Unsupported plugin API");
        String id=PluginJson.str(m,"id"),name=PluginJson.str(m,"name"),version=PluginJson.str(m,"version"),author=PluginJson.str(m,"author");
        if(!id.matches("[a-z][a-z0-9-]{0,31}(\\.[a-z][a-z0-9-]{0,31}){1,4}")||id.length()>128)throw new IllegalArgumentException("Invalid plugin identifier");
        if(!version.matches("(0|[1-9][0-9]{0,5})\\.(0|[1-9][0-9]{0,5})\\.(0|[1-9][0-9]{0,5})"))throw new IllegalArgumentException("Invalid version");
        if(!label(name)||!label(author))throw new IllegalArgumentException("Invalid display fields");
        Object caps=m.get("capabilities");if(!(caps instanceof List)||!caps.equals(Arrays.asList("text.read","text.write")))throw new IllegalArgumentException("Unsupported capabilities");
        Map<String,Object> d=PluginJson.object(PluginJson.parse(utf8(files.get("definition.json"))));
        PluginJson.fields(d,"operation","input","output","options");
        String operation=PluginJson.str(d,"operation");if(!OPERATIONS.contains(operation))throw new IllegalArgumentException("Unknown operation");
        Map<String,Object> in=PluginJson.object(d.get("input")),out=PluginJson.object(d.get("output")),opts=PluginJson.object(d.get("options"));
        PluginJson.fields(in,"type","label");PluginJson.fields(out,"type","label");
        if(!"text".equals(PluginJson.str(in,"type"))||!"text".equals(PluginJson.str(out,"type"))||!label(PluginJson.str(in,"label"))||!label(PluginJson.str(out,"label")))throw new IllegalArgumentException("Unsupported input/output");
        if(operation.equals("json.format")){PluginJson.fields(opts,"indent");if(!PluginJson.integer(opts.get("indent"),2))throw new IllegalArgumentException("Only indent 2 is supported");}else PluginJson.fields(opts);
        return new PluginPackage(id,name,version,author,operation,digest(pub.getEncoded()),utf8(files.get("README.md")),data);
    }
    private static boolean label(String s){return !s.trim().isEmpty()&&s.length()<=80&&!s.chars().anyMatch(Character::isISOControl);}
    private static String digest(byte[] bytes)throws GeneralSecurityException{return AdvancedTools.hex(MessageDigest.getInstance("SHA-256").digest(bytes));}
    private static String utf8(byte[] bytes)throws CharacterCodingException{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();}
    static int compareVersions(String a,String b){String[] x=a.split("\\."),y=b.split("\\.");for(int i=0;i<3;i++){int diff=Integer.compare(Integer.parseInt(x[i]),Integer.parseInt(y[i]));if(diff!=0)return diff;}return 0;}
}
