param([switch]$Validation, [switch]$FreshValidation)
if ($Validation -and $FreshValidation) { throw 'Choose only one validation database.' }
# 空の開発用DB専用。アプリの起動時には実行されません。
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new()
$check = @'
export MYSQL_PWD="$MYSQL_PASSWORD"
if [ "$MYSQL_DATABASE" != kumitate ] && [ "$MYSQL_DATABASE" != kumitate_day2_validation ] && [ "$MYSQL_DATABASE" != kumitate_day2_fresh_validation ]; then exit 1; fi
count=$(mysql -N -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT (SELECT COUNT(*) FROM users)+(SELECT COUNT(*) FROM projects)+(SELECT COUNT(*) FROM tasks)") || exit 1
[ "$count" = 0 ] || exit 1
exit 0
'@ + "`n"
if ($Validation) { $check | docker compose exec -T -e MYSQL_DATABASE=kumitate_day2_validation db sh }
elseif ($FreshValidation) { $check | docker compose exec -T -e MYSQL_DATABASE=kumitate_day2_fresh_validation db sh }
else { $check | docker compose exec -T db sh }
if ($LASTEXITCODE -ne 0) { throw 'Seed aborted: target database must have three empty tables.' }
$crypto = Get-ChildItem "$env:USERPROFILE/.m2/repository/org/springframework/security/spring-security-crypto" -Filter 'spring-security-crypto-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
$logging = Get-ChildItem "$env:USERPROFILE/.m2/repository/commons-logging/commons-logging" -Filter 'commons-logging-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
if (-not $crypto -or -not $logging) { throw 'Run mvnw verify first to obtain the existing dependencies.' }
$classpath = $crypto.FullName + ';' + $logging.FullName
$credentialFile = Join-Path (Get-Location) $(if ($FreshValidation) { '.env.day2-fresh-credentials' } else { '.env.dev-credentials' })
if (-not (Test-Path -LiteralPath $credentialFile)) {
  & java -cp $classpath scripts/DevCredentials.java generate $credentialFile
  if ($LASTEXITCODE -ne 0) { throw 'Credential generation failed.' }
}
$hashes = @(& java -cp $classpath scripts/DevCredentials.java hash $credentialFile)
if ($LASTEXITCODE -ne 0 -or $hashes.Count -ne 3) { throw 'Credential hashing failed.' }
foreach ($hash in $hashes) { if ($hash -notmatch '^\$2[aby]\$10\$[./A-Za-z0-9]{53}$') { throw 'Invalid hash.' } }
$sql = Get-Content -Raw -Encoding UTF8 'src/main/resources/data-dev.sql'
$sql = $sql.Replace('{{ADMIN_HASH}}', $hashes[0]).Replace('{{STAFF01_HASH}}', $hashes[1]).Replace('{{STAFF02_HASH}}', $hashes[2])
$script = @'
export MYSQL_PWD="$MYSQL_PASSWORD"
count=$(mysql -N -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT (SELECT COUNT(*) FROM users)+(SELECT COUNT(*) FROM projects)+(SELECT COUNT(*) FROM tasks)") || exit 1
if { [ "$MYSQL_DATABASE" != kumitate ] && [ "$MYSQL_DATABASE" != kumitate_day2_validation ] && [ "$MYSQL_DATABASE" != kumitate_day2_fresh_validation ]; } || [ "$count" != 0 ]; then
  echo "Stopped: target must be a permitted database with three empty tables." >&2
  exit 1
fi
mysql --default-character-set=utf8mb4 -u "$MYSQL_USER" "$MYSQL_DATABASE" <<'SQL'
'@ + "`n" + $sql + "`nSQL`n" + 'exit $?' + "`n"
if ($Validation) { $script | docker compose exec -T -e MYSQL_DATABASE=kumitate_day2_validation db sh }
elseif ($FreshValidation) { $script | docker compose exec -T -e MYSQL_DATABASE=kumitate_day2_fresh_validation db sh }
else { $script | docker compose exec -T db sh }
if ($LASTEXITCODE -ne 0) { throw 'Seed aborted. Check existing data.' }
Write-Host 'Development seed inserted.'
