package id.my.websecurityinsights.hackbar;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WorkspacePolicy {
    private WorkspacePolicy() {}
    public static boolean validHttps(String value) {
        try {
            if(value==null||value.length()>4096)return false;
            URI uri = new URI(value);
            return "https".equalsIgnoreCase(uri.getScheme())
                && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (Exception ignored) { return false; }
    }
    public static String bookmarkUrl(String value){
        if(!validHttps(value))throw new IllegalArgumentException("Invalid HTTPS bookmark");
        int q=value.indexOf('?'),f=value.indexOf('#');int end=value.length();if(q>=0)end=Math.min(end,q);if(f>=0)end=Math.min(end,f);return value.substring(0,end);
    }
    public static String links(String document) {
        Matcher matcher = Pattern.compile("(?is)\\bhref\\s*=\\s*([\"'])(.*?)\\1").matcher(document);
        StringBuilder out = new StringBuilder();
        int count=0;
        while(matcher.find() && count++<200) out.append(matcher.group(2)).append('\n');
        return out.length()==0 ? "No quoted links found." : out.toString();
    }
}
