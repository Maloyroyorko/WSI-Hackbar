# Phase 2 — M05–M10

| Milestone | Source implementation | Verification |
|---|---|---|
| M05 | Practice API client with typed REST, SOAP-style and GraphQL-style request templates | JVM fixture tests; Android UI pending |
| M06 | In-process HTTP-style practice service; no socket listener | JVM fixture and validation tests |
| M07 | Session-controlled single held request, saved edit, forward/drop, copy to Repeater | JVM queue tests; UI pending |
| M08 | Manual repetition of editable practice requests | JVM response tests; UI pending |
| M09 | Escaped response snapshot in separate, network-disabled WebView | JVM escaping test; device rendering pending |
| M10 | Six fixed safe validation cases, local response size/status/timing, stop | Fixture and case-count tests; device cancellation pending |

These modules are genuine local practice logic. They are not a network proxy or protocol implementation; they cannot intercept third-party traffic, send to external targets, or accept arbitrary payload lists. Local response timing measures in-process handling, not network latency.
