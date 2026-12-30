package id.my.websecurityinsights.hackbar;

import java.net.URLEncoder;
import java.util.*;

/** Registry and capability broker. Runtime receives only explicit user text. */
public final class PluginRegistry {
    private static final int MAX_PLUGINS=8;
    private final Map<String,PluginPackage> installed=new LinkedHashMap<>();
    private final Set<String> enabled=new HashSet<>();
    public List<PluginPackage> all(){return Collections.unmodifiableList(new ArrayList<>(installed.values()));}
    public PluginPackage get(String id){return installed.get(id);}
    public boolean enabled(String id){return enabled.contains(id);}
    public void checkInstall(PluginPackage p){
        PluginPackage prev=installed.get(p.id);
        if(prev==null){if(installed.size()>=MAX_PLUGINS)throw new IllegalArgumentException("Plugin limit reached");}
        else{
            if(!prev.fingerprint.equals(p.fingerprint))throw new IllegalArgumentException("Signer changed; update rejected");
            if(PluginPackage.compareVersions(p.version,prev.version)<=0)throw new IllegalArgumentException("Version must increase");
        }
    }
    public void install(PluginPackage p){checkInstall(p);installed.put(p.id,p);enabled.remove(p.id);}
    public void setEnabled(String id,boolean value){if(!installed.containsKey(id))throw new IllegalArgumentException("Plugin not installed");if(value)enabled.add(id);else enabled.remove(id);}
    public void remove(String id){enabled.remove(id);installed.remove(id);}
    public String run(String id,String input)throws Exception{
        PluginPackage p=installed.get(id);if(p==null||!enabled(id))throw new IllegalArgumentException("Plugin disabled or missing");
        if(input==null||input.length()>32768)throw new IllegalArgumentException("Input limit");
        String result;
        switch(p.operation){
            case "json.format":result=PluginJson.pretty(PluginJson.parse(input));break;
            case "text.upper":result=input.toUpperCase(Locale.ROOT);break;
            case "text.lower":result=input.toLowerCase(Locale.ROOT);break;
            case "text.urlencode":result=URLEncoder.encode(input,"UTF-8");break;
            case "hash.sha256":result=AdvancedTools.hash(input,"SHA-256");break;
            default:throw new IllegalArgumentException("Unsupported operation");
        }
        if(result.length()>131072)throw new IllegalArgumentException("Output limit");
        return result;
    }
}
