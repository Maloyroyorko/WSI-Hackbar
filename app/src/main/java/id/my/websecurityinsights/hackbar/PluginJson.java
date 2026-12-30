package id.my.websecurityinsights.hackbar;

import java.util.*;

/** Small bounded, strict JSON reader used for the declarative plugin contract. */
final class PluginJson {
    private final String input;
    private int pos;
    private PluginJson(String input){if(input.length()>65536)throw new IllegalArgumentException("JSON too large");this.input=input;}
    static Object parse(String s){PluginJson p=new PluginJson(s);Object value=p.value(0);p.ws();if(p.pos!=s.length())throw new IllegalArgumentException("Trailing JSON");return value;}
    @SuppressWarnings("unchecked") static Map<String,Object> object(Object o){if(!(o instanceof Map))throw new IllegalArgumentException("Expected JSON object");return (Map<String,Object>)o;}
    static String str(Map<String,Object> m,String key){Object value=m.get(key);if(!(value instanceof String))throw new IllegalArgumentException("Missing string: "+key);return (String)value;}
    static void fields(Map<String,Object> m,String... names){if(!m.keySet().equals(new HashSet<>(Arrays.asList(names))))throw new IllegalArgumentException("Unexpected or missing field");}
    private void ws(){while(pos<input.length()&&" \t\r\n".indexOf(input.charAt(pos))>=0)pos++;}
    private boolean take(char c){ws();if(pos<input.length()&&input.charAt(pos)==c){pos++;return true;}return false;}
    private void require(char c){if(!take(c))throw new IllegalArgumentException("Expected "+c);}
    private Object value(int depth){
        if(depth>24)throw new IllegalArgumentException("JSON nesting limit");ws();if(pos>=input.length())throw new IllegalArgumentException("Missing value");
        char c=input.charAt(pos);
        if(c=='{'){
            pos++;Map<String,Object> m=new LinkedHashMap<>();if(take('}'))return m;
            do{ws();String key=string();require(':');if(m.containsKey(key))throw new IllegalArgumentException("Duplicate JSON field");m.put(key,value(depth+1));}while(take(','));require('}');return m;
        }
        if(c=='['){pos++;List<Object> list=new ArrayList<>();if(take(']'))return list;do{list.add(value(depth+1));}while(take(','));require(']');return list;}
        if(c=='"')return string();
        for(String token:new String[]{"true","false","null"})if(input.startsWith(token,pos)){pos+=token.length();return token.equals("null")?null:Boolean.valueOf(token);}
        int start=pos;while(pos<input.length()&&"-+0123456789.eE".indexOf(input.charAt(pos))>=0)pos++;
        String number=input.substring(start,pos);if(!number.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?"))throw new IllegalArgumentException("Invalid JSON value");
        return new Num(number);
    }
    private String string(){
        if(pos>=input.length()||input.charAt(pos++)!='"')throw new IllegalArgumentException("Expected string");
        StringBuilder b=new StringBuilder();
        while(pos<input.length()){
            char c=input.charAt(pos++);if(c=='"')return b.toString();if(c<32)throw new IllegalArgumentException("Control in string");
            if(c=='\\'){if(pos>=input.length())throw new IllegalArgumentException("Bad escape");char e=input.charAt(pos++);switch(e){case '"':case '\\':case '/':b.append(e);break;case 'b':b.append('\b');break;case 'f':b.append('\f');break;case 'n':b.append('\n');break;case 'r':b.append('\r');break;case 't':b.append('\t');break;case 'u':if(pos+4>input.length())throw new IllegalArgumentException("Bad Unicode escape");String hex=input.substring(pos,pos+4);if(!hex.matches("[0-9a-fA-F]{4}"))throw new IllegalArgumentException("Bad Unicode escape");b.append((char)Integer.parseInt(hex,16));pos+=4;break;default:throw new IllegalArgumentException("Invalid escape");}}else b.append(c);
        }throw new IllegalArgumentException("Unterminated string");
    }
    private static final class Num{final String text;Num(String text){this.text=text;}}
    static boolean integer(Object value,int expected){return value instanceof Num&&((Num)value).text.equals(Integer.toString(expected));}
    static String pretty(Object value){StringBuilder out=new StringBuilder();render(value,out,0);return out.toString();}
    private static void render(Object v,StringBuilder b,int depth){
        if(v instanceof Map){b.append('{');boolean first=true;for(Map.Entry<String,Object> e:object(v).entrySet()){if(!first)b.append(',');line(b,depth+1);quote(e.getKey(),b);b.append(": ");render(e.getValue(),b,depth+1);first=false;}if(!first)line(b,depth);b.append('}');}
        else if(v instanceof List){b.append('[');boolean first=true;for(Object item:(List<?>)v){if(!first)b.append(',');line(b,depth+1);render(item,b,depth+1);first=false;}if(!first)line(b,depth);b.append(']');}
        else if(v instanceof String)quote((String)v,b);else if(v instanceof Num)b.append(((Num)v).text);else b.append(v);
        if(b.length()>131072)throw new IllegalArgumentException("Output too large");
    }
    private static void line(StringBuilder b,int depth){b.append('\n');for(int i=0;i<depth;i++)b.append("  ");}
    private static void quote(String s,StringBuilder b){b.append('"');for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='"'||c=='\\')b.append('\\').append(c);else if(c<32)b.append(String.format(Locale.ROOT,"\\u%04x",(int)c));else b.append(c);}b.append('"');}
}
