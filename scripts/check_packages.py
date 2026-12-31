"""Verify the seven 6.2.x packages against the actual Axiom JARs in a directory."""
import io
import json
from pathlib import Path
import sys
import zipfile

root = Path(__file__).resolve().parents[1]
version = json.loads((root / "src/main/resources/fabric.mod.json").read_text(encoding="utf8"))["version"]
for ax, targets in (("6.2.0", ("26.1", "26.2", "26.3")), ("6.2.1", ("26.1", "26.2", "26.3", "26.4"))):
    for mc in targets:
        with zipfile.ZipFile(Path(sys.argv[1]) / f"Axiom-{ax}-for-MC{mc}.jar") as original:
            assert json.loads(original.read("fabric.mod.json"))["version"] == ax
            with zipfile.ZipFile(io.BytesIO(original.read("META-INF/jars/axiomclientapi-unobf.jar"))) as embedded:
                api = json.loads(embedded.read("fabric.mod.json"))
        file = root / "dist" / f"Cloth-Tools-for-Axiom-{version}-Axiom{ax}-MC{mc}.jar"
        with zipfile.ZipFile(file) as jar:
            assert jar.testzip() is None
            mod = json.loads(jar.read("fabric.mod.json"))
            deps = mod["depends"]
            assert mod["version"] == version and mod["environment"] == "client"
            assert deps["minecraft"] == mc and deps["axiom"] == ax
            assert deps[api["id"]] == api["version"]
            assert mod["icon"] in jar.namelist()
            for cls in mod["entrypoints"]["client"]:
                assert cls.replace(".", "/") + ".class" in jar.namelist()
            for name in jar.namelist():
                assert not name.endswith(".jar")
                if name.endswith(".class"):
                    assert name.startswith("dev/clothaxiom/") and "Test" not in name
            platform = jar.read("dev/clothaxiom/Platform.class")
            assert (b"GLFW" in platform) == (mc in ("26.1", "26.2"))
            assert (b"SDLMouse" in platform) == (mc in ("26.3", "26.4"))
        print("PASS", file.name, api["version"])
