import javax.tools.*;
import com.sun.source.util.JavacTask;
import java.util.*;
public class SyntaxCheck {
    public static void main(String[] paths) throws Exception {
        JavaCompiler c=ToolProvider.getSystemJavaCompiler();
        if(c==null) throw new IllegalStateException("JDK compiler unavailable");
        DiagnosticCollector<JavaFileObject> d=new DiagnosticCollector<>();
        try(StandardJavaFileManager fm=c.getStandardFileManager(d,null,null)){
            JavacTask task=(JavacTask)c.getTask(null,fm,d,List.of("-proc:none"),null,fm.getJavaFileObjectsFromStrings(Arrays.asList(paths)));
            task.parse();
            for(var x:d.getDiagnostics()) if(x.getKind()==Diagnostic.Kind.ERROR) throw new IllegalStateException(x.toString());
        }
        System.out.println("Java syntax parse passed (no Android type resolution)");
    }
}
