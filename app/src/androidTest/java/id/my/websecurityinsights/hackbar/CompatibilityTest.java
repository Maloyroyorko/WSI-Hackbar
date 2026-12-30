package id.my.websecurityinsights.hackbar;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class CompatibilityTest {
    private View find(View view,Class<?> type,String value){
        if(type.isInstance(view)&&(value==null||(view instanceof TextView&&value.contentEquals(((TextView)view).getText()))))return view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View result=find(group.getChildAt(i),type,value);if(result!=null)return result;}}
        return null;
    }
    @Test public void nativeWorkspaceAndRotation(){
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(a->{
                assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0);
                View root=a.getWindow().getDecorView();
                View open=find(root,Button.class,"Open HackBar workspace");assertNotNull(open);open.performClick();
                EditText draft=(EditText)find(root,EditText.class,null);assertNotNull(draft);draft.setText("temporary fixture");
                View next=find(root,Button.class,"Next");assertNotNull(next);next.performClick();
                View previous=find(root,Button.class,"Previous");assertNotNull(previous);previous.performClick();
                assertEquals("temporary fixture",((EditText)find(root,EditText.class,null)).getText().toString());
            });
            scenario.recreate();
            scenario.onActivity(a->{View root=a.getWindow().getDecorView();assertNotNull(find(root,Button.class,"Next"));assertEquals("",((EditText)find(root,EditText.class,null)).getText().toString());});
        }
    }
    @Test public void repeaterAndOfflineJwtPreview(){
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(a->{
                try{
                    java.lang.reflect.Method open=MainActivity.class.getDeclaredMethod("showRepeater");
                    open.setAccessible(true);open.invoke(a);
                }catch(ReflectiveOperationException e){throw new AssertionError(e);}
                View root=a.getWindow().getDecorView();
                assertNotNull(find(root,TextView.class,"Request · live fixture preview"));
                assertNotNull(find(root,TextView.class,"Response · last matching request"));
                View send=find(root,Button.class,"Send once");assertNotNull(send);send.performClick();
                View render=find(root,Button.class,"Render response");assertNotNull(render);assertTrue(render.isEnabled());
                EditText draft=(EditText)find(root,EditText.class,null);assertNotNull(draft);draft.setText("Different fixture");
                assertFalse(render.isEnabled());
                View inspect=find(root,Button.class,"Inspect pasted HTTP / JWT offline");assertNotNull(inspect);inspect.performClick();
                EditText input=(EditText)find(root,EditText.class,null);assertNotNull(input);
                java.util.Base64.Encoder b64=java.util.Base64.getUrlEncoder().withoutPadding();
                String h=b64.encodeToString("{\"alg\":\"HS256\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                String p=b64.encodeToString("{\"example\":true}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                String sample="Authorization: Bearer "+h+"."+p+".c2FtcGxl";
                input.setText(sample);find(root,Button.class,"Inspect message").performClick();
                TextView preview=findSpanned(root,sample);assertNotNull(preview);
                android.text.Spanned spans=(android.text.Spanned)preview.getText();
                assertEquals(1,spans.getSpans(0,spans.length(),android.text.style.ClickableSpan.class).length);
                find(root,Button.class,"Clear").performClick();assertEquals("",preview.getText().toString());
            });
        }
    }
    private TextView findSpanned(View v,String value){
        if(v instanceof TextView&&!(v instanceof EditText)&&value.contentEquals(((TextView)v).getText())&&((TextView)v).getText() instanceof android.text.Spanned)return (TextView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView t=findSpanned(g.getChildAt(i),value);if(t!=null)return t;}}
        return null;
    }
    @Test public void keystoreRoundTrip(){
        Context context=ApplicationProvider.getApplicationContext();
        String scope="compat_smoke_v1";SecureStore store=new SecureStore(context,scope);
        assertTrue(store.edit().clear().commit());assertTrue(store.edit().putString("sample","local fixture").commit());
        assertEquals("local fixture",new SecureStore(context,scope).getString("sample",""));
        String envelope=context.getSharedPreferences(scope,Context.MODE_PRIVATE).getString("sample","");
        assertNotNull(envelope);assertTrue(envelope.startsWith("v1."));assertFalse(envelope.contains("local fixture"));
        assertTrue(context.getSharedPreferences(scope,Context.MODE_PRIVATE).edit().putString("sample",envelope+"bad").commit());
        assertEquals("rejected",new SecureStore(context,scope).getString("sample","rejected"));
        assertTrue(store.edit().clear().commit());
    }
}
