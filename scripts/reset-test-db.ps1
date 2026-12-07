param([switch]$ConfirmReset, [switch]$RecreateSchema)
# Deletes only dedicated test data and restores the fixed regression fixtures.
if (-not $ConfirmReset) { throw 'Specify -ConfirmReset only when resetting kumitate_test is intended.' }
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new()
$values = @{}
foreach ($line in Get-Content -Encoding UTF8 '.env.test-db') {
    if ($line -match '^(MYSQL_USER|MYSQL_PASSWORD)=([a-z0-9_]+)$') { $values[$matches[1]] = $matches[2] }
    else { throw 'Invalid test connection file.' }
}
if ($values.Count -ne 2 -or $values.MYSQL_USER -ne 'kumitate_test_runner' -or $values.MYSQL_PASSWORD -notmatch '^[a-f0-9]{64}$') { throw 'Invalid test identity.' }
$check = @'
export MYSQL_PWD='__PASSWORD__'
mysql --protocol=tcp -h 127.0.0.1 -u kumitate_test_runner kumitate_test -N -e "SELECT DATABASE(), CURRENT_USER()"
'@.Replace('__PASSWORD__', $values.MYSQL_PASSWORD)
$actual = $check | docker compose exec -T db sh
if ($LASTEXITCODE -ne 0 -or $actual -ne "kumitate_test`tkumitate_test_runner@%") { throw 'Dedicated DB identity check failed. Nothing was reset.' }
$crypto = Get-ChildItem "$env:USERPROFILE/.m2/repository/org/springframework/security/spring-security-crypto" -Filter 'spring-security-crypto-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
$logging = Get-ChildItem "$env:USERPROFILE/.m2/repository/commons-logging/commons-logging" -Filter 'commons-logging-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
if (-not $crypto -or -not $logging) { throw 'Existing Spring Security dependencies are required.' }
$classpath = $crypto.FullName + ';' + $logging.FullName
$hashes = @(& java -cp $classpath scripts/DevCredentials.java hash '.env.test-credentials')
if ($LASTEXITCODE -ne 0 -or $hashes.Count -ne 3) { throw 'Test credential hashing failed.' }
foreach ($hash in $hashes) { if ($hash -notmatch '^\$2[aby]\$10\$[./A-Za-z0-9]{53}$') { throw 'Invalid generated hash.' } }
$seed = Get-Content -Raw -Encoding UTF8 'src/main/resources/data-dev.sql'
$seed = $seed.Replace('{{ADMIN_HASH}}', $hashes[0]).Replace('{{STAFF01_HASH}}', $hashes[1]).Replace('{{STAFF02_HASH}}', $hashes[2])
if ($RecreateSchema) {
    $reset = "SET FOREIGN_KEY_CHECKS=0;`nDROP TABLE tasks;`nDROP TABLE projects;`nDROP TABLE users;`nSET FOREIGN_KEY_CHECKS=1;`n" + (Get-Content -Raw -Encoding UTF8 'src/main/resources/schema.sql')
} else {
    $reset = "DELETE FROM tasks;`nDELETE FROM projects;`nDELETE FROM users;"
}
$script = @'
export MYSQL_PWD='__PASSWORD__'
mysql --default-character-set=utf8mb4 --protocol=tcp -h 127.0.0.1 -u kumitate_test_runner kumitate_test <<'SQL'
__RESET__
__SEED__
SQL
'@.Replace('__PASSWORD__', $values.MYSQL_PASSWORD).Replace('__RESET__', $reset).Replace('__SEED__', $seed) + "`nexit `$?`n"
$script.Replace("`r", '') | docker compose exec -T db sh
if ($LASTEXITCODE -ne 0) { throw 'Dedicated test data reset failed; inspect before rerunning tests.' }
Write-Host 'Dedicated test data reset completed.'
