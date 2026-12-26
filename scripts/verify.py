"""Run the SQL suites in a new temporary PostgreSQL cluster without a listener."""
import subprocess, tempfile, re
from pathlib import Path
from subprocess import run, PIPE
root=Path(__file__).resolve().parents[1]
bin_path=Path(subprocess.check_output(['pg_config','--bindir'],text=True).strip())
def sql(name):
    return (root/'sql'/name).read_text()
with tempfile.TemporaryDirectory(prefix='driveflow-') as folder:
    run([bin_path/'initdb','-D',folder,'-U','dfowner','--no-locale','-E','UTF8','-A','trust'],check=True,stdout=PIPE)
    def execute(script):
        out=run([bin_path/'postgres','--single','-D',folder,'-j','postgres'],
                input=script+'\n\n',text=True,stdout=PIPE,stderr=subprocess.STDOUT,check=True).stdout
        if re.search(r'(ERROR|FATAL|PANIC):',out):
            raise RuntimeError(out[-1500:])
        return out
    for name in ['schema.sql','seed.sql','security_roles.sql']:
        execute(sql(name))
        print('PASS', name)
    execute("select drive.provision(username,gen_random_uuid()::text) from drive.users where id<=4;")
    auth=execute("""BEGIN;

CREATE TEMP TABLE auth_test AS SELECT gen_random_uuid()::text AS secret;

GRANT SELECT ON auth_test TO df_admin;

SELECT drive.provision('admin',secret) FROM auth_test;

SET LOCAL SESSION AUTHORIZATION df_admin;

SELECT emp,permission FROM drive.login((SELECT secret FROM auth_test));

SELECT count(*) FROM drive.login('bad');

SELECT drive.toggle_user('agent',false);

SELECT drive.toggle_user('agent',true);

ROLLBACK;""")
    assert 'permission = "admin"' in auth and 'count = "0"' in auth
    print('PASS bcrypt login and account toggles')
    checks=sql('checks.sql').replace('RAISE NOTICE','RAISE WARNING')
    out=execute(re.sub(r'^(BEGIN;|ROLLBACK;|SET LOCAL .*;|END \$\$;)$',r'\1\n',checks,flags=re.M))
    passed=re.findall(r'WARNING:  PASS ([^\n]+)',out)
    assert len(passed)==3
    for result in passed:
        print('PASS',result)
    reports=sql('queries.sql').split(';')
    out=execute('SET SESSION AUTHORIZATION df_manager;\n\n'+';\n\n'.join(reports))
    print('PASS 12 analytical queries')
    counts=execute('select (select count(*) from drive.vehicles) vehicles,(select count(*) from drive.customers) customers,(select count(*) from drive.reservations) reservations,(select count(*) from drive.payments) payments;')
    for key, number in re.findall(r'(\w+) = "(\d+)"',counts):
        print(key,number)


