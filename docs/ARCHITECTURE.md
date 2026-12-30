# Phase 1 architecture

```text
Native Activity / original monochrome UI
  ├─ HTTPS browsing WebView (JavaScript OFF, no bridge)
  ├─ Native local document inspection (plain text)
  ├─ Draft workspace (memory; no HTTP engine)
  └─ Separate offline editor WebView (JS ON, network OFF, no bridge)
       └─ Bundled transformation functions
SharedPreferences: theme and bounded bookmark list
```

Android platform views are used instead of Compose to minimize Phase 1 dependencies. Java interoperates with Kotlin; later modules can migrate to Kotlin without replacing the editor or browser surface.

External browser traffic uses normal Android TLS validation. Import uses the operating system document picker, with a 512 KiB read limit. Imported content is never executed. Clipboard and file exports, request engine, capture history, interception, lab input testing and plugin execution are future milestones. No third-party APK/source code is embedded.

The Phase 1 draft UI is a local editor. It cannot submit its edited requests. Remote source inspection and link enumeration are intentionally not implemented; local document labels are extracted offline.

## Phase 2 practice boundary

The practice service accepts only strongly typed, built-in exercise identifiers and a printable synthetic display name. It contains no networking, arbitrary URL field, external protocol transport or executable input. REST/SOAP/GraphQL are educational request/response representations. The in-memory session can hold one request, edit its display name, forward/drop it, or manually repeat a fixture. The renderer escapes response text and disables scripts and network access. The Intruder lab runs six immutable benign validation cases; no imported payloads or external destination.
