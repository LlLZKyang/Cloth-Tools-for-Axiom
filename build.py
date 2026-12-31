"""Compile the client addon directly against Minecraft's unobfuscated Java API."""
import argparse, hashlib, json, os, pathlib, shutil, subprocess, urllib.request, zipfile
from concurrent.futures import ThreadPoolExecutor

ROOT=pathlib.Path(__file__).resolve().parent
parser=argparse.ArgumentParser()
parser.add_argument("--axiom", required=True, type=pathlib.Path)
parser.add_argument("--jdk", type=pathlib.Path, default=os.getenv("JAVA_HOME"))
matrix={
    "6.2.0":{"26.1":"1.0.38","26.2":"1.0.61","26.3":"1.0.87"},
    "6.2.1":{"26.1":"1.0.12","26.2":"1.0.87","26.3":"1.0.61","26.4":"1.0.36"}
}
parser.add_argument("--mc",choices=matrix["6.2.1"],default="26.3")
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
mc=args.mc
with zipfile.ZipFile(axiom) as z:
    meta=json.loads(z.read("fabric.mod.json"))
ax=meta["version"]
apis=matrix.get(ax,{})
if meta["id"]!="axiom" or mc not in apis:
    raise SystemExit(f"Unsupported Axiom {ax} for MC {mc}")
work=ROOT/".build"/mc/ax
deps=work/"deps"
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
entry=next(v for v in manifest["versions"] if v["id"]==mc)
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
getter,checksum={
    "26.1":("2.0.6+ec56b60147","75230cbf4939318545d85a4c03d6a26684c9c170"),
    "26.2":("2.0.8+ec56b6019e","c2e84b3d8836c99bc11d3de2a20987042519f0e7"),
    "26.4":("2.0.15+42ae23a172","fda4358f7988774695a7eb79612b6085440d2de6"),
    "26.3":("2.0.12+ac417a8a5d","0a4168e61d919d82533d796226eeecf3b1150dbe")
}[mc]
download(f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-block-getter-api-v2/{getter}/fabric-block-getter-api-v2-{getter}.jar","fabric-block-getter.jar",checksum)
compat=ROOT/"src/compat"/("26.3" if mc=="26.4" else mc)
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
    (deps/"axiomclientapi.jar").write_bytes(z.read("META-INF/jars/axiomclientapi-unobf.jar"))
with zipfile.ZipFile(deps/"axiomclientapi.jar") as z:
    if json.loads(z.read("fabric.mod.json"))["version"]!=apis[mc]: raise SystemExit("Unexpected Axiom API version.")
classes=work/"classes"; tests=work/"tests"
for p in (classes,tests):
    if p.exists(): shutil.rmtree(p)
    p.mkdir(parents=True)
def run(*cmd): subprocess.run([str(c) for c in cmd],check=True)
cp=os.pathsep.join([str(deps/"*"),str(axiom)])
run(javac,"-proc:none","--release","25","-encoding","UTF-8","-cp",cp,"-d",classes,compat/"Platform.java",*sorted((ROOT/"src/main/java").rglob("*.java")))
run(javac,"-proc:none","--release","25","-cp",os.pathsep.join([str(classes),cp]),"-d",tests,compat/"MaterialTest.java",*sorted((ROOT/"src/test/java").rglob("*.java")))
resources=work/"resources"
if resources.exists(): shutil.rmtree(resources)
shutil.copytree(ROOT/"src/main/resources",resources)
metadata=resources/"fabric.mod.json"
mod=json.loads(metadata.read_text(encoding="utf8"))
mod["depends"]["minecraft"]=mc
mod["depends"]["axiom"]=ax
mod["depends"]["com_moulberry_axiomclientapi-unobf"]=apis[mc]
metadata.write_text(json.dumps(mod,ensure_ascii=False,indent=2),encoding="utf8")
for test in ("WindTest","AirPointTest","SculptTest","PlacementUndoTest","SmoothBlocksTest","ClothTest","MultiAnchorTest","PointerRegressionTest","LoftTest","FreeFallTest","GizmoTest","PlaneGizmoTest","LeftMouseTest","ToolbarIconTest","NativeIconFontSmokeTest","ReselectControlTest","NativeClickTest","NativeGizmoListTest","LargeDistanceTest","CurveLinesTest"):
    run(java,"--enable-native-access=ALL-UNNAMED","-Xmx700m","-cp",os.pathsep.join([str(classes),str(tests),str(resources),cp]),"dev.clothaxiom."+test)
dist=ROOT/"dist";dist.mkdir(exist_ok=True)
artifact=dist/f"Cloth-Tools-for-Axiom-{mod['version']}-Axiom{ax}-MC{mc}.jar"
run(jar,"--create","--file",artifact,"-C",classes,".","-C",resources,".")
print("Built",artifact)
