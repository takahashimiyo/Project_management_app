# Run the full regression only against the dedicated test account and mapped local container.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new()
$values = @{}
foreach ($line in Get-Content -Encoding UTF8 '.env.test-db') {
    if ($line -match '^(MYSQL_USER|MYSQL_PASSWORD)=([a-z0-9_]+)$') { $values[$matches[1]] = $matches[2] }
    else { throw 'Invalid test connection file.' }
}
if ($values.Count -ne 2 -or $values.MYSQL_USER -ne 'kumitate_test_runner' -or $values.MYSQL_PASSWORD -notmatch '^[a-f0-9]{64}$') {
    throw 'Invalid dedicated test identity.'
}
$mapping = docker compose port db 3306
if ($LASTEXITCODE -ne 0 -or $mapping -notmatch '^127\.0\.0\.1:(\d+)$') { throw 'Expected local MySQL container port is unavailable.' }
$port = $matches[1]
$check = @'
export MYSQL_PWD='__PASSWORD__'
mysql --protocol=tcp -h 127.0.0.1 -u kumitate_test_runner kumitate_test -N -e "SELECT DATABASE(), CURRENT_USER()"
'@.Replace('__PASSWORD__', $values.MYSQL_PASSWORD)
$actual = $check | docker compose exec -T db sh
if ($LASTEXITCODE -ne 0 -or $actual -ne "kumitate_test`tkumitate_test_runner@%") {
    throw 'Dedicated database identity check failed. No tests were run.'
}
$names = @('MYSQL_DATABASE','MYSQL_USER','MYSQL_PASSWORD','MYSQL_PORT','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD','SPRING_APPLICATION_JSON','SPRING_CONFIG_LOCATION','SPRING_CONFIG_ADDITIONAL_LOCATION','SPRING_CONFIG_IMPORT','KUMITATE_INITIAL_ADMIN_ENABLED','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','MAVEN_OPTS','KUMITATE_DB_TEST','KUMITATE_CONSTRAINT_TEST','KUMITATE_COMPARE_SCHEMAS','KUMITATE_ISOLATED_CACHE_TEST','KUMITATE_GANTT_BENCH')
$saved = @{}
foreach ($name in $names) { $saved[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
try {
    $env:MYSQL_DATABASE = 'kumitate_test'
    $env:MYSQL_USER = $values.MYSQL_USER
    $env:MYSQL_PASSWORD = $values.MYSQL_PASSWORD
    $env:MYSQL_PORT = $port
    Remove-Item Env:SPRING_DATASOURCE_URL,Env:SPRING_DATASOURCE_USERNAME,Env:SPRING_DATASOURCE_PASSWORD,Env:SPRING_APPLICATION_JSON,Env:SPRING_CONFIG_LOCATION,Env:SPRING_CONFIG_ADDITIONAL_LOCATION,Env:SPRING_CONFIG_IMPORT,Env:KUMITATE_INITIAL_ADMIN_ENABLED,Env:JDK_JAVA_OPTIONS,Env:_JAVA_OPTIONS,Env:MAVEN_OPTS -ErrorAction SilentlyContinue
    $env:JAVA_TOOL_OPTIONS = '-Dfile.encoding=UTF-8'
    $env:KUMITATE_DB_TEST = 'true'
    $env:KUMITATE_CONSTRAINT_TEST = 'true'
    $env:KUMITATE_COMPARE_SCHEMAS = 'true'
    $env:KUMITATE_ISOLATED_CACHE_TEST = 'true'
    $env:KUMITATE_GANTT_BENCH = 'true'
    Write-Host 'Verified dedicated DB identity. Running full clean verify.'
    & .\mvnw.cmd clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Dedicated regression failed.' }
    $reports = @(Get-ChildItem 'target/surefire-reports/TEST-*.xml')
    $tests = 0; $failures = 0; $errors = 0; $skipped = 0
    foreach ($report in $reports) {
        $xml = [xml](Get-Content -Raw -Encoding UTF8 $report.FullName)
        $tests += [int]$xml.testsuite.tests; $failures += [int]$xml.testsuite.failures
        $errors += [int]$xml.testsuite.errors; $skipped += [int]$xml.testsuite.skipped
    }
    if ($reports.Count -eq 0 -or $tests -lt 102 -or $failures -ne 0 -or $errors -ne 0 -or $skipped -ne 0) {
        throw "Dedicated regression reports incomplete: tests=$tests failures=$failures errors=$errors skipped=$skipped"
    }
    Write-Host "Verified $tests tests, no failures, errors or skips."
} finally {
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name, $saved[$name], 'Process') }
}
