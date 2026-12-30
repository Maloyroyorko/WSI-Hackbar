package id.my.websecurityinsights.hackbar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import android.webkit.*;
import org.json.JSONArray;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class MainActivity extends Activity {
    private LinearLayout root, content, editorPanel;
    private TextView screenTitle, categoryTitle, status;
    private EditText address;
    private WebView browser, editorWeb;
    private SharedPreferences prefs;
    private boolean dark;
    private volatile boolean practice = true;
    private String localDocument = "", importedDocument = "", page = "Browser";
    private int selectedCategory = 0;
    private float startX, startY;
    private final String[] categories = {"Request", "Headers", "Body", "Cookies", "Notes", "Encoder"};
    private final Map<String,String> drafts = new HashMap<>();
    private final PracticeService.Session lab = new PracticeService.Session();
    private PracticeService.Request repeaterDraft;
    private android.os.Handler labHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable labRun;
    private WebView responsePreview;
    private static final int IMPORT_HTML = 7, EXPORT_REPORT=8, IMPORT_PLUGIN=9;
    private final PluginRegistry plugins=new PluginRegistry();
    private SecureStore pluginPrefs, privatePrefs;
    private int rejectedPlugins;
    private String reportDraft;
    private final java.util.concurrent.ThreadPoolExecutor fileWorker=new java.util.concurrent.ThreadPoolExecutor(1,1,0,java.util.concurrent.TimeUnit.MILLISECONDS,new java.util.concurrent.ArrayBlockingQueue<>(2));
    private volatile boolean destroyed;
    private void fileTask(Runnable task){try{fileWorker.execute(task);}catch(java.util.concurrent.RejectedExecutionException e){notice("Workspace is busy. Try again.");}}
    private void aliveUi(Runnable task){runOnUiThread(()->{if(!destroyed)task.run();});}
    private final Map<String,PracticeService.Request> templates=new LinkedHashMap<>();
    private static final int MAX_DOC = 512 * 1024;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("workspace", MODE_PRIVATE);
        privatePrefs=new SecureStore(this,"private_v2");pluginPrefs=new SecureStore(this,"plugin_secure_v2");
        migrateStorage();restorePlugins();
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        dark = prefs.getBoolean("dark", false);
        if(saved!=null)selectedCategory=Math.max(0,Math.min(categories.length-1,saved.getInt("category")));
        localDocument=asset("practice.html");
        buildShell();browser=new WebView(this);configureBrowser();openPractice();
        if(saved!=null&&"HackBar".equals(saved.getString("screen")))showWorkspace();else showBrowser();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("category",selectedCategory);
        out.putString("screen",page.equals("HackBar")?"HackBar":"Browser");
    }
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private int bg() { return dark ? Color.rgb(17,17,17) : Color.WHITE; }
    private int fg() { return dark ? Color.WHITE : Color.rgb(17,17,17); }
    private int surface() { return dark ? Color.rgb(39,39,39) : Color.rgb(238,238,238); }
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private TextView text(String value, int size) { TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(fg()); t.setPadding(dp(8),dp(6),dp(8),dp(6)); return t; }
    private Button button(String title, Runnable run) { Button b = new Button(this); b.setText(title); b.setAllCaps(false); b.setTextColor(fg()); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(surface())); b.setMinHeight(dp(48));b.setMinimumWidth(dp(48)); b.setOnClickListener(v -> run.run()); return b; }
    private void buttonInto(LinearLayout l,String s,Runnable r) { l.addView(button(s,r)); }
    private EditText field(String value, String hint) { EditText e = new EditText(this); e.setTextColor(fg()); e.setHintTextColor(dark ? Color.LTGRAY : Color.DKGRAY); e.setHint(hint); e.setSaveEnabled(false);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);e.setText(value);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4096)}); e.setTextSize(14); return e; }
    private void buildShell() {
        root = column(); root.setBackgroundColor(bg());root.setSaveFromParentEnabled(false);
        root.setOnApplyWindowInsetsListener((v,insets) -> { v.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom()); return insets.consumeSystemWindowInsets(); });
        getWindow().setStatusBarColor(bg()); getWindow().setNavigationBarColor(bg());
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout bar = row();
        ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.wsi_logo); logo.setContentDescription("Web Security Insights logo"); bar.addView(logo,new LinearLayout.LayoutParams(dp(44),dp(44)));
        screenTitle = text("WSI HackBar",20); screenTitle.setTypeface(null,android.graphics.Typeface.BOLD);
        screenTitle.setMaxLines(2);if(android.os.Build.VERSION.SDK_INT>=28)screenTitle.setAccessibilityHeading(true);bar.addView(screenTitle,new LinearLayout.LayoutParams(0,-2,1));
        Button menu = button("☰",this::menu); menu.setContentDescription("Open tools menu"); bar.addView(menu,new LinearLayout.LayoutParams(dp(56),dp(50)));
        root.addView(bar); content=column(); root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
    }
    private void destroyEditor(){if(editorWeb!=null){if(editorWeb.getParent()!=null)((android.view.ViewGroup)editorWeb.getParent()).removeView(editorWeb);editorWeb.destroy();editorWeb=null;}}
    private void stopLabRun(){if(labRun!=null){labHandler.removeCallbacks(labRun);labRun=null;}}
    private void destroyPreview(){if(responsePreview!=null){if(responsePreview.getParent()!=null)((android.view.ViewGroup)responsePreview.getParent()).removeView(responsePreview);responsePreview.destroy();responsePreview=null;}}
    private void setScreen(String name) {
        stopLabRun();destroyPreview();
        page=name; screenTitle.setText(name.equals("Browser")?"WSI HackBar":name); content.removeAllViews();
        destroyEditor();
    }
    private void hardenWebSettings(WebSettings s){
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setSaveFormData(false);s.setSafeBrowsingEnabled(true);s.setMediaPlaybackRequiresUserGesture(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    }
    private void configureBrowser() {
        WebSettings s=browser.getSettings(); hardenWebSettings(s);s.setJavaScriptEnabled(false); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setDomStorageEnabled(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportMultipleWindows(false); s.setGeolocationEnabled(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(browser,false);
        browser.setWebChromeClient(new WebChromeClient());
        browser.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (practice) { if ("https://practice.invalid".equals(r.getUrl().getScheme()+"://"+r.getUrl().getHost())) return false; notice("Practice content cannot open external pages. Use the address bar."); return true; }
                String target=r.getUrl().toString();
                if(!validHttps(target)) { notice("Only HTTPS web navigation is allowed."); return true; }
                practice=false; return false;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if(practice) return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
                return null;
            }
            @Override public void onPageFinished(WebView v,String url){ practice = url != null && url.startsWith("https://practice.invalid/"); if(address!=null && page.equals("Browser")) address.setText(practice?"Local practice":url); }
            @Override public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail detail){if(view.getParent()!=null)((android.view.ViewGroup)view.getParent()).removeView(view);view.destroy();browser=new WebView(MainActivity.this);configureBrowser();openPractice();if(page.equals("Browser"))showBrowser();notice("Browser restarted after renderer failure.");return true;}
        });
        browser.setBackgroundColor(bg());
    }
    private static boolean validHttps(String value) { return WorkspacePolicy.validHttps(value); }
    private void openPractice(){practice=true; browser.stopLoading(); browser.loadDataWithBaseURL("https://practice.invalid/",localDocument,"text/html","UTF-8",null);}
    private void navigate(){
        String url=address.getText().toString().trim();
        if(url.equals("Local practice")){openPractice();return;}
        if(!validHttps(url)){notice("Enter a full HTTPS URL.");return;}
        practice=false;browser.loadUrl(url);
    }
    private void showBrowser(){
        setScreen("Browser");
        LinearLayout controls=row(); address=field(practice?"Local practice":Objects.toString(browser.getUrl(),""),"https://example.com"); address.setSingleLine(true);
        controls.addView(address,new LinearLayout.LayoutParams(0,dp(52),1));buttonInto(controls,"Go",this::navigate);content.addView(controls);
        HorizontalScrollView bar=new HorizontalScrollView(this);LinearLayout actions=row();
        buttonInto(actions,"Back",()->{if(browser.canGoBack())browser.goBack();});buttonInto(actions,"Forward",()->{if(browser.canGoForward())browser.goForward();});buttonInto(actions,"Reload",()->{if(practice)openPractice();else browser.reload();});
        buttonInto(actions,"Practice",this::openPractice);buttonInto(actions,"Find",this::find);buttonInto(actions,"Bookmark",this::saveBookmark);buttonInto(actions,"Source",this::viewSource);buttonInto(actions,"Links",this::showLinks);bar.addView(actions);content.addView(bar);
        if(browser.getParent()!=null)((android.view.ViewGroup)browser.getParent()).removeView(browser);
        content.addView(browser,new LinearLayout.LayoutParams(-1,0,1));
        Button edit=button("Open HackBar workspace",this::showWorkspace);content.addView(edit);
    }
    private void showWorkspace(){
        setScreen("HackBar");HorizontalScrollView scroll=new HorizontalScrollView(this);LinearLayout chips=row();
        for(int i=0;i<categories.length;i++){final int index=i;buttonInto(chips,categories[i],()->selectCategory(index));}
        scroll.addView(chips);content.addView(scroll);
        categoryTitle=text("",18);categoryTitle.setTypeface(null,android.graphics.Typeface.BOLD);content.addView(categoryTitle);
        categoryTitle.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN){startX=e.getX();startY=e.getY();return true;}if(e.getAction()==MotionEvent.ACTION_UP){float dx=e.getX()-startX,dy=e.getY()-startY;if(Math.abs(dx)>dp(45)&&Math.abs(dx)>Math.abs(dy))selectCategory(selectedCategory+(dx<0?1:-1));return true;}return true;});
        LinearLayout arrows=row();buttonInto(arrows,"Previous",()->selectCategory(selectedCategory-1));buttonInto(arrows,"Next",()->selectCategory(selectedCategory+1));content.addView(arrows);
        editorPanel=column();content.addView(editorPanel,new LinearLayout.LayoutParams(-1,0,1));
        status=text("Local drafts • use the Practice API Client for isolated exercises.",12);content.addView(status);
        selectCategory(selectedCategory);
    }
    private void selectCategory(int index){
        selectedCategory=(index+categories.length)%categories.length;String name=categories[selectedCategory];categoryTitle.setText(name+"  ·  Swipe to switch");
        editorPanel.removeAllViews();destroyEditor();
        if(name.equals("Encoder")){renderEncoder();return;}
        String hint;
        switch(name){case "Request":hint="Method and URL (draft)";break;case "Headers":hint="Header names and values";break;case "Body":hint="Request body";break;case "Cookies":hint="Synthetic cookie example";break;default:hint="Workspace notes";}
        EditText input=field(drafts.getOrDefault(name,""),hint);input.setGravity(Gravity.TOP);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32768)});
        input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int start,int before,int count){drafts.put(name,s.toString());}public void afterTextChanged(android.text.Editable e){}});
        editorPanel.addView(input,new LinearLayout.LayoutParams(-1,0,1));
        buttonInto(editorPanel,"Clear draft",()->input.setText(""));
    }
    private void renderEncoder(){
        editorWeb=new WebView(this);WebSettings s=editorWeb.getSettings();hardenWebSettings(s);s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setDomStorageEnabled(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        editorWeb.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}@Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){destroyEditor();if(page.equals("HackBar"))selectCategory(selectedCategory);notice("Offline editor restarted.");return true;}});
        editorPanel.addView(editorWeb,new LinearLayout.LayoutParams(-1,0,1));
        editorWeb.loadDataWithBaseURL(null,asset("editor.html").replace("{{THEME}}",dark?"dark":"").replace("{{SCRIPT}}",asset("editor.js")),"text/html","UTF-8",null);
    }
    private AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);}
    private void menu(){
        String[] list={"Browser","HackBar","Bookmarks","Import HTML for inspection","Practice API Client","Interceptor","Repeater","Intruder (lab)","HTTP History","Comparer","Certificate Manager","Hash tools","JWT Analyzer","Query manager","Cookie inspector","Security lessons","Plugin Manager","Privacy controls","Theme","About"};
        dialog().setTitle("WSI HackBar tools").setItems(list,(d,i)->{
            switch(i){case 0:showBrowser();break;case 1:showWorkspace();break;case 2:showBookmarks();break;case 3:importDocument();break;case 4:showApiClient();break;case 5:showInterceptor();break;case 6:showRepeater();break;case 7:showIntruder();break;case 8:showHistory();break;case 9:showComparer();break;case 10:showCertificates();break;case 11:showHash();break;case 12:showJwt();break;case 13:showTemplates();break;case 14:showCookies();break;case 15:showLessons();break;case 16:showPlugins();break;case 17:showPrivacy();break;case 18:toggleTheme();break;case 19:showAbout();break;default:showPlanned(list[i]);}
        }).show();
    }

    private LinearLayout labForm(String title){
        setScreen(title);
        ScrollView scroll=new ScrollView(this);
        LinearLayout box=column();box.setPadding(dp(12),dp(4),dp(12),dp(12));
        scroll.addView(box);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        box.addView(text("Isolated practice · in-process service · no network destination",12));
        return box;
    }
    private Spinner exercisePicker(LinearLayout box,PracticeService.Exercise selected){
        Spinner spinner=new Spinner(this);
        ArrayAdapter<PracticeService.Exercise> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,PracticeService.Exercise.values());
        spinner.setAdapter(adapter);spinner.setSelection(selected.ordinal());box.addView(spinner);
        return spinner;
    }
    private EditText nameField(LinearLayout box,String initial){
        box.addView(text("Display name",15));
        EditText name=field(initial,"Synthetic name");name.setSingleLine(true);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});box.addView(name);return name;
    }
    private void showApiClient(){
        LinearLayout box=labForm("Practice API Client");
        Spinner exercise=exercisePicker(box,PracticeService.Exercise.REST_PROFILE);EditText name=nameField(box,"Demo user");
        TextView result=text("Select a fixture to inspect its request.",14);result.setTextIsSelectable(true);box.addView(result);
        buttonInto(box,"Inspect request",()->{try{result.setText(new PracticeService.Request((PracticeService.Exercise)exercise.getSelectedItem(),name.getText().toString()).wirePreview());}catch(IllegalArgumentException e){notice(e.getMessage());}});
        buttonInto(box,"Submit to practice service",()->{try{PracticeService.Request req=new PracticeService.Request((PracticeService.Exercise)exercise.getSelectedItem(),name.getText().toString());PracticeService.Response response=lab.submit(req);if(response==null)showInterceptor();else{repeaterDraft=req;result.setText(response.raw());}}catch(IllegalArgumentException|IllegalStateException e){notice(e.getMessage());}});
        buttonInto(box,"View last response",this::showResponsePreview);
    }
    private void showInterceptor(){
        LinearLayout box=labForm("Interceptor");
        Switch control=new Switch(this);control.setText("Hold requests from Practice API Client");control.setTextColor(fg());control.setChecked(lab.inspection());box.addView(control);
        control.setOnCheckedChangeListener((v,on)->{lab.setInspection(on);showInterceptor();});
        PracticeService.Request held=lab.pending();
        if(held==null){box.addView(text("No held practice request.",16));buttonInto(box,"Open Practice API Client",this::showApiClient);return;}
        TextView raw=text(held.wirePreview(),13);raw.setTextIsSelectable(true);box.addView(raw);
        EditText name=nameField(box,held.displayName);
        buttonInto(box,"Save held edit",()->{try{lab.editHeld(new PracticeService.Request(held.exercise,name.getText().toString()));showInterceptor();}catch(IllegalArgumentException e){notice(e.getMessage());}});
        buttonInto(box,"Copy saved request to Repeater",()->{repeaterDraft=lab.pending();showRepeater();});
        buttonInto(box,"Forward saved request",()->{repeaterDraft=lab.pending();lab.forward();showResponsePreview();});
        buttonInto(box,"Drop request",()->{lab.drop();showInterceptor();});
    }
    private TextView messagePane(LinearLayout box,String label,int height){
        box.addView(text(label,15));
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(surface());
        TextView message=text("",13);message.setTypeface(android.graphics.Typeface.MONOSPACE);
        message.setTextIsSelectable(true);message.setSaveEnabled(false);
        scroll.addView(message,new ScrollView.LayoutParams(-1,-2));
        box.addView(scroll,new LinearLayout.LayoutParams(-1,dp(height)));
        return message;
    }
    private void showRepeater(){
        LinearLayout box=labForm("Repeater");
        if(repeaterDraft==null)repeaterDraft=new PracticeService.Request(PracticeService.Exercise.REST_PROFILE,"Demo user");
        Spinner exercise=exercisePicker(box,repeaterDraft.exercise);
        EditText name=nameField(box,repeaterDraft.displayName);
        TextView request=messagePane(box,"Request · live fixture preview",168);
        LinearLayout actions=row();box.addView(actions);
        Button send=button("Send once",()->{});Button render=button("Render response",this::showResponsePreview);
        actions.addView(send,new LinearLayout.LayoutParams(0,-2,1));actions.addView(render,new LinearLayout.LayoutParams(0,-2,1));
        TextView result=messagePane(box,"Response · last matching request",190);
        Runnable refresh=()->{
            try{
                repeaterDraft=new PracticeService.Request((PracticeService.Exercise)exercise.getSelectedItem(),name.getText().toString());
                populateTokenPreview(request,repeaterDraft.wirePreview());
                PracticeService.Request last=lab.last();
                boolean matches=last!=null&&last.exercise==repeaterDraft.exercise&&last.displayName.equals(repeaterDraft.displayName);
                result.setText(matches&&lab.lastResponse()!=null?lab.lastResponse().raw():"Send the current fixture to view its response.");
                render.setEnabled(matches&&lab.lastResponse()!=null);send.setEnabled(true);
            }catch(IllegalArgumentException e){request.setText(e.getMessage());result.setText("Invalid draft.");render.setEnabled(false);send.setEnabled(false);}
        };
        send.setOnClickListener(v->{try{repeaterDraft=new PracticeService.Request((PracticeService.Exercise)exercise.getSelectedItem(),name.getText().toString());lab.repeat(repeaterDraft);refresh.run();}catch(IllegalArgumentException e){notice(e.getMessage());}});
        exercise.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(android.widget.AdapterView<?> parent,View v,int position,long id){refresh.run();}
            public void onNothingSelected(android.widget.AdapterView<?> parent){}
        });
        name.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){refresh.run();}
            public void afterTextChanged(android.text.Editable e){}
        });
        buttonInto(box,"Inspect pasted HTTP / JWT offline",this::showOfflineMessage);
        buttonInto(box,"Clear local session",()->{lab.reset();repeaterDraft=null;showRepeater();});
        refresh.run();
    }
    private void populateTokenPreview(TextView target,String message){
        android.text.SpannableString colored=new android.text.SpannableString(message);
        java.util.regex.Matcher tokens=java.util.regex.Pattern.compile("(?<![A-Za-z0-9_.-])[A-Za-z0-9_-]{2,4096}\\.[A-Za-z0-9_-]{2,8192}\\.[A-Za-z0-9_-]{2,4096}(?![A-Za-z0-9_.-])").matcher(message);
        int found=0;
        while(found<8&&tokens.find()){
            final String token=tokens.group();
            try{
                String[] parts=AdvancedTools.jwtParts(token);
                if(!(parseBoundedJson(AdvancedTools.jwtText(parts[0])) instanceof org.json.JSONObject)||!(parseBoundedJson(AdvancedTools.jwtText(parts[1])) instanceof org.json.JSONObject))continue;
                java.util.Base64.getUrlDecoder().decode(parts[2]);
            }catch(Exception e){continue;}
            found++;
            colored.setSpan(new android.text.style.ClickableSpan(){
                @Override public void onClick(View widget){showJwtDraft(token);}
                @Override public void updateDrawState(android.text.TextPaint paint){paint.setColor(dark?Color.rgb(128,228,160):Color.rgb(0,110,48));paint.setUnderlineText(true);}
            },tokens.start(),tokens.end(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        target.setText(colored);target.setTextIsSelectable(found==0);
        if(found>0)target.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
    }
    private void showOfflineMessage(){
        LinearLayout box=utilityForm("HTTP / JWT Inspector","Paste a message for offline inspection. Green underlined JWTs open a decoded JSON draft. No request is transmitted or signed.");
        EditText input=inputArea(box,"Paste HTTP message or JWT");
        input.setTypeface(android.graphics.Typeface.MONOSPACE);input.setInputType(input.getInputType()|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        TextView preview=messagePane(box,"Message preview",240);
        buttonInto(box,"Inspect message",()->populateTokenPreview(preview,input.getText().toString()));
        buttonInto(box,"Clear",()->{input.setText("");preview.setText("");});
        buttonInto(box,"Back to Repeater",this::showRepeater);
    }
    private void showJwtDraft(String token){
        try{
            String[] parts=AdvancedTools.jwtParts(token);
            String h=((org.json.JSONObject)parseBoundedJson(AdvancedTools.jwtText(parts[0]))).toString(2);
            String p=((org.json.JSONObject)parseBoundedJson(AdvancedTools.jwtText(parts[1]))).toString(2);
            ScrollView scroll=new ScrollView(this);LinearLayout box=column();box.setPadding(dp(12),0,dp(12),dp(12));scroll.addView(box);
            box.addView(text("Unverified decoded JSON · editing creates a local draft only. No token is generated or sent.",13));
            box.addView(text("Header",15));EditText header=inputArea(box,"Header JSON");header.setText(h);
            box.addView(text("Payload",15));EditText payload=inputArea(box,"Payload JSON");payload.setText(p);
            header.setTypeface(android.graphics.Typeface.MONOSPACE);payload.setTypeface(android.graphics.Typeface.MONOSPACE);
            header.setInputType(header.getInputType()|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);payload.setInputType(payload.getInputType()|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            TextView status=resultArea(box);
            buttonInto(box,"Validate JSON draft",()->{try{
                Object a=parseBoundedJson(header.getText().toString()),b=parseBoundedJson(payload.getText().toString());
                if(!(a instanceof org.json.JSONObject)||!(b instanceof org.json.JSONObject))throw new IllegalArgumentException();
                status.setText("JSON objects valid. Draft is unverified and not a signed JWT.");
            }catch(Exception e){status.setText("Invalid JSON object.");}});
            AlertDialog d=dialog().setTitle("JWT JSON editor").setView(scroll).setNegativeButton("Close",null).create();
            d.setOnDismissListener(x->{header.setText("");payload.setText("");status.setText("");});d.show();
        }catch(Exception e){notice("Malformed JWT.");}
    }
    private void showResponsePreview(){
        PracticeService.Response response=lab.lastResponse();
        if(response==null){notice("Submit a practice request first.");return;}
        setScreen("Response preview");
        content.addView(text("Local snapshot · no public URL or script execution",12));
        responsePreview=new WebView(this);
        WebSettings s=responsePreview.getSettings();hardenWebSettings(s);s.setJavaScriptEnabled(false);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setDomStorageEnabled(false);
        responsePreview.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}@Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){destroyPreview();if(page.equals("Response preview"))showResponsePreview();return true;}});
        content.addView(responsePreview,new LinearLayout.LayoutParams(-1,0,1));responsePreview.loadDataWithBaseURL(null,response.preview(),"text/html","UTF-8",null);
        buttonInto(content,"Raw response",()->showTextScreen("Practice response",response.raw()));
        buttonInto(content,"Back to Repeater",this::showRepeater);
    }
    private void showIntruder(){
        LinearLayout box=labForm("Intruder (lab)");
        box.addView(text("Run six built-in input-validation examples sequentially. No custom targets or payload lists.",14));
        Spinner exercise=exercisePicker(box,PracticeService.Exercise.REST_PROFILE);
        TextView results=text("Ready",14);results.setTextIsSelectable(true);box.addView(results);
        buttonInto(box,"Run practice cases",()->{
            stopLabRun();
            PracticeService.Exercise chosen=(PracticeService.Exercise)exercise.getSelectedItem();
            List<String> cases=PracticeService.practiceCases();
            StringBuilder output=new StringBuilder("Example | Status | Bytes | Local time\n");
            results.setText(output.toString());
            labRun=new Runnable(){int index=0;public void run(){if(labRun!=this)return;if(index>=cases.size()){labRun=null;results.append("\nComplete · "+cases.size()+" cases");return;}PracticeService.Response response=PracticeService.respond(new PracticeService.Request(chosen,cases.get(index)));output.append(index+1).append(" | ").append(response.status).append(" | ").append(response.bytes()).append(" | ").append(response.elapsedNanos/1000).append(" μs\n");results.setText(output.toString());index++;labHandler.postDelayed(this,180);}};
            labHandler.post(labRun);
        });
        buttonInto(box,"Stop",()->{stopLabRun();results.append("\nStopped.");});
    }
    private LinearLayout utilityForm(String title,String description){
        setScreen(title);ScrollView scroll=new ScrollView(this);LinearLayout box=column();box.setPadding(dp(12),dp(8),dp(12),dp(12));scroll.addView(box);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));box.addView(text(description,14));return box;
    }
    private EditText inputArea(LinearLayout box,String hint){
        EditText e=field("",hint);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);e.setMinLines(3);e.setGravity(Gravity.TOP);e.setSaveEnabled(false);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(AdvancedTools.LIMIT)});box.addView(e);return e;
    }
    private TextView resultArea(LinearLayout box){TextView t=text("",14);t.setTextIsSelectable(true);box.addView(t);return t;}
    private Spinner choices(LinearLayout box,String... values){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,values){@Override public View getView(int position,View convertView,android.view.ViewGroup parent){View view=super.getView(position,convertView,parent);if(view instanceof TextView)((TextView)view).setTextColor(fg());return view;}};a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);box.addView(s);return s;}
    private void showHistory(){
        LinearLayout box=utilityForm("HTTP History","Metadata from the current practice session. Request names, cookie values and bodies are not stored in history.");
        EditText query=field("","Filter exercise or status");query.setSingleLine(true);box.addView(query);
        Spinner filter=choices(box,"All statuses","200","422");
        TextView result=resultArea(box);
        Runnable refresh=()->{String q=query.getText().toString().toLowerCase(Locale.ROOT).trim(), code=filter.getSelectedItem().toString();StringBuilder out=new StringBuilder();List<PracticeService.Record> records=new ArrayList<>(lab.history());Collections.reverse(records);for(PracticeService.Record record:records){String row=record.summary();if((code.equals("All statuses")||code.equals(String.valueOf(record.status)))&&row.toLowerCase(Locale.ROOT).contains(q))out.append(new Date(record.time)).append(" — ").append(row).append('\n');}result.setText(out.length()==0?"No matching records.":out.toString());};
        buttonInto(box,"Apply filters",refresh);buttonInto(box,"Export metadata report",this::exportHistory);buttonInto(box,"Clear history",()->{lab.clearHistory();refresh.run();});refresh.run();
    }
    private void exportHistory(){
        StringBuilder out=new StringBuilder("WSI HackBar practice report\nMaloy Roy Orko | Web Security Insights\nNo request bodies or credentials included.\n");
        for(PracticeService.Record r:lab.history())out.append(new Date(r.time)).append(" | ").append(r.summary()).append('\n');
        reportDraft=out.toString();Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("text/plain");intent.putExtra(Intent.EXTRA_TITLE,"wsi-practice-report.txt");startActivityForResult(intent,EXPORT_REPORT);
    }
    private void showComparer(){
        LinearLayout box=utilityForm("Comparer","Compare pasted text or normalized JSON offline. Positional line differences are capped.");
        EditText left=inputArea(box,"First text"),right=inputArea(box,"Second text");Spinner mode=choices(box,"Text","JSON");TextView result=resultArea(box);
        buttonInto(box,"Compare",()->{try{String a=left.getText().toString(),b=right.getText().toString();if(mode.getSelectedItemPosition()==1){a=canonical(parseBoundedJson(a),0);b=canonical(parseBoundedJson(b),0);}result.setText(AdvancedTools.compare(a,b));}catch(Exception e){result.setText("Invalid or oversized input.");}});
    }
    private Object parseBoundedJson(String input)throws org.json.JSONException{
        int depth=0;boolean quoted=false,escaped=false;
        for(int i=0;i<input.length();i++){char ch=input.charAt(i);if(quoted){if(escaped)escaped=false;else if(ch=='\\')escaped=true;else if(ch=='"')quoted=false;}else if(ch=='"')quoted=true;else if(ch=='{'||ch=='['){if(++depth>32)throw new org.json.JSONException("Too deep");}else if(ch=='}'||ch==']')depth--;}
        org.json.JSONTokener tokener=new org.json.JSONTokener(input);Object value=tokener.nextValue();if(tokener.nextClean()!=0)throw new org.json.JSONException("Trailing content");return value;
    }
    private String canonical(Object v,int depth)throws org.json.JSONException{
        if(depth>32)throw new org.json.JSONException("JSON nesting too deep");
        if(v instanceof org.json.JSONObject){org.json.JSONObject obj=(org.json.JSONObject)v;ArrayList<String> keys=new ArrayList<>();Iterator<String> it=obj.keys();while(it.hasNext())keys.add(it.next());Collections.sort(keys);StringJoiner join=new StringJoiner(",","{","}");for(String key:keys)join.add(org.json.JSONObject.quote(key)+":"+canonical(obj.get(key),depth+1));return join.toString();}
        if(v instanceof org.json.JSONArray){org.json.JSONArray arr=(org.json.JSONArray)v;StringJoiner join=new StringJoiner(",","[","]");for(int i=0;i<arr.length();i++)join.add(canonical(arr.get(i),depth+1));return join.toString();}
        return v instanceof String?org.json.JSONObject.quote((String)v):String.valueOf(v);
    }
    private void showCertificates(){
        LinearLayout box=utilityForm("Certificate Manager","Inspect a supplied public X.509 PEM certificate. Date validity is not chain trust; no CA installation or interception.");
        EditText pem=inputArea(box,"Paste public certificate PEM");TextView result=resultArea(box);
        buttonInto(box,"Inspect certificate",()->{try{result.setText(AdvancedTools.certificate(pem.getText().toString()));}catch(Exception e){result.setText("Invalid certificate PEM.");}});
        buttonInto(box,"Clear",()->{pem.setText("");result.setText("");});
    }
    private void showHash(){
        LinearLayout box=utilityForm("Hash tools","Calculate or verify a SHA digest of provided text. No cracking or external lookups.");
        EditText input=inputArea(box,"Text");Spinner alg=choices(box,"SHA-256","SHA-384","SHA-512");EditText expected=field("","Optional expected hex digest");box.addView(expected);TextView result=resultArea(box);
        buttonInto(box,"Calculate / verify",()->{try{String hash=AdvancedTools.hash(input.getText().toString(),alg.getSelectedItem().toString());String want=expected.getText().toString().trim();result.setText(hash+(want.isEmpty()?"":want.equalsIgnoreCase(hash)?"\nMatches expected digest":"\nDoes not match"));}catch(Exception e){result.setText("Unable to calculate digest.");}});
    }
    private void showJwt(){
        LinearLayout box=utilityForm("JWT Analyzer","Offline inspection and signature verification. Only HS256 and RS256 are supported. A valid signature is not claim validation or authorization.");
        EditText token=inputArea(box,"Paste a signed JWT");Spinner alg=choices(box,"HS256","RS256");EditText key=inputArea(box,"HS256 secret or RS256 public key PEM");key.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);TextView result=resultArea(box);
        Runnable inspect=()->{try{String[] p=AdvancedTools.jwtParts(token.getText().toString().trim());org.json.JSONObject header=(org.json.JSONObject)parseBoundedJson(AdvancedTools.jwtText(p[0]));org.json.JSONObject payload=(org.json.JSONObject)parseBoundedJson(AdvancedTools.jwtText(p[1]));result.setText("Unverified header\n"+header.toString(2)+"\nUnverified payload\n"+payload.toString(2));}catch(Exception e){result.setText("Malformed signed JWT.");}};
        buttonInto(box,"Inspect",inspect);
        buttonInto(box,"Verify signature",()->{try{String jwt=token.getText().toString().trim();String chosen=alg.getSelectedItem().toString();String[] p=AdvancedTools.jwtParts(jwt);org.json.JSONObject header=(org.json.JSONObject)parseBoundedJson(AdvancedTools.jwtText(p[0]));if(!chosen.equals(header.optString("alg"))||header.has("crit"))throw new IllegalArgumentException("Algorithm mismatch or unsupported critical header.");boolean ok=AdvancedTools.verifySignature(jwt,chosen,key.getText().toString());result.setText(ok?"Signature valid for the supplied key. Claims not validated.":"Signature invalid.");}catch(Exception e){result.setText("Verification rejected: invalid key, algorithm or token.");}finally{key.setText("");}});
        buttonInto(box,"Clear",()->{token.setText("");key.setText("");result.setText("");});
    }
    private void showTemplates(){
        LinearLayout box=utilityForm("Query manager","Save and load named practice request templates in the current session. No external URLs or persistent secret storage.");
        Spinner exercise=exercisePicker(box,PracticeService.Exercise.REST_PROFILE);EditText name=nameField(box,"Demo user"),title=field("","Template name");title.setSingleLine(true);title.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});box.addView(title);
        buttonInto(box,"Save or replace template",()->{try{String label=title.getText().toString().trim();if(label.isEmpty()||(!templates.containsKey(label)&&templates.size()>=20))throw new IllegalArgumentException("Enter a name; at most 20 templates.");templates.put(label,new PracticeService.Request((PracticeService.Exercise)exercise.getSelectedItem(),name.getText().toString()));showTemplates();}catch(IllegalArgumentException e){notice(e.getMessage());}});
        for(String label:new ArrayList<>(templates.keySet())){buttonInto(box,"Open "+label+" in Repeater",()->{repeaterDraft=templates.get(label);showRepeater();});buttonInto(box,"Remove "+label,()->{templates.remove(label);showTemplates();});}
    }
    private void showCookies(){
        LinearLayout box=utilityForm("Cookie inspector","Paste a synthetic Cookie or Set-Cookie value. Only names and flag presence are displayed; values are redacted.");
        EditText input=inputArea(box,"demo=value; Secure; HttpOnly; SameSite=Lax");TextView result=resultArea(box);
        buttonInto(box,"Inspect metadata",()->{try{result.setText(AdvancedTools.cookieSummary(input.getText().toString()));}catch(Exception e){result.setText("Invalid input.");}finally{input.setText("");}});
    }
    private void showLessons(){
        LinearLayout box=utilityForm("Security lessons","Defensive web and API security learning. Examples explain prevention and do not include exploit payloads.");
        String[] names={"SQL / XPath injection","Cross-site scripting","File inclusion and traversal","Command execution","Authentication and authorization","WAF and filtering","API security","Information disclosure"};
        String[] descriptions={"Use parameterized database queries and typed inputs rather than interpreting user text as a query.","Use contextual output encoding, safe templates and a restrictive content security policy.","Resolve files against a known base directory, use allowlisted identifiers and enforce access checks.","Avoid shell execution; use structured APIs and validate permitted operations.","Enforce server-side authorization on every object and operation. Use strong authentication and session controls.","Treat filtering as defense in depth, not a replacement for correct validation and authorization.","Validate schemas, enforce object and function authorization and use bounded resource consumption.","Minimize returned data, redact logs and protect secrets. Review error responses."};
        for(int i=0;i<names.length;i++){final int index=i;buttonInto(box,names[i],()->{LinearLayout lesson=utilityForm(names[index],descriptions[index]);buttonInto(lesson,"Open isolated input-validation exercise",this::showIntruder);buttonInto(lesson,"All lessons",this::showLessons);});}
    }
    private void restorePlugins(){
        for(Map.Entry<String,?> entry:pluginPrefs.getAll().entrySet()){
            if(!entry.getKey().startsWith("package."))continue;
            try{
                if(!(entry.getValue() instanceof String)||((String)entry.getValue()).length()>180000)throw new IllegalArgumentException("Invalid stored package");
                PluginPackage p=PluginPackage.read(java.util.Base64.getDecoder().decode((String)entry.getValue()));
                if(!entry.getKey().equals("package."+p.id)||!p.fingerprint.equals(pluginPrefs.getString("signer."+p.id,"")))throw new IllegalArgumentException("Stored signer mismatch");
                plugins.install(p);plugins.setEnabled(p.id,pluginPrefs.getBoolean("enabled."+p.id,false));
            }catch(Exception e){rejectedPlugins++;}
        }
    }
    private void showPlugins(){
        LinearLayout box=utilityForm("Plugin Manager","Signed API v1 data packages. Utilities receive only text you paste; no network, arbitrary code, captured traffic or credentials. New plugins are disabled until enabled.");
        if(rejectedPlugins+pluginPrefs.errorCount()>0)box.addView(text("Unverified or unreadable stored plugin records detected.",13));
        buttonInto(box,"Import .wsi-plugin",()->{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("*/*");intent.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(intent,IMPORT_PLUGIN);});
        buttonInto(box,"Review bundled JSON Pretty Printer",()->{try(InputStream in=getAssets().open("json-pretty.wsi-plugin")){reviewPlugin(readLimited(in,PluginPackage.MAX_PACKAGE));}catch(Exception e){notice("Sample package unavailable.");}});
        if(plugins.all().isEmpty())box.addView(text("No plugins installed.",15));
        for(PluginPackage p:plugins.all()){
            box.addView(text(p.name+" · "+p.version+"\n"+p.author+"\n"+p.operation+" · "+(plugins.enabled(p.id)?"Enabled":"Disabled"),15));
            buttonInto(box,"Details / permissions",()->dialog().setTitle(p.name).setMessage("ID: "+p.id+"\nVersion: "+p.version+"\nSigner SHA-256: "+p.fingerprint+"\nCapabilities: text.read, text.write\n"+p.readme).setPositiveButton("Close",null).show());
            buttonInto(box,plugins.enabled(p.id)?"Disable "+p.name:"Enable "+p.name,()->{
                boolean next=!plugins.enabled(p.id);if(!pluginPrefs.edit().putBoolean("enabled."+p.id,next).commit()){notice("Could not save state.");return;}plugins.setEnabled(p.id,next);showPlugins();
            });
            if(plugins.enabled(p.id))buttonInto(box,"Open "+p.name,()->showPluginRun(p));
            buttonInto(box,"Uninstall "+p.name,()->dialog().setTitle("Remove "+p.name+"?").setMessage("Removes this data package and its local approval.").setPositiveButton("Remove",(d,w)->{if(pluginPrefs.edit().remove("package."+p.id).remove("signer."+p.id).remove("enabled."+p.id).commit()){plugins.remove(p.id);showPlugins();}else notice("Could not remove package.");}).setNegativeButton("Cancel",null).show());
        }
    }
    private void reviewPlugin(byte[] data){
        try{
            PluginPackage p=PluginPackage.read(data);plugins.checkInstall(p);boolean update=plugins.get(p.id)!=null;
            dialog().setTitle(update?"Review plugin update":"Review plugin installation").setMessage(p.name+" · "+p.version+"\nAuthor: "+p.author+"\nID: "+p.id+"\nOperation: "+p.operation+"\nPermissions: read your pasted text; return text.\nSigner SHA-256:\n"+p.fingerprint+"\n\nSignature integrity verified. Confirm the fingerprint against a trusted developer source; author identity is not independently verified. The package will be disabled.").setPositiveButton(update?"Approve update":"Approve install",(d,w)->{
                try{plugins.checkInstall(p);if(!pluginPrefs.edit().putString("package."+p.id,java.util.Base64.getEncoder().encodeToString(p.bytes())).putString("signer."+p.id,p.fingerprint).putBoolean("enabled."+p.id,false).commit()){notice("Could not save package.");return;}plugins.install(p);showPlugins();}catch(IllegalArgumentException e){notice(e.getMessage());}
            }).setNegativeButton("Cancel",null).show();
        }catch(Exception e){notice("Plugin rejected: "+(e.getMessage()==null?"invalid package":e.getMessage()));}
    }
    private void showPluginRun(PluginPackage p){
        LinearLayout box=utilityForm("Plugin: "+p.name,"Offline operation: "+p.operation+". Input is not saved or transmitted.");EditText input=inputArea(box,"Paste text");input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32768)});TextView result=resultArea(box);
        buttonInto(box,"Run locally",()->{try{result.setText(plugins.run(p.id,input.getText().toString()));}catch(Exception e){result.setText("Input rejected or plugin disabled.");}});
        buttonInto(box,"Clear",()->{input.setText("");result.setText("");});buttonInto(box,"Plugin Manager",this::showPlugins);
    }
    private void showPlanned(String title){setScreen(title);content.addView(text(title+" is scheduled for a later development phase. This module is not implemented yet.",16));buttonInto(content,"Back to workspace",this::showWorkspace);}
    private void showAbout(){setScreen("About");content.addView(text("WSI HackBar · 1.0.0\nMaloy Roy Orko | Web Security Insights\nIndependent implementation.",18));buttonInto(content,"Web Security Insights",()->{showBrowser();address.setText("https://www.websecurityinsights.my.id/");navigate();});}
    private void toggleTheme(){String current=page;dark=!dark;prefs.edit().putBoolean("dark",dark).apply();if(browser.getParent()!=null)((android.view.ViewGroup)browser.getParent()).removeView(browser);destroyEditor();buildShell();switch(current){case "HackBar":showWorkspace();break;case "Practice API Client":showApiClient();break;case "Interceptor":showInterceptor();break;case "Repeater":showRepeater();break;case "Intruder (lab)":showIntruder();break;case "HTTP History":showHistory();break;case "Comparer":showComparer();break;case "Certificate Manager":showCertificates();break;case "Hash tools":showHash();break;case "JWT Analyzer":showJwt();break;case "Query manager":showTemplates();break;case "Cookie inspector":showCookies();break;case "Security lessons":showLessons();break;case "Plugin Manager":showPlugins();break;case "Privacy controls":showPrivacy();break;default:showBrowser();}}
    private JSONArray bookmarks(){try{return new JSONArray(privatePrefs.getString("bookmarks","[]"));}catch(Exception e){return new JSONArray();}}
    private void saveBookmark(){
        String url=browser.getUrl();if(practice||url==null||!validHttps(url)){notice("Open an HTTPS page before bookmarking.");return;}
        url=WorkspacePolicy.bookmarkUrl(url);JSONArray a=bookmarks();for(int i=0;i<a.length();i++)if(url.equals(a.optString(i))){notice("Already saved.");return;}
        if(a.length()>=100){notice("Bookmark list is full.");return;}a.put(url);
        if(privatePrefs.edit().putString("bookmarks",a.toString()).commit())notice("Saved without query or fragment.");else notice("Secure storage unavailable; bookmark not saved.");
    }
    private void showBookmarks(){setScreen("Bookmarks");ScrollView scroll=new ScrollView(this);LinearLayout box=column();JSONArray a=bookmarks();if(a.length()==0)box.addView(text("No saved bookmarks.",16));if(privatePrefs.errorCount()>0)box.addView(text("Some protected records could not be read.",14));for(int i=0;i<a.length();i++){String url=a.optString(i);final int index=i;if(!validHttps(url))continue;buttonInto(box,url,()->{showBrowser();address.setText(url);navigate();});buttonInto(box,"Remove bookmark "+(i+1),()->{JSONArray b=bookmarks();b.remove(index);if(privatePrefs.edit().putString("bookmarks",b.toString()).commit())showBookmarks();else notice("Secure storage unavailable.");});}scroll.addView(box);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));}
    private void migrateStorage(){
        if(prefs.contains("bookmarks")){
            try{JSONArray old=new JSONArray(prefs.getString("bookmarks","[]")),clean=new JSONArray();for(int i=0;i<old.length()&&i<100;i++){String url=old.optString(i);if(validHttps(url))clean.put(WorkspacePolicy.bookmarkUrl(url));}if(privatePrefs.contains("bookmarks")||privatePrefs.edit().putString("bookmarks",clean.toString()).commit())prefs.edit().remove("bookmarks").commit();}catch(Exception e){rejectedPlugins++;}
        }
        SharedPreferences legacy=getSharedPreferences("plugins_v1",MODE_PRIVATE);
        for(Map.Entry<String,?> entry:legacy.getAll().entrySet()){
            if(!entry.getKey().startsWith("package.")||!(entry.getValue() instanceof String))continue;
            try{PluginPackage p=PluginPackage.read(java.util.Base64.getDecoder().decode((String)entry.getValue()));if(!entry.getKey().equals("package."+p.id)||!p.fingerprint.equals(legacy.getString("signer."+p.id,"")))throw new IllegalArgumentException("Invalid old approval");
                if(pluginPrefs.contains("package."+p.id)||pluginPrefs.edit().putString("package."+p.id,(String)entry.getValue()).putString("signer."+p.id,p.fingerprint).putBoolean("enabled."+p.id,false).commit())legacy.edit().remove("package."+p.id).remove("signer."+p.id).remove("enabled."+p.id).commit();
            }catch(Exception e){rejectedPlugins++;}
        }
    }
    private void showPrivacy(){
        LinearLayout box=utilityForm("Privacy controls","Drafts and practice records stay in memory. Bookmarks and plugin approvals use authenticated Android Keystore-backed storage. Exported reports belong to the chosen destination.");
        buttonInto(box,"Clear practice session and drafts",()->dialog().setTitle("Clear local session?").setMessage("Removes drafts, templates, history, last response and held request.").setPositiveButton("Clear",(d,w)->{stopLabRun();lab.reset();drafts.clear();templates.clear();repeaterDraft=null;importedDocument="";reportDraft=null;notice("Session cleared.");showPrivacy();}).setNegativeButton("Cancel",null).show());
        buttonInto(box,"Clear browsing data and bookmarks",()->dialog().setTitle("Clear browsing data?").setMessage("Removes saved bookmarks, browser cache, history and cookies.").setPositiveButton("Clear",(d,w)->{boolean ok=privatePrefs.edit().clear().commit();prefs.edit().remove("bookmarks").commit();browser.stopLoading();browser.clearCache(true);browser.clearHistory();browser.clearFormData();if(browser.getParent()!=null)((android.view.ViewGroup)browser.getParent()).removeView(browser);browser.destroy();browser=new WebView(this);configureBrowser();openPractice();WebStorage.getInstance().deleteAllData();CookieManager.getInstance().removeAllCookies(value->{CookieManager.getInstance().flush();notice(ok?"Browsing data cleared.":"Bookmark storage could not be cleared.");});}).setNegativeButton("Cancel",null).show());
        buttonInto(box,"Remove all plugin packages and approvals",()->dialog().setTitle("Remove plugins?").setMessage("Removes all installed packages and approvals, including unreadable records.").setPositiveButton("Remove",(d,w)->{if(pluginPrefs.edit().clear().commit()){getSharedPreferences("plugins_v1",MODE_PRIVATE).edit().clear().commit();for(PluginPackage p:plugins.all())plugins.remove(p.id);notice("Plugin data cleared.");}else notice("Could not clear plugin storage.");}).setNegativeButton("Cancel",null).show());
        if(privatePrefs.errorCount()+pluginPrefs.errorCount()>0)box.addView(text("Protected storage errors detected; affected records are not used.",14));
    }
    private void find(){EditText f=field("","Search visible page");dialog().setTitle("Find in page").setView(f).setPositiveButton("Find",(d,w)->{browser.findAllAsync(f.getText().toString());}).setNeutralButton("Next",(d,w)->browser.findNext(true)).setNegativeButton("Clear",(d,w)->browser.clearMatches()).show();}
    private void viewSource(){if(!practice){notice("Source inspection is available for local practice or imported HTML documents.");return;}showTextScreen("Page source",localDocument);}
    private void showLinks(){if(!practice){notice("Link inspection is available for local practice or imported HTML documents.");return;}showTextScreen("Document links",WorkspacePolicy.links(localDocument));}
    private void showImported(){setScreen("Imported HTML");ScrollView sc=new ScrollView(this);TextView source=text(importedDocument,13);source.setTextIsSelectable(true);sc.addView(source);content.addView(sc,new LinearLayout.LayoutParams(-1,0,1));buttonInto(content,"View link labels",()->showTextScreen("Imported document links",WorkspacePolicy.links(importedDocument)));buttonInto(content,"Return to browser",this::showBrowser);}
    private void showTextScreen(String title,String value){setScreen(title);ScrollView scroll=new ScrollView(this);TextView t=text(value,13);t.setTextIsSelectable(true);scroll.addView(t);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));buttonInto(content,"Return to browser",this::showBrowser);}
    private void importDocument(){Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("text/*");intent.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(intent,IMPORT_HTML);}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==EXPORT_REPORT){
            final String report=reportDraft;reportDraft=null;
            if(result==RESULT_OK&&data!=null&&data.getData()!=null&&report!=null){final Uri uri=data.getData();fileTask(()->{try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Destination unavailable");out.write(report.getBytes(StandardCharsets.UTF_8));aliveUi(()->notice("Report exported."));}catch(Exception e){aliveUi(()->notice("Report export failed."));}});}return;
        }
        if((request==IMPORT_HTML||request==IMPORT_PLUGIN)&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            final Uri uri=data.getData();fileTask(()->{try(InputStream in=getContentResolver().openInputStream(uri)){
                if(in==null)throw new IOException("File unavailable");byte[] bytes=readLimited(in,request==IMPORT_PLUGIN?PluginPackage.MAX_PACKAGE:MAX_DOC);
                if(request==IMPORT_PLUGIN)aliveUi(()->reviewPlugin(bytes));else{String document=new String(bytes,StandardCharsets.UTF_8);aliveUi(()->{importedDocument=document;showImported();});}
            }catch(Exception e){aliveUi(()->notice("Document import failed or exceeded its size limit."));}});
        }
    }
    private static byte[] readLimited(InputStream in,int max)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(Thread.currentThread().isInterrupted())throw new IOException("Import cancelled");if(out.size()+n>max)throw new IOException("Document too large");out.write(b,0,n);}return out.toByteArray();}
    private String asset(String name){try(InputStream in=getAssets().open(name)){return new String(readLimited(in,MAX_DOC),StandardCharsets.UTF_8);}catch(IOException e){return "";}}
    private void notice(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    @Override public void onBackPressed(){if(!page.equals("Browser"))showBrowser();else if(browser.canGoBack())browser.goBack();else super.onBackPressed();}
    @Override protected void onStop(){stopLabRun();if(browser!=null)browser.onPause();super.onStop();}
    @Override protected void onResume(){super.onResume();if(browser!=null)browser.onResume();}
    @Override protected void onDestroy(){destroyed=true;fileWorker.shutdownNow();drafts.clear();templates.clear();reportDraft=null;importedDocument="";repeaterDraft=null;stopLabRun();destroyPreview();lab.reset();destroyEditor();if(browser!=null){if(browser.getParent()!=null)((android.view.ViewGroup)browser.getParent()).removeView(browser);browser.destroy();}super.onDestroy();}
}
