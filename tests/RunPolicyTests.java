import javax.tools.ToolProvider;
import java.nio.file.*;
import java.net.URLClassLoader;
public class RunPolicyTests {
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("wsi-policy");
        try {
            int result=ToolProvider.getSystemJavaCompiler().run(null,null,null,"-d",dir.toString(),"app/src/main/java/id/my/websecurityinsights/hackbar/WorkspacePolicy.java","tests/PolicyTest.java","app/src/main/java/id/my/websecurityinsights/hackbar/PracticeService.java","tests/PracticeServiceTest.java","app/src/main/java/id/my/websecurityinsights/hackbar/AdvancedTools.java","tests/AdvancedToolsTest.java","app/src/main/java/id/my/websecurityinsights/hackbar/PluginJson.java","app/src/main/java/id/my/websecurityinsights/hackbar/PluginPackage.java","app/src/main/java/id/my/websecurityinsights/hackbar/PluginRegistry.java","tests/PluginTest.java","app/src/main/java/id/my/websecurityinsights/hackbar/LocalCrypto.java","tests/LocalCryptoTest.java");
            if(result!=0) throw new IllegalStateException("Policy compile failed");
            try(var loader=new URLClassLoader(new java.net.URL[]{dir.toUri().toURL()})){
                for(String name:new String[]{"PolicyTest","PracticeServiceTest","AdvancedToolsTest","PluginTest","LocalCryptoTest"}) loader.loadClass(name).getMethod("main",String[].class).invoke(null,(Object)new String[0]);
            }
        } finally {
            try(var files=Files.walk(dir)){for(Path f:files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(f);}
        }
    }
}
