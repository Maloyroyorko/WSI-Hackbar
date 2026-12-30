"""Validate the resolved release classpath and emit a machine-readable inventory."""
import json
import pathlib
import re
import subprocess
import sys
root = pathlib.Path(__file__).resolve().parents[1]
dest = root / "dist"
dest.mkdir(exist_ok=True)
report = subprocess.check_output(["gradle", "--no-daemon", ":app:dependencies", "--configuration", "releaseRuntimeClasspath"], cwd=root, text=True)
(dest / "runtime-dependencies.txt").write_text(report)
if "No dependencies" not in report:
    raise SystemExit("Runtime classpath changed; review actual dependencies before release.")
inputs = [
    {"name":"Android Gradle Plugin","version":"8.7.3","scope":"build"},
    {"name":"Gradle","version":"8.9","scope":"build"},
    {"name":"Android SDK","version":"35","scope":"platform"},
    {"name":"Android Build Tools","version":"35.0.0","scope":"build"},
    {"name":"JDK","version":"17","scope":"build"},
    {"name":"androidx.test:runner","version":"1.6.2","scope":"instrumentation"},
    {"name":"androidx.test:core","version":"1.6.1","scope":"instrumentation"},
    {"name":"androidx.test.ext:junit","version":"1.2.1","scope":"instrumentation"}
]
inventory={"schema":"wsi-dependency-inventory-v1","application":"WSI HackBar","version":"1.0.0","releaseRuntimeDependencies":[],"buildAndTestInputs":inputs,"limitations":"Direct declared tools and test libraries only; not a complete transitive build-tool SBOM or vulnerability scan."}
(dest/"dependency-inventory.json").write_text(json.dumps(inventory,indent=2)+"\n")
print("Release runtime classpath has no third-party dependencies.")
