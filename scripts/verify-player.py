"""Check the player jar and create an unambiguous public filename."""
from pathlib import Path
import hashlib, json, subprocess, sys, zipfile, shutil, xml.etree.ElementTree as ET
target = sys.argv[1]
game, loader = target.split('-')
props = dict(line.split('=', 1) for line in Path('gradle.properties').read_text(encoding='utf8').splitlines() if '=' in line)
version = props['mod_version']
assert props['minecraft_version'] == game
assert loader == ('NeoForge' if 'neoforge_version' in props else 'Fabric' if 'fabric_loader_version' in props else 'Forge')
candidates = [p for p in Path('build/libs').glob('*.jar') if p.name in {f'DGLabCraft-{game}-{version}.jar', f'DGLabCraft-{game}-{version}-{loader}.jar'}]
assert len(candidates) == 1, list(Path('build/libs').glob('*.jar'))
jar = candidates[0]
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    names = z.namelist()
    root = 'com/lumoren/dglabcraft/'
    for cls in ('DGLabCraft', 'feedback/FeedbackEngine', 'feedback/GameSession', 'feedback/Commands', 'network/RelayConnection', 'network/LanConnection', 'network/FeedbackClient', 'gui/ConnectionScreen'):
        assert root + cls + '.class' in names, cls
    assert root + 'network/WebSocketServerManager.class' not in names
    for cls, lib in [('org/java_websocket/client/WebSocketClient.class', 'java-websocket'), ('com/google/zxing/qrcode/QRCodeWriter.class','core-3.')]:
        assert cls in names or any(lib in x.lower() and x.endswith('.jar') for x in names), lib
    assert len([x for x in names if x.startswith('assets/dglabcraft/waveforms/') and x.endswith('.json')]) >= 18
    for lang in ('en_us', 'zh_cn', 'ja_jp', 'fr_fr', 'de_de', 'ru_ru'):
        assert 'connect.dglabcraft.scan_hint' in json.loads(z.read('assets/dglabcraft/lang/'+lang+'.json'))
    if loader == 'Fabric':
        data = json.loads(z.read('fabric.mod.json'))
        assert data['version'] == version and data['id'] == 'dglabcraft'
        assert len(data.get('jars', [])) >= 2
    else:
        meta = next(x for x in ('META-INF/mods.toml','META-INF/neoforge.mods.toml','mcmod.info') if x in names)
        data = z.read(meta).decode()
        assert version in data or ('$'+'{file.jarVersion}' in data and version in z.read('META-INF/MANIFEST.MF').decode()), data[:200]
if loader == 'Forge':
    # Older FML looks up this exact entry point in the distributed (remapped) JAR.
    entry = 'com.lumoren.dglabcraft.DGLabCraft'
    api = subprocess.check_output(['javap', '-public', '-classpath', str(jar), entry], text=True)
    assert f'public {entry}();' in {line.strip() for line in api.splitlines()}, target
results = [ET.parse(x).getroot() for x in Path('build/test-results').rglob('TEST-*.xml')]
tests = sum(int(x.attrib['tests']) - int(x.attrib['skipped']) for x in results)
assert tests > 35 and all(not int(x.attrib['skipped']) and not int(x.attrib['failures']) and not int(x.attrib['errors']) for x in results), tests
out = Path('distribution')
out.mkdir(exist_ok=True)
dest = out / f'DGLabCraft-{game}-{version}-{loader}.jar'
shutil.copyfile(jar, dest)
sha = hashlib.sha256(dest.read_bytes()).hexdigest()
(out / (target+'.json')).write_text(json.dumps(dict(target=target, tests=tests, file=dest.name, sha256=sha, commit=sys.argv[2]), indent=2))
print(target, tests, sha, dest)
