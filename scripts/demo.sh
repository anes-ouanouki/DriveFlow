#!/usr/bin/env bash
# DriveFlow Linux demo. Run as your desktop user. --check verifies setup without a display.
set -Eeuo pipefail
umask 077

fail() {
    printf 'DriveFlow: %s\n' "$*" >&2
    if [[ ! -t 2 && -n ${DISPLAY:-} ]] && command -v zenity >/dev/null; then
        zenity --error --title=DriveFlow --text="$*" || :
    fi
    trap - ERR
    exit 1
}
[[ $(id -u) != 0 ]] || fail "Open DriveFlow as your regular desktop user."
[[ $(uname -m) == x86_64 ]] || fail "This launcher requires Linux x86-64."
[[ ${1:-} == "" || ${1:-} == --check ]] || fail "Use the launcher without arguments or with --check."
for command in flock base64 tar sha256sum od; do
    command -v "$command" >/dev/null || fail "Missing system tool: $command"
done
if command -v pg_config >/dev/null; then
    pg=$(pg_config --bindir)
else
    pg=$(dirname "$(find /usr/lib/postgresql -name initdb -type f 2>/dev/null | sort -V | tail -1)")
fi
[[ -x $pg/initdb && -x $pg/postgres && -x $pg/pg_ctl ]] || fail "Install PostgreSQL server and its contrib extensions, then reopen DriveFlow."

data="${XDG_DATA_HOME:-$HOME/.local/share}/driveflow-demo"
mkdir -p "$data"
[[ -O $data && ! -L $data ]] || fail "Choose a private data directory owned by your account."
chmod 700 "$data"
exec 9>"$data/launch.lock"
flock -n 9 || fail "DriveFlow is already running."
stage=
started=0
cleanup(){
    if (( started )); then
        "$pg/pg_ctl" -D "$data/db" -m fast -w stop >/dev/null || :
    fi
    if [[ -n $stage ]]; then rm -rf -- "$stage"; fi
}
trap cleanup EXIT
trap 'exit 130' INT TERM HUP
trap 'fail "Startup failed. See $data/startup.log for details."' ERR
log="$data/startup.log"
: > "$log"
version=PAYLOAD_HASH
app="$data/app-$version"
if [[ ! -x $app/DriveFlow/bin/DriveFlow ]]; then
    printf 'Preparing DriveFlow…\n'
    stage=$(mktemp -d "$data/extract.XXXXXXXX")
    sed '1,/^__DRIVEFLOW_ARCHIVE__$/d' "$0" | base64 -d > "$stage/package.tar.gz"
    [[ $(sha256sum "$stage/package.tar.gz" | cut -d' ' -f1) == "$version" ]] || fail "The launcher archive is damaged."
    tar -xzf "$stage/package.tar.gz" -C "$stage"
    rm "$stage/package.tar.gz"
    mv "$stage" "$app"
    stage=
fi
secret(){ od -An -N24 -tx1 /dev/urandom | tr -d ' \n'; printf '\n'; }
single(){
    local directory=$1
    "$pg/postgres" --single -D "$directory" -j postgres >>"$log" 2>&1
    if grep -Eq '(ERROR|FATAL|PANIC):' "$log"; then
        fail "PostgreSQL setup failed. See $log."
    fi
}
if [[ ! -d $data/db ]]; then
    printf 'Creating the private demo database…\n'
    stage=$(mktemp -d "$data/setup.XXXXXXXX")
    secret > "$stage/owner"
    "$pg/initdb" -D "$stage/db" -U dfowner --no-locale -E UTF8 --auth=scram-sha-256 --pwfile="$stage/owner" >>"$log" 2>&1
    rm "$stage/owner"
    mkdir "$stage/db/demo"
    for role in admin manager agent mechanic; do
        secret > "$stage/db/demo/$role"
    done
    {
        for sql in schema seed security_roles; do
            sed '/^[[:space:]]*$/d' "$app/sql/$sql.sql"
            printf '\n\n'
        done
        cat <<'SQL'
BEGIN;
SELECT drive.provision(username,trim(pg_read_file('demo/'||username), E' \r\n'))
FROM drive.users WHERE username IN ('admin','manager','agent','mechanic');
COMMIT;

SQL
    } > "$stage/setup.sql"
    single "$stage/db" < "$stage/setup.sql"
    rm "$stage/setup.sql"
    mv "$stage/db" "$data/db"
    rmdir "$stage"
    stage=
fi
[[ -f $data/db/PG_VERSION && -f $data/db/demo/manager ]] || fail "The demo data directory is incomplete. See $data."
# Older launchers provisioned a password with a trailing newline. Repair only
# accounts whose original generated password still matches the stored hash.
if [[ ! -f $data/db/demo/credentials-v2 ]]; then
    single "$data/db" <<'SQL'
BEGIN;
WITH demo AS (
    SELECT username,password_hash,pg_read_file('demo/'||username) AS raw
    FROM drive.users WHERE username IN ('admin','manager','agent','mechanic')
)
SELECT drive.provision(username,trim(raw, E' \r\n')) FROM demo
WHERE raw <> trim(raw, E' \r\n')
  AND public.crypt(raw,password_hash)=password_hash;
COMMIT;

SQL
    touch "$data/db/demo/credentials-v2"
fi
if [[ ${1:-} == --check ]]; then
    for role in admin manager agent mechanic; do
        printf "BEGIN;\n\nCREATE TEMP TABLE test_secret AS SELECT trim(pg_read_file('demo/%s'),chr(10)||chr(13)||' ') AS secret;\n\nGRANT SELECT ON test_secret TO df_%s;\n\nSET LOCAL SESSION AUTHORIZATION df_%s;\n\nSELECT permission FROM drive.login((SELECT secret FROM test_secret));\n\nROLLBACK;\n\n" "$role" "$role" "$role" > "$data/check.sql"
        single "$data/db" < "$data/check.sql"
        grep -q "permission = \"$role\"" "$log" || fail "Login check failed for $role."
    done
    printf 'SELECT count(*) AS vehicles FROM drive.vehicles;\n\n' > "$data/check.sql"
    single "$data/db" < "$data/check.sql"
    rm "$data/check.sql"
    grep 'vehicles = "' "$log" | cut -d'(' -f1
    printf 'All four demo logins passed. Data directory: %s\n' "$data"
    exit 0
fi
[[ -n ${DISPLAY:-}${WAYLAND_DISPLAY:-} ]] || fail "Open this file from a graphical Linux session."
printf 'Starting DriveFlow…\n'
for attempt in 1 2 3; do
    port=$((41000 + RANDOM % 20000))
    if "$pg/pg_ctl" -D "$data/db" -l "$data/postgres.log" -o "-h 127.0.0.1 -p $port -k ''" -w -t 15 start >>"$log" 2>&1; then
        started=1
        break
    fi
    if ! grep -q 'Address already in use' "$data/postgres.log"; then break; fi
done
(( started )) || fail "PostgreSQL could not start. See $data/postgres.log."
export DRIVE_URL="jdbc:postgresql://127.0.0.1:$port/postgres"
"$app/DriveFlow/bin/DriveFlow" "--demo=$data/db/demo" >>"$log" 2>&1
exit 0
__DRIVEFLOW_ARCHIVE__


