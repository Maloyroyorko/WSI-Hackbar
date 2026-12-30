import id.my.websecurityinsights.hackbar.PracticeService;
public class PracticeServiceTest {
    private static void check(boolean b){if(!b)throw new AssertionError("practice assertion");}
    public static void main(String[] args){
        for(var type:PracticeService.Exercise.values()){
            var r=new PracticeService.Request(type,"Demo");
            check(PracticeService.respond(r).status==200);
            check(PracticeService.respond(new PracticeService.Request(type,"")).status==422);
            check(PracticeService.respond(r).bytes()>0);
        }
        var session=new PracticeService.Session();
        var input=new PracticeService.Request(PracticeService.Exercise.REST_PROFILE,"Demo");
        session.setInspection(true);
        check(session.submit(input)==null);check(session.pending()==input);check(session.lastResponse()==null);
        try{session.submit(input);throw new AssertionError("overwritten queue");}catch(IllegalStateException expected){}
        session.editHeld(new PracticeService.Request(input.exercise,"Alex"));
        check(session.forward().body.contains("Alex"));check(session.pending()==null);
        session.submit(input);session.drop();check(session.pending()==null);
        check(session.repeat(input).status==200);
        session.submit(input);session.setInspection(false);check(session.pending()==null);
        check(session.submit(input).status==200);
        var escaped=PracticeService.respond(new PracticeService.Request(input.exercise,"<script>"));
        check(!escaped.preview().contains("<script>"));
        check(escaped.preview().contains("&lt;script&gt;"));
        check(PracticeService.practiceCases().size()==6);
        try{new PracticeService.Request(input.exercise,"x".repeat(81));throw new AssertionError("length");}catch(IllegalArgumentException expected){}
        session.reset();check(session.lastResponse()==null&&!session.inspection());
        System.out.println("Practice service tests passed: 3 fixtures, queue lifecycle, manual repetition, safe preview, fixed cases, input bounds.");
    }
}
