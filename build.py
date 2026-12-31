"""Compile the client addon directly against Minecraft 26.3's unobfuscated Java API."""
import argparse, hashlib, json, os, pathlib, shutil, subprocess, urllib.request, zipfile
from concurrent.futures import ThreadPoolExecutor

ROOT=pathlib.Path(__file__).resolve().parent
parser=argparse.ArgumentParser()
parser.add_argument("--axiom", required=True, type=pathlib.Path)
parser.add_argument("--jdk", type=pathlib.Path, default=os.getenv("JAVA_HOME"))
args=parser.parse_args()
axiom=args.axiom.resolve()
if not axiom.is_file(): raise SystemExit("Axiom JAR not found")
jdk=pathlib.Path(args.jdk)/"bin" if args.jdk else None
def java_tool(name):
    if jdk:
        return str(jdk/(name+(".exe" if os.name=="nt" else "")))
    found=shutil.which(name)
    if not found: raise SystemExit("Install JDK 25 and set JAVA_HOME.")
    return found
javac,java,jar=map(java_tool,["javac","java","jar"])
deps=ROOT/".build"/"deps"
deps.mkdir(parents=True,exist_ok=True)
def get(url):
    with urllib.request.urlopen(url, timeout=120) as r: return r.read()
def download(url,name,sha=None):
    p=deps/name
    if not p.exists() or (sha and hashlib.sha1(p.read_bytes()).hexdigest()!=sha):
        data=get(url)
        if sha and hashlib.sha1(data).hexdigest()!=sha: raise ValueError("checksum mismatch: "+name)
        p.write_bytes(data)
    return p
manifest=json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
entry=next(v for v in manifest["versions"] if v["id"]=="26.3")
version_bytes=get(entry["url"])
if hashlib.sha1(version_bytes).hexdigest()!=entry["sha1"]: raise ValueError("version metadata checksum")
version=json.loads(version_bytes)
client=version["downloads"]["client"]
items=[(client["url"],"client.jar",client["sha1"])]
for library in version["libraries"]:
    a=library.get("downloads",{}).get("artifact")
    if a and "natives" not in library["name"]:
        items.append((a["url"],a["path"].split("/")[-1],a["sha1"]))
with ThreadPoolExecutor(max_workers=8) as pool: list(pool.map(lambda x:download(*x),items))
download("https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar","fabric-loader.jar")
download("https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-block-getter-api-v2/2.0.12+ac417a8a5d/fabric-block-getter-api-v2-2.0.12+ac417a8a5d.jar","fabric-block-getter.jar","0a4168e61d919d82533d796226eeecf3b1150dbe")
# Loader publishes its Mixin dependencies and embeds MixinExtras.
with zipfile.ZipFile(deps/"fabric-loader.jar") as loader:
    installer=json.loads(loader.read("fabric-installer.json"))
    for lib in installer["libraries"]["common"]:
        group,artifact,ver=lib["name"].split(":")
        filename=f"{artifact}-{ver}.jar"
        download(lib["url"]+group.replace(".","/")+f"/{artifact}/{ver}/{filename}",filename,lib["sha1"])
    for name in loader.namelist():
        if name.startswith("META-INF/jars/mixinextras-fabric-") and name.endswith(".jar"):
            (deps/pathlib.Path(name).name).write_bytes(loader.read(name))

with zipfile.ZipFile(axiom) as z:
    meta=json.loads(z.read("fabric.mod.json"))
    if meta["id"]!="axiom" or meta["version"]!="6.1.5": raise SystemExit("Expected Axiom 6.1.5.")
    (deps/"axiomclientapi.jar").write_bytes(z.read("META-INF/jars/axiomclientapi-unobf.jar"))
with zipfile.ZipFile(deps/"axiomclientapi.jar") as z:
    if json.loads(z.read("fabric.mod.json"))["version"]!="1.0.91": raise SystemExit("Unexpected Axiom API version.")
classes=ROOT/".build"/"classes"; tests=ROOT/".build"/"tests"
for p in (classes,tests):
    if p.exists(): shutil.rmtree(p)
    p.mkdir(parents=True)
def run(*cmd): subprocess.run([str(c) for c in cmd],check=True)
cp=os.pathsep.join([str(deps/"*"),str(axiom)])
run(javac,"-proc:none","--release","25","-encoding","UTF-8","-cp",cp,"-d",classes,*sorted((ROOT/"src/main/java").rglob("*.java")))
run(javac,"-proc:none","--release","25","-cp",os.pathsep.join([str(classes),cp]),"-d",tests,*sorted((ROOT/"src/test/java").rglob("*.java")))
for test in ("WindTest","AirPointTest","SculptTest","PlacementUndoTest","SmoothBlocksTest","ClothTest","MultiAnchorTest","PointerRegressionTest","LoftTest","FreeFallTest","GizmoTest","PlaneGizmoTest","LeftMouseTest","ToolbarIconTest","NativeIconFontSmokeTest","ReselectControlTest","NativeClickTest","NativeGizmoListTest","LargeDistanceTest","CurveLinesTest"):
    run(java,"--enable-native-access=ALL-UNNAMED","-Xmx700m","-cp",os.pathsep.join([str(classes),str(tests),str(ROOT/"src/main/resources"),cp]),"dev.clothaxiom."+test)
dist=ROOT/"dist";dist.mkdir(exist_ok=True)
artifact=dist/"Cloth-Tools-for-Axiom-0.7.6-MC26.3.jar"
run(jar,"--create","--file",artifact,"-C",classes,".","-C",ROOT/"src/main/resources",".")
print("Built",artifact)
