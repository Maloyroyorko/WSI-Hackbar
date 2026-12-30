package id.my.websecurityinsights.hackbar;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;
import java.util.ArrayList;

/** In-process educational request/response service. No sockets or external destinations. */
public final class PracticeService {
    public enum Exercise {
        REST_PROFILE("REST profile", "GET", "/profile"),
        SOAP_STATUS("SOAP status", "POST", "/soap/status"),
        GRAPHQL_PROFILE("GraphQL profile", "POST", "/graphql/profile");
        public final String label, method, path;
        Exercise(String label, String method, String path) {
            this.label=label; this.method=method; this.path=path;
        }
        @Override public String toString(){return label;}
    }
    public static final class Request {
        public final Exercise exercise;
        public final String displayName;
        public Request(Exercise exercise,String displayName){
            this.exercise=Objects.requireNonNull(exercise);
            this.displayName=Objects.requireNonNull(displayName);
            if(displayName.length()>80 || displayName.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Name must contain at most 80 printable characters.");
        }
        public String wirePreview(){
            return exercise.method+" "+exercise.path+" HTTP/1.1\nHost: practice.invalid\nAccept: "+mime(exercise)+"\n\n"+requestBody(this);
        }
    }
    public static final class Response {
        public final int status;
        public final String mime, body;
        public final long elapsedNanos;
        Response(int status,String mime,String body,long elapsedNanos){
            this.status=status;this.mime=mime;this.body=body;this.elapsedNanos=elapsedNanos;
        }
        public int bytes(){return body.getBytes(StandardCharsets.UTF_8).length;}
        public String raw(){
            return "HTTP/1.1 "+status+(status==200?" OK":" Invalid name")+"\nContent-Type: "+mime+"\nContent-Length: "+bytes()+"\n\n"+body;
        }
        public String preview(){
            return "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><meta http-equiv='Content-Security-Policy' content=\"default-src 'none';style-src 'unsafe-inline'\"><style>body{font:16px system-ui;margin:20px;color:#111;background:#fff}pre{white-space:pre-wrap;overflow-wrap:anywhere;padding:12px;background:#eee;border-radius:8px}</style></head><body><h2>Local response · "+status+"</h2><p>"+html(mime)+" · "+bytes()+" bytes</p><pre>"+html(body)+"</pre></body></html>";
        }
    }
    public static final class Record {
        public final long time;
        public final Exercise exercise;
        public final int status, bytes;
        Record(Request request,Response response){time=System.currentTimeMillis();exercise=request.exercise;status=response.status;bytes=response.bytes();}
        public String summary(){return exercise.label+" | "+status+" | "+bytes+" bytes";}
    }
    public static final class Session {
        private final ArrayList<Record> history=new ArrayList<>();
        public List<Record> history(){return Collections.unmodifiableList(new ArrayList<>(history));}
        public void clearHistory(){history.clear();}
        private Request pending, last;
        private Response lastResponse;
        private boolean inspection;
        public void setInspection(boolean enabled){inspection=enabled;if(!enabled)pending=null;}
        public boolean inspection(){return inspection;}
        public Request pending(){return pending;}
        public Request last(){return last;}
        public Response lastResponse(){return lastResponse;}
        public Response submit(Request request){
            Objects.requireNonNull(request);
            if(inspection){
                if(pending!=null)throw new IllegalStateException("Resolve the held request first.");
                pending=request;return null;
            }
            return execute(request);
        }
        public void editHeld(Request request){
            if(pending==null)throw new IllegalStateException("No held request.");
            if(request.exercise!=pending.exercise)throw new IllegalArgumentException("The selected exercise cannot change while held.");
            pending=request;
        }
        public Response forward(){if(pending==null)throw new IllegalStateException("No held request.");Request request=pending;pending=null;return execute(request);}
        public void drop(){pending=null;}
        public Response repeat(Request request){return execute(request);}
        private Response execute(Request request){last=request;lastResponse=respond(request);if(history.size()>=100)history.remove(0);history.add(new Record(request,lastResponse));return lastResponse;}
        public void reset(){inspection=false;pending=null;last=null;lastResponse=null;history.clear();}
    }
    private PracticeService(){}
    public static Response respond(Request request){
        long start=System.nanoTime();
        boolean blank=request.displayName.trim().isEmpty();
        String result;
        if(request.exercise==Exercise.SOAP_STATUS){
            result="<status><name>"+html(request.displayName)+"</name><ready>"+(!blank)+"</ready></status>";
        }else if(request.exercise==Exercise.GRAPHQL_PROFILE){
            result="{\"data\":{\"profile\":{\"displayName\":"+json(request.displayName)+",\"ready\":"+(!blank)+"}}}";
        }else{
            result="{\"displayName\":"+json(request.displayName)+",\"ready\":"+(!blank)+"}";
        }
        return new Response(blank?422:200,mime(request.exercise),result,System.nanoTime()-start);
    }
    public static List<String> practiceCases(){return Collections.unmodifiableList(Arrays.asList("Demo user","Alex","", "  ","Name with spaces","Unicode é"));}
    private static String mime(Exercise e){return e==Exercise.SOAP_STATUS?"application/xml":"application/json";}
    private static String requestBody(Request r){
        if(r.exercise==Exercise.SOAP_STATUS)return "<statusRequest><name>"+html(r.displayName)+"</name></statusRequest>";
        if(r.exercise==Exercise.GRAPHQL_PROFILE)return "{\"query\":\"query Profile($name: String!) { profile(name: $name) { displayName ready } }\",\"variables\":{\"name\":"+json(r.displayName)+"}}";
        return "Display name (local fixture input): "+r.displayName;
    }
    static String html(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");}
    static String json(String s){return "\""+s.replace("\\","\\\\").replace("\"","\\\"")+"\"";}
}
