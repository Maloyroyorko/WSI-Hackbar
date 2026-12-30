# Privacy

WSI HackBar has no mandatory account, telemetry service or remote backend. The integrated browser connects to user-selected HTTPS websites, whose own policies apply. Remote JavaScript is disabled. The practice request service, crypto/encoding utilities and declarative plugins operate locally.

Bookmarks have queries/fragments removed; bookmark and plugin approval/package records use authenticated Android Keystore-backed encryption. Theme is a plain non-sensitive setting. Browser cookies/cache are managed by WebView. Live addresses and drafts are not persisted in saved activity state. History contains bounded local practice metadata and no request bodies or credentials. Reports are exported only through a user-selected document destination. Data exported outside the app is not governed by its local storage controls.

Privacy controls can clear practice state, browsing data and plugin packages. App-private storage is not protection against a compromised device, privileged access or an external keyboard. Do not use production credentials in the practice workspace.
