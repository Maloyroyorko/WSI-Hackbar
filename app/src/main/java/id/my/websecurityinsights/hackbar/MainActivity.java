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
    private static final int IMPORT_HTML = 7;
    private static final int MAX_DOC = 512 * 1024;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("workspace", MODE_PRIVATE);
        dark = prefs.getBoolean("dark", false);
        if (saved != null) {
            dark = saved.getBoolean("dark", dark);
            practice = saved.getBoolean("practice", true);
            selectedCategory = Math.max(0, Math.min(categories.length - 1, saved.getInt("category")));
            for (String name : categories) drafts.put(name, saved.getString("draft_" + name, ""));
        }
        localDocument = asset("practice.html");
        buildShell();
        browser = new WebView(this);
        configureBrowser();
        if (saved != null && !practice && validHttps(saved.getString("lastUrl", ""))) { browser.loadUrl(saved.getString("lastUrl")); } else openPractice();
        showBrowser();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("dark", dark);
        out.putBoolean("practice", practice);
        out.putInt("category", selectedCategory);
        for (String name : categories) out.putString("draft_" + name, drafts.getOrDefault(name, ""));
        if (browser != null && !practice) out.putString("lastUrl", browser.getUrl());
    }
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private int bg() { return dark ? Color.rgb(17,17,17) : Color.WHITE; }
    private int fg() { return dark ? Color.WHITE : Color.rgb(17,17,17); }
    private int surface() { return dark ? Color.rgb(39,39,39) : Color.rgb(238,238,238); }
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private TextView text(String value, int size) { TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(fg()); t.setPadding(dp(8),dp(6),dp(8),dp(6)); return t; }
    private Button button(String title, Runnable run) { Button b = new Button(this); b.setText(title); b.setAllCaps(false); b.setTextColor(fg()); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(surface())); b.setMinHeight(dp(48)); b.setOnClickListener(v -> run.run()); return b; }
    private void buttonInto(LinearLayout l,String s,Runnable r) { l.addView(button(s,r)); }
    private EditText field(String value, String hint) { EditText e = new EditText(this); e.setTextColor(fg()); e.setHintTextColor(dark ? Color.LTGRAY : Color.DKGRAY); e.setHint(hint); e.setText(value); e.setTextSize(14); return e; }
    private void buildShell() {
        root = column(); root.setBackgroundColor(bg());
        root.setOnApplyWindowInsetsListener((v,insets) -> { v.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom()); return insets.consumeSystemWindowInsets(); });
        getWindow().setStatusBarColor(bg()); getWindow().setNavigationBarColor(bg());
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout bar = row();
        ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.wsi_logo); logo.setContentDescription("Web Security Insights logo"); bar.addView(logo,new LinearLayout.LayoutParams(dp(44),dp(44)));
        screenTitle = text("WSI HackBar",20); screenTitle.setTypeface(null,android.graphics.Typeface.BOLD);
        bar.addView(screenTitle,new LinearLayout.LayoutParams(0,dp(50),1));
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
    private void configureBrowser() {
        WebSettings s=browser.getSettings(); s.setJavaScriptEnabled(false); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setDomStorageEnabled(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportMultipleWindows(false); s.setGeolocationEnabled(false);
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
        editorWeb=new WebView(this);WebSettings s=editorWeb.getSettings();s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setDomStorageEnabled(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        editorWeb.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}});
        editorPanel.addView(editorWeb,new LinearLayout.LayoutParams(-1,0,1));
        editorWeb.loadDataWithBaseURL(null,asset("editor.html").replace("{{THEME}}",dark?"dark":"").replace("{{SCRIPT}}",asset("editor.js")),"text/html","UTF-8",null);
    }
    private void menu(){
        String[] list={"Browser","HackBar","Bookmarks","Import HTML for inspection","Practice API Client","Interceptor","Repeater","Intruder (lab)","HTTP History","Certificate Manager","Plugin Manager","Theme","About"};
        new AlertDialog.Builder(this).setTitle("WSI HackBar tools").setItems(list,(d,i)->{
            switch(i){case 0:showBrowser();break;case 1:showWorkspace();break;case 2:showBookmarks();break;case 3:importDocument();break;case 4:showApiClient();break;case 5:showInterceptor();break;case 6:showRepeater();break;case 7:showIntruder();break;case 11:toggleTheme();break;case 12:showAbout();break;default:showPlanned(list[i]);}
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
    private void showRepeater(){
        LinearLayout box=labForm("Repeater");
        if(repeaterDraft==null)repeaterDraft=new PracticeService.Request(PracticeService.Exercise.REST_PROFILE,"Demo user");
        Spinner exercise=exercisePicker(box,repeaterDraft.exercise);
        EditText name=nameField(box,repeaterDraft.displayName);
        TextView result=text(lab.lastResponse()==null?"No response yet.":lab.lastResponse().raw(),14);result.setTextIsSelectable(true);box.addView(result);
        buttonInto(box,"Send once",()->{try{repeaterDraft=new PracticeService.Request((PracticeService.Exercise)exercise.getSelectedItem(),name.getText().toString());result.setText(lab.repeat(repeaterDraft).raw());}catch(IllegalArgumentException e){notice(e.getMessage());}});
        buttonInto(box,"Open rendered response",this::showResponsePreview);
        buttonInto(box,"Clear local session",()->{lab.reset();repeaterDraft=null;showRepeater();});
    }
    private void showResponsePreview(){
        PracticeService.Response response=lab.lastResponse();
        if(response==null){notice("Submit a practice request first.");return;}
        setScreen("Response preview");
        content.addView(text("Local snapshot · no public URL or script execution",12));
        responsePreview=new WebView(this);
        WebSettings s=responsePreview.getSettings();s.setJavaScriptEnabled(false);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setDomStorageEnabled(false);
        responsePreview.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}});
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
    private void showPlanned(String title){setScreen(title);content.addView(text(title+" is scheduled for a later development phase. This module is not implemented yet.",16));buttonInto(content,"Back to workspace",this::showWorkspace);}
    private void showAbout(){setScreen("About");content.addView(text("WSI HackBar · 0.2.0 Phase 2\nMaloy Roy Orko | Web Security Insights\nIndependent implementation.",18));buttonInto(content,"Web Security Insights",()->{showBrowser();address.setText("https://www.websecurityinsights.my.id/");navigate();});}
    private void toggleTheme(){String current=page;dark=!dark;prefs.edit().putBoolean("dark",dark).apply();if(browser.getParent()!=null)((android.view.ViewGroup)browser.getParent()).removeView(browser);destroyEditor();buildShell();switch(current){case "HackBar":showWorkspace();break;case "Practice API Client":showApiClient();break;case "Interceptor":showInterceptor();break;case "Repeater":showRepeater();break;case "Intruder (lab)":showIntruder();break;default:showBrowser();}}
    private JSONArray bookmarks(){try{return new JSONArray(prefs.getString("bookmarks","[]"));}catch(Exception e){return new JSONArray();}}
    private void saveBookmark(){String url=browser.getUrl();if(practice||url==null||!validHttps(url)){notice("Open an HTTPS page before bookmarking.");return;}JSONArray a=bookmarks();for(int i=0;i<a.length();i++)if(url.equals(a.optString(i))){notice("Already saved.");return;}if(a.length()>=100){notice("Bookmark list is full.");return;}a.put(url);prefs.edit().putString("bookmarks",a.toString()).apply();notice("Bookmark saved.");}
    private void showBookmarks(){setScreen("Bookmarks");ScrollView scroll=new ScrollView(this);LinearLayout box=column();JSONArray a=bookmarks();if(a.length()==0)box.addView(text("No saved bookmarks.",16));for(int i=0;i<a.length();i++){String url=a.optString(i);final int index=i;if(!validHttps(url))continue;buttonInto(box,url,()->{showBrowser();address.setText(url);navigate();});buttonInto(box,"Remove bookmark "+(i+1),()->{JSONArray b=bookmarks();b.remove(index);prefs.edit().putString("bookmarks",b.toString()).apply();showBookmarks();});}scroll.addView(box);content.addView(scroll);}
    private void find(){EditText f=field("","Search visible page");new AlertDialog.Builder(this).setTitle("Find in page").setView(f).setPositiveButton("Find",(d,w)->{browser.findAllAsync(f.getText().toString());}).setNeutralButton("Next",(d,w)->browser.findNext(true)).setNegativeButton("Clear",(d,w)->browser.clearMatches()).show();}
    private void viewSource(){if(!practice){notice("Source inspection is available for local practice or imported HTML documents.");return;}showTextScreen("Page source",localDocument);}
    private void showLinks(){if(!practice){notice("Link inspection is available for local practice or imported HTML documents.");return;}showTextScreen("Document links",WorkspacePolicy.links(localDocument));}
    private void showImported(){setScreen("Imported HTML");ScrollView sc=new ScrollView(this);TextView source=text(importedDocument,13);source.setTextIsSelectable(true);sc.addView(source);content.addView(sc,new LinearLayout.LayoutParams(-1,0,1));buttonInto(content,"View link labels",()->showTextScreen("Imported document links",WorkspacePolicy.links(importedDocument)));buttonInto(content,"Return to browser",this::showBrowser);}
    private void showTextScreen(String title,String value){setScreen(title);ScrollView scroll=new ScrollView(this);TextView t=text(value,13);t.setTextIsSelectable(true);scroll.addView(t);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));buttonInto(content,"Return to browser",this::showBrowser);}
    private void importDocument(){Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("text/*");intent.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(intent,IMPORT_HTML);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==IMPORT_HTML&&result==RESULT_OK&&data!=null&&data.getData()!=null){try(InputStream in=getContentResolver().openInputStream(data.getData())){if(in==null)throw new IOException("File unavailable");byte[] bytes=readLimited(in,MAX_DOC);importedDocument=new String(bytes,StandardCharsets.UTF_8);showImported();}catch(IOException e){notice("Cannot import document: "+e.getMessage());}}}
    private static byte[] readLimited(InputStream in,int max)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("Document too large");out.write(b,0,n);}return out.toByteArray();}
    private String asset(String name){try(InputStream in=getAssets().open(name)){return new String(readLimited(in,MAX_DOC),StandardCharsets.UTF_8);}catch(IOException e){return "";}}
    private void notice(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    @Override public void onBackPressed(){if(!page.equals("Browser"))showBrowser();else if(browser.canGoBack())browser.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){stopLabRun();destroyPreview();lab.reset();destroyEditor();if(browser!=null){if(browser.getParent()!=null)((android.view.ViewGroup)browser.getParent()).removeView(browser);browser.destroy();}super.onDestroy();}
}
