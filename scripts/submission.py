from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
root=Path(__file__).resolve().parents[1]
archive=root/'GroupX_TopicY_DB.zip'
files=['README.md','DEFENSE.md','AGENTS.md','PROGRESS.md','HANDOFF.md','ISSUES.md',
       'DEVELOPMENT_PLAN.md','pom.xml','mvnw','mvnw.cmd','config.example','run.sh','run.cmd',
       '.mvn/wrapper/maven-wrapper.properties']
for directory in ('src','docs','scripts','sql'):
    for path in (root/directory).rglob('*'):
        if path.is_file() and path.suffix in {'.java','.sql','.css','.svg','.ttf','.txt','.png','.md','.pdf','.dot','.tex','.sh','.cmd','.ps1','.py'}:
            files.append(path.relative_to(root).as_posix())
with ZipFile(archive,'w',ZIP_DEFLATED) as zipped:
    for file in sorted(files):
        zipped.write(root/file,file)
with ZipFile(archive) as zipped:
    assert zipped.testzip() is None
    assert all(not name.startswith(('target/','build/')) for name in zipped.namelist())
    print(len(zipped.namelist()),'entries',archive.stat().st_size,'bytes')
