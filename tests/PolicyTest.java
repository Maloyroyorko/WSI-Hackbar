import id.my.websecurityinsights.hackbar.WorkspacePolicy;
public class PolicyTest {
    static void expect(boolean value) { if(!value) throw new AssertionError("Policy assertion failed"); }
    public static void main(String[] args) {
        expect(WorkspacePolicy.validHttps("https://example.com/"));
        for(String invalid : new String[]{"http://example.com","file:///tmp/a","javascript:alert(1)","https://user@example.com","intent://a","not-a-url","https://"}) expect(!WorkspacePolicy.validHttps(invalid));
        expect(WorkspacePolicy.links("<a href='#demo'>Demo</a>").equals("#demo\n"));
        expect(WorkspacePolicy.links("<p>none</p>").equals("No quoted links found."));
        expect(WorkspacePolicy.links("<a href='a'>a</a>".repeat(250)).lines().count()==200);
        System.out.println("Policy tests passed (HTTPS validation, local link labels, result cap)");
    }
}
