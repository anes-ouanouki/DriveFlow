from pathlib import Path
import shutil, zipfile, re
folder = Path('target')
lib = folder/'lib'
stage = folder/'bundle'
stage.mkdir(exist_ok=True)
(stage/'lib').mkdir(exist_ok=True)
names = []
for path in sorted(lib.glob('*.jar')):
    if path.stat().st_size < 1000:
        continue
    name = re.split(r'-\d',path.name)[0]
    name += '.jar'
    shutil.copyfile(path, stage/'lib'/name)
    names.append('lib/'+name)
assert len([n for n in names if 'javafx' in n]) == 3
manifest = 'Manifest-Version: 1.0\r\nMain-Class: flow.Main\r\nClass-Path: '+ ' '.join(names)+'\r\n\r\n'
manifest = manifest.replace(' lib/javafx-', '\r\n  lib/javafx-').replace(' lib/postgresql','\r\n  lib/postgresql')
with zipfile.ZipFile(stage/'DriveFlow.jar','w',zipfile.ZIP_DEFLATED) as jar:
    jar.writestr('META-INF/MANIFEST.MF',manifest)
    for path in (folder/'classes').rglob('*'):
        if path.is_file():
            jar.write(path,path.relative_to(folder/'classes'))



