param([switch]$ResumeEmpty)
# Create only a new dedicated test database; an interrupted empty setup may be resumed.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new()
$dbName = 'kumitate_test'
$dbUser = 'kumitate_test_runner'
$connectionFile = '.env.test-db'
$credentialFile = '.env.test-credentials'
if (-not $ResumeEmpty -and ((Test-Path -LiteralPath $connectionFile) -or (Test-Path -LiteralPath $credentialFile))) {
    throw 'Test credential files already exist. Stop and inspect; do not overwrite.'
}
$check = @'
export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"
mysql -N -u root -e "SELECT COUNT(*) FROM information_schema.SCHEMATA WHERE SCHEMA_NAME='kumitate_test'; SELECT COUNT(*) FROM mysql.user WHERE user='kumitate_test_runner';"
'@
$existing = $check | docker compose exec -T db sh
if ($LASTEXITCODE -ne 0 -or $existing.Count -ne 2) { throw 'Test database preflight failed.' }
if (-not $ResumeEmpty -and ($existing[0] -ne '0' -or $existing[1] -ne '0')) {
    throw 'Test database or account exists, or preflight failed. No existing DB will be reused.'
}
if ($ResumeEmpty -and ($existing[0] -ne '1' -or $existing[1] -ne '1' -or -not (Test-Path -LiteralPath $connectionFile) -or -not (Test-Path -LiteralPath $credentialFile))) {
    throw 'Cannot resume without the dedicated database, account and original credential files.'
}
$crypto = Get-ChildItem "$env:USERPROFILE/.m2/repository/org/springframework/security/spring-security-crypto" -Filter 'spring-security-crypto-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
$logging = Get-ChildItem "$env:USERPROFILE/.m2/repository/commons-logging/commons-logging" -Filter 'commons-logging-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
if (-not $crypto -or -not $logging) { throw 'Existing Spring Security dependencies are required.' }
$classpath = $crypto.FullName + ';' + $logging.FullName
if ($ResumeEmpty) {
    $connection = @{}
    foreach ($line in Get-Content -Encoding UTF8 $connectionFile) {
        if ($line -match '^(MYSQL_USER|MYSQL_PASSWORD)=([a-z0-9_]+)$') { $connection[$matches[1]] = $matches[2] }
        else { throw 'Invalid test connection file.' }
    }
    if ($connection.Count -ne 2 -or $connection.MYSQL_USER -ne $dbUser -or $connection.MYSQL_PASSWORD -notmatch '^[a-f0-9]{64}$') { throw 'Invalid test identity.' }
    $dbPassword = $connection.MYSQL_PASSWORD
    $verifyEmpty = @'
export MYSQL_PWD='__PASSWORD__'
mysql --protocol=tcp -h 127.0.0.1 -u kumitate_test_runner kumitate_test -N -e "SELECT DATABASE(); SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE(); SELECT COUNT(*) FROM information_schema.ROUTINES WHERE ROUTINE_SCHEMA=DATABASE(); SELECT COUNT(*) FROM information_schema.EVENTS WHERE EVENT_SCHEMA=DATABASE();"
'@.Replace('__PASSWORD__', $dbPassword)
    $state = $verifyEmpty | docker compose exec -T db sh
    if ($LASTEXITCODE -ne 0 -or $state.Count -ne 4 -or $state[0] -ne $dbName -or $state[1] -ne '0' -or $state[2] -ne '0' -or $state[3] -ne '0') {
        throw 'Resume refused: dedicated DB identity or empty-state check failed.'
    }
} else {
    $random = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($random) } finally { $rng.Dispose() }
    $dbPassword = ([BitConverter]::ToString($random)).Replace('-', '').ToLowerInvariant()
    [IO.File]::WriteAllText((Join-Path (Get-Location) $connectionFile), "MYSQL_USER=$dbUser`nMYSQL_PASSWORD=$dbPassword`n", [Text.UTF8Encoding]::new($false))
    & java -cp $classpath scripts/DevCredentials.java generate $credentialFile
    if ($LASTEXITCODE -ne 0) { throw 'Test credential generation failed; inspect before retrying.' }
}
$hashes = @(& java -cp $classpath scripts/DevCredentials.java hash $credentialFile)
if ($LASTEXITCODE -ne 0 -or $hashes.Count -ne 3) { throw 'Test credential hashing failed.' }
foreach ($hash in $hashes) { if ($hash -notmatch '^\$2[aby]\$10\$[./A-Za-z0-9]{53}$') { throw 'Invalid generated hash.' } }
if (-not $ResumeEmpty) {
$create = @'
export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"
mysql -u root <<'SQL'
CREATE DATABASE kumitate_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'kumitate_test_runner'@'%' IDENTIFIED BY '__PASSWORD__';
GRANT ALL PRIVILEGES ON kumitate_test.* TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate.users TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate.projects TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate.tasks TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate_day2_validation.users TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate_day2_validation.projects TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate_day2_validation.tasks TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate_day2_fresh_validation.users TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate_day2_fresh_validation.projects TO 'kumitate_test_runner'@'%';
GRANT SELECT (id) ON kumitate_day2_fresh_validation.tasks TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate.users TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate.projects TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate.tasks TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate_day2_validation.users TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate_day2_validation.projects TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate_day2_validation.tasks TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate_day2_fresh_validation.users TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate_day2_fresh_validation.projects TO 'kumitate_test_runner'@'%';
GRANT SHOW VIEW ON kumitate_day2_fresh_validation.tasks TO 'kumitate_test_runner'@'%';
SQL
'@.Replace('__PASSWORD__', $dbPassword) + "`nexit `$?`n"
$create.Replace("`r", '') | docker compose exec -T db sh
if ($LASTEXITCODE -ne 0) { throw 'Database or account setup failed; inspect partial setup before retrying.' }
}
$schema = Get-Content -Raw -Encoding UTF8 'src/main/resources/schema.sql'
$seed = Get-Content -Raw -Encoding UTF8 'src/main/resources/data-dev.sql'
$seed = $seed.Replace('{{ADMIN_HASH}}', $hashes[0]).Replace('{{STAFF01_HASH}}', $hashes[1]).Replace('{{STAFF02_HASH}}', $hashes[2])
$prepare = @'
export MYSQL_PWD='__PASSWORD__'
mysql --default-character-set=utf8mb4 --protocol=tcp -h 127.0.0.1 -u kumitate_test_runner kumitate_test <<'SQL'
__SCHEMA__
__SEED__
SQL
'@.Replace('__PASSWORD__', $dbPassword).Replace('__SCHEMA__', $schema).Replace('__SEED__', $seed) + "`nexit `$?`n"
$prepare.Replace("`r", '') | docker compose exec -T db sh
if ($LASTEXITCODE -ne 0) { throw 'Test schema or seed failed; inspect partial setup before retrying.' }
Write-Host 'Created kumitate_test and its dedicated account with isolated test credentials.'
