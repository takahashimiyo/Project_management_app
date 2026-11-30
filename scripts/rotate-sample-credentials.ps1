# One-time development migration for the original three sample users.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new()
$old = Join-Path (Get-Location) '.env.dev-credentials'
$previous = Join-Path (Get-Location) '.env.dev-credentials.previous'
$next = Join-Path (Get-Location) '.env.dev-credentials.next'
if (-not (Test-Path -LiteralPath $old) -or (Test-Path -LiteralPath $previous) -or (Test-Path -LiteralPath $next)) { throw 'Credential files are missing or a rotation is already pending.' }
$crypto = Get-ChildItem "$env:USERPROFILE/.m2/repository/org/springframework/security/spring-security-crypto" -Filter 'spring-security-crypto-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
$logging = Get-ChildItem "$env:USERPROFILE/.m2/repository/commons-logging/commons-logging" -Filter 'commons-logging-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
if (-not $crypto -or -not $logging) { throw 'Run mvnw verify first.' }
$classpath = $crypto.FullName + ';' + $logging.FullName
foreach ($validation in @($true,$false)) {
    $check = 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -N -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT COUNT(*) FROM users WHERE (id=1 AND BINARY username=0x61646d696e AND role=0x41444d494e) OR (id=2 AND BINARY username=0x73746166663031 AND role=0x55534552) OR (id=3 AND BINARY username=0x73746166663032 AND role=0x55534552)"; exit $? #' + "`n"
    if ($validation) { $count = $check | docker compose exec -T -e MYSQL_DATABASE=kumitate_day2_validation db sh }
    else { $count = $check | docker compose exec -T -e MYSQL_DATABASE=kumitate db sh }
    if ($LASTEXITCODE -ne 0 -or $count -ne '3') { throw 'Expected sample users are missing; no credentials were changed.' }
}
Copy-Item -LiteralPath $old -Destination $previous
& java -cp $classpath scripts/DevCredentials.java generate $next
if ($LASTEXITCODE -ne 0) { throw 'Generation failed; inspect the local credential files.' }
$hashes = @(& java -cp $classpath scripts/DevCredentials.java hash $next)
if ($LASTEXITCODE -ne 0 -or $hashes.Count -ne 3) { throw 'Hashing failed; inspect the local credential files.' }
foreach ($hash in $hashes) { if ($hash -notmatch '^\$2[aby]\$10\$[./A-Za-z0-9]{53}$') { throw 'Invalid hash.' } }
$sql = "START TRANSACTION;`n" +
    "UPDATE users SET password_hash='$($hashes[0])', updated_at=updated_at WHERE id=1 AND BINARY username=0x61646d696e;`n" +
    "UPDATE users SET password_hash='$($hashes[1])', updated_at=updated_at WHERE id=2 AND BINARY username=0x73746166663031;`n" +
    "UPDATE users SET password_hash='$($hashes[2])', updated_at=updated_at WHERE id=3 AND BINARY username=0x73746166663032;`nCOMMIT;`n"
$script = 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" <<''SQL''' + "`n" + $sql + "SQL`n" + 'exit $?' + "`n"
foreach ($validation in @($true,$false)) {
    if ($validation) { $script | docker compose exec -T -e MYSQL_DATABASE=kumitate_day2_validation db sh }
    else { $script | docker compose exec -T -e MYSQL_DATABASE=kumitate db sh }
    if ($LASTEXITCODE -ne 0) { throw 'Rotation incomplete; keep .previous and .next and inspect both DBs before retrying.' }
}
Move-Item -LiteralPath $next -Destination $old -Force
Write-Host 'Sample credentials rotated; previous credentials remain in the ignored .previous file for verification.'
