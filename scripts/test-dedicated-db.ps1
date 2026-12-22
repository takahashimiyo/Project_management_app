# Full regression in a disposable workspace and a new isolated MySQL container.
param([switch]$VerifyCleanupOnFailure)
$ErrorActionPreference = 'Stop'
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new()
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$token = [guid]::NewGuid().ToString('N')
$work = Join-Path ([IO.Path]::GetTempPath()) ('kumitate-regression-' + $token)
$container = 'kumitate-regression-' + $token
$containerId = $null
$createdWork = $false
$original = Get-Location
$names = @('MYSQL_ROOT_PASSWORD','MYSQL_ROOT_HOST','MYSQL_DATABASE','MYSQL_USER','MYSQL_PASSWORD','MYSQL_PORT','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD','SPRING_APPLICATION_JSON','SPRING_CONFIG_LOCATION','SPRING_CONFIG_ADDITIONAL_LOCATION','SPRING_CONFIG_IMPORT','KUMITATE_INITIAL_ADMIN_ENABLED','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','MAVEN_OPTS','KUMITATE_DB_TEST','KUMITATE_CONSTRAINT_TEST','KUMITATE_COMPARE_SCHEMAS','KUMITATE_ISOLATED_CACHE_TEST','KUMITATE_GANTT_BENCH')
$saved = @{}
foreach ($name in $names) { $saved[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
try {
    New-Item -ItemType Directory -Path $work -ErrorAction Stop | Out-Null
    $createdWork = $true
    foreach ($name in @('JDK_JAVA_OPTIONS','_JAVA_OPTIONS','MAVEN_OPTS')) { [Environment]::SetEnvironmentVariable($name, $null, 'Process') }
    $env:JAVA_TOOL_OPTIONS = '-Dfile.encoding=UTF-8'
    foreach ($item in @('src','scripts','.mvn','pom.xml','mvnw.cmd')) { Copy-Item -LiteralPath (Join-Path $repo $item) -Destination $work -Recurse }
    Set-Location $work
    $env:MYSQL_ROOT_PASSWORD = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $testPassword = $env:MYSQL_ROOT_PASSWORD
    $env:MYSQL_ROOT_HOST = '%'
    $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
    try { $listener.Start(); $port = $listener.LocalEndpoint.Port } finally { $listener.Stop() }
    $containerId = docker run -d --name $container --label "kumitate.regression=$token" -p "127.0.0.1:${port}:3306" -e MYSQL_ROOT_PASSWORD -e MYSQL_ROOT_HOST mysql:8.0
    if ($LASTEXITCODE -ne 0 -or $containerId -notmatch '^[a-f0-9]{64}$') { throw 'Temporary MySQL creation failed.' }
    $ready = $false
    $ErrorActionPreference = 'Continue'
    for ($i = 0; $i -lt 90; $i++) {
        'SELECT 1;' | docker exec -i $containerId sh -c 'export MYSQL_PWD=$MYSQL_ROOT_PASSWORD; mysql --protocol=tcp -h 127.0.0.1 -uroot -N' 2>$null | Out-Null
        if ($LASTEXITCODE -eq 0) { $ready = $true; break }
        Start-Sleep -Seconds 1
    }
    $ErrorActionPreference = 'Stop'
    if (-not $ready) { throw 'Temporary MySQL readiness failed.' }
    $tls = @'
set -e
mkdir /tmp/kumitate-tls
openssl req -new -newkey rsa:2048 -nodes -keyout /tmp/kumitate-tls/server-key.pem -out /tmp/kumitate-tls/server.csr -subj /CN=localhost >/dev/null 2>&1
printf 'subjectAltName=DNS:localhost\nextendedKeyUsage=serverAuth\n' > /tmp/kumitate-tls/extensions.cnf
openssl x509 -req -in /tmp/kumitate-tls/server.csr -CA /var/lib/mysql/ca.pem -CAkey /var/lib/mysql/ca-key.pem -CAcreateserial -out /tmp/kumitate-tls/server-cert.pem -days 1 -extfile /tmp/kumitate-tls/extensions.cnf >/dev/null 2>&1
chown mysql:mysql /tmp/kumitate-tls/server-key.pem
chmod 600 /tmp/kumitate-tls/server-key.pem
'@
    ($tls.Replace("`r", '') + "`n#") | docker exec -i $containerId sh
    if ($LASTEXITCODE -ne 0) { throw 'Test TLS certificate creation failed.' }
    "SET GLOBAL ssl_cert='/tmp/kumitate-tls/server-cert.pem'; SET GLOBAL ssl_key='/tmp/kumitate-tls/server-key.pem'; ALTER INSTANCE RELOAD TLS;" | docker exec -i $containerId sh -c 'export MYSQL_PWD=$MYSQL_ROOT_PASSWORD; mysql -uroot'
    if ($LASTEXITCODE -ne 0) { throw 'Test TLS reload failed.' }
    $cert = Join-Path $work 'test-ca.pem'
    $trust = Join-Path $work 'test-trust.p12'
    docker cp "${containerId}:/var/lib/mysql/ca.pem" $cert
    if ($LASTEXITCODE -ne 0) { throw 'Test CA export failed.' }
    $ErrorActionPreference = 'Continue'
    & keytool -importcert -noprompt -alias isolated-mysql -file $cert -keystore $trust -storetype PKCS12 -storepass test-only 2>&1 | Out-Null
    $ErrorActionPreference = 'Stop'
    if ($LASTEXITCODE -ne 0) { throw 'Test truststore creation failed.' }
    if ($VerifyCleanupOnFailure) { throw 'Intentional cleanup verification failure.' }
    foreach ($database in @('kumitate','kumitate_day2_validation','kumitate_day2_fresh_validation','kumitate_test')) {
        if ($database -eq 'kumitate_test') { $dump = Get-Content -Encoding UTF8 'src/main/resources/schema.sql' }
        else {
            $dump = docker exec project_management_app-db-1 sh -c ('export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysqldump -uroot --no-data --skip-lock-tables --skip-comments --skip-add-drop-table --no-tablespaces ' + $database)
            if ($LASTEXITCODE -ne 0) { throw 'Existing schema read failed.' }
        }
        $sql = "CREATE DATABASE ``$database`` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;`nUSE ``$database``;`n" + ($dump -join "`n") + "`n"
        $sql | docker exec -i $containerId sh -c 'export MYSQL_PWD=$MYSQL_ROOT_PASSWORD; mysql -uroot --default-character-set=utf8mb4'
        if ($LASTEXITCODE -ne 0) { throw 'Temporary schema import failed.' }
    }
    $grants = "CREATE USER 'kumitate_test_runner'@'%' IDENTIFIED BY '$env:MYSQL_ROOT_PASSWORD'; GRANT ALL PRIVILEGES ON kumitate_test.* TO 'kumitate_test_runner'@'%'; GRANT SELECT, SHOW VIEW ON kumitate.* TO 'kumitate_test_runner'@'%'; GRANT SELECT, SHOW VIEW ON kumitate_day2_validation.* TO 'kumitate_test_runner'@'%'; GRANT SELECT, SHOW VIEW ON kumitate_day2_fresh_validation.* TO 'kumitate_test_runner'@'%';"
    $grants | docker exec -i $containerId sh -c 'export MYSQL_PWD=$MYSQL_ROOT_PASSWORD; mysql -uroot'
    if ($LASTEXITCODE -ne 0) { throw 'Temporary test account setup failed.' }
    $crypto = Get-ChildItem "$env:USERPROFILE/.m2/repository/org/springframework/security/spring-security-crypto" -Filter 'spring-security-crypto-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
    $logging = Get-ChildItem "$env:USERPROFILE/.m2/repository/commons-logging/commons-logging" -Filter 'commons-logging-*.jar' -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
    if (-not $crypto -or -not $logging) { throw 'Maven dependencies are missing; run mvnw verify once first.' }
    $classpath = $crypto.FullName + ';' + $logging.FullName
    & java -cp $classpath scripts/DevCredentials.java generate .env.test-credentials
    if ($LASTEXITCODE -ne 0) { throw 'Temporary fixture credentials creation failed.' }
    $hashes = @(& java -cp $classpath scripts/DevCredentials.java hash .env.test-credentials)
    if ($LASTEXITCODE -ne 0 -or $hashes.Count -ne 3) { throw 'Temporary fixture preparation failed.' }
    $seed = Get-Content -Raw -Encoding UTF8 src/main/resources/data-dev.sql
    $seed = $seed.Replace('{{ADMIN_HASH}}',$hashes[0]).Replace('{{STAFF01_HASH}}',$hashes[1]).Replace('{{STAFF02_HASH}}',$hashes[2])
    ("USE kumitate_test;`n" + $seed) | docker exec -i $containerId sh -c 'export MYSQL_PWD=$MYSQL_ROOT_PASSWORD; mysql -uroot --default-character-set=utf8mb4'
    if ($LASTEXITCODE -ne 0) { throw 'Temporary fixture import failed.' }
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name, $null, 'Process') }
    $env:MYSQL_DATABASE = 'kumitate_test'; $env:MYSQL_USER = 'kumitate_test_runner'
    # Only this Maven process and its children trust the disposable test CA.
    $env:MYSQL_PASSWORD = $testPassword
    $env:MYSQL_PORT = $port
    $env:JAVA_TOOL_OPTIONS = "-Dfile.encoding=UTF-8 -Djavax.net.ssl.trustStore=`"$trust`" -Djavax.net.ssl.trustStorePassword=test-only"
    foreach ($name in @('KUMITATE_DB_TEST','KUMITATE_CONSTRAINT_TEST','KUMITATE_COMPARE_SCHEMAS','KUMITATE_ISOLATED_CACHE_TEST','KUMITATE_GANTT_BENCH')) { [Environment]::SetEnvironmentVariable($name,'true','Process') }
    $ErrorActionPreference = 'Continue'
    & .\mvnw.cmd -B clean verify 2>&1 | ForEach-Object { if ("$_" -match 'Tests run:|BUILD SUCCESS|BUILD FAILURE') { Write-Host $_ } }
    $mavenExit = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    if ($mavenExit -ne 0) { throw 'Regression failed; inspect the test environment and rerun.' }
    $reports = @(Get-ChildItem 'target/surefire-reports/TEST-*.xml')
    $tests = 0; $failures = 0; $errors = 0; $skipped = 0
    foreach ($report in $reports) { $xml = [xml](Get-Content -Raw -Encoding UTF8 $report.FullName); $tests += [int]$xml.testsuite.tests; $failures += [int]$xml.testsuite.failures; $errors += [int]$xml.testsuite.errors; $skipped += [int]$xml.testsuite.skipped }
    if ($reports.Count -eq 0 -or $tests -lt 145 -or $failures -ne 0 -or $errors -ne 0 -or $skipped -ne 0) { throw "Incomplete reports: tests=$tests failures=$failures errors=$errors skipped=$skipped" }
    Write-Host "Verified tests=$tests failures=$failures errors=$errors skipped=$skipped"
} finally {
    Set-Location $original
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name, $saved[$name], 'Process') }
    $cleanupFailed = $false
    if ($containerId -match '^[a-f0-9]{64}$') {
        try {
            $inspection = docker inspect $containerId | ConvertFrom-Json
            if ($LASTEXITCODE -ne 0 -or $inspection[0].Config.Labels.'kumitate.regression' -ne $token -or $inspection[0].Name -ne "/$container") { throw 'Temporary container identity could not be verified.' }
            docker rm -f -v $containerId | Out-Null
            if ($LASTEXITCODE -ne 0) { throw 'Temporary container cleanup failed.' }
        } catch { $cleanupFailed = $true; Write-Warning 'Temporary container cleanup failed; verify its identity before removal.' }
    }
    try {
        if ($createdWork -and (Test-Path -LiteralPath $work) -and $work -eq (Join-Path ([IO.Path]::GetTempPath()) ('kumitate-regression-' + $token))) { Remove-Item -LiteralPath $work -Recurse -Force }
    } catch { $cleanupFailed = $true; Write-Warning 'Temporary workspace cleanup failed.' }
    if ($cleanupFailed) { throw 'Temporary test environment cleanup incomplete.' }
}
