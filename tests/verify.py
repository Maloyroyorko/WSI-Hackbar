from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
base=root/'app/src/main'
manifest=ET.parse(base/'AndroidManifest.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
assert {x.attrib[ns+'name'] for x in manifest.findall('uses-permission')}=={'android.permission.INTERNET'}
app=manifest.find('application')
assert app.attrib[ns+'allowBackup']=='false'
assert app.attrib[ns+'usesCleartextTraffic']=='false'
ET.parse(base/'res/values/styles.xml')
source=(base/'java/id/my/websecurityinsights/hackbar/MainActivity.java').read_text()
for value in ['setJavaScriptEnabled(false)','setAllowFileAccess(false)','setAllowContentAccess(false)','setBlockNetworkLoads(true)','MIXED_CONTENT_NEVER_ALLOW','Import HTML for inspection','setAcceptThirdPartyCookies(browser,false)','setScreen(title)']:
    assert value in source, value
assert 'addJavascriptInterface' not in source
assert 'onReceivedSslError' not in source
assert 'connect-src \'none\'' in (base/'assets/editor.html').read_text()
assert (base/'res/drawable-nodpi/wsi_logo.webp').stat().st_size>0
print('Manifest, critical browser settings, isolated editor and logo checks passed.')

assert "FLAG_SECURE" in source
assert "setAllowUniversalAccessFromFileURLs(false)" in source
assert "setSaveFromParentEnabled(false)" in source
assert 'out.putString("draft_' not in source
assert 'out.putString("lastUrl"' not in source
assert "setSafeBrowsingEnabled(true)" in source
assert "fileWorker.shutdownNow()" in source
print("Phase 5 privacy and WebView hardening checks passed.")
