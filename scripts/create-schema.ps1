param([switch]$Validation, [switch]$FreshValidation)
if ($Validation -and $FreshValidation) { throw 'Choose only one validation database.' }
# Create missing tables only. Existing table definitions must be inspected separately.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new()
$sql = Get-Content -Raw -Encoding UTF8 'src/main/resources/schema.sql'
$script = 'if [ "$MYSQL_DATABASE" != kumitate ] && [ "$MYSQL_DATABASE" != kumitate_day2_validation ] && [ "$MYSQL_DATABASE" != kumitate_day2_fresh_validation ]; then exit 1; fi' + "`n" + 'MYSQL_PWD="$MYSQL_PASSWORD" mysql --default-character-set=utf8mb4 -u "$MYSQL_USER" "$MYSQL_DATABASE" <<''SQL''' + "`n" + $sql + "`nSQL`n" + 'exit $?' + "`n"
if ($Validation) { $script | docker compose exec -T -e MYSQL_DATABASE=kumitate_day2_validation db sh }
elseif ($FreshValidation) { $script | docker compose exec -T -e MYSQL_DATABASE=kumitate_day2_fresh_validation db sh }
else { $script | docker compose exec -T db sh }
if ($LASTEXITCODE -ne 0) { throw 'Schema creation failed.' }
Write-Host 'Schema command completed. Inspect existing table definitions separately.'
