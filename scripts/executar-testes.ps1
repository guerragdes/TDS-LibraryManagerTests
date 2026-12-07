<#
  Compila o projeto e executa os testes JUnit 5 SEM precisar do Maven.
  Usa os JARs do JUnit que já estão no repositório local do Maven (~/.m2).
  Se preferir, rode simplesmente "mvn test" (recomendado quando o Maven estiver instalado).

  Uso:
    powershell -ExecutionPolicy Bypass -File scripts\executar-testes.ps1
    powershell -ExecutionPolicy Bypass -File scripts\executar-testes.ps1 -Saida evidencias\execucao.txt
#>
param(
    [string]$Saida = "",
    [string]$JavaHome = $env:JAVA_HOME
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
$raiz = Split-Path -Parent $PSScriptRoot

if ([string]::IsNullOrWhiteSpace($JavaHome)) {
    $jdk = Get-ChildItem "C:\Program Files\Java" -Directory -Filter "jdk-*" -ErrorAction SilentlyContinue |
           Sort-Object Name -Descending | Select-Object -First 1
    if ($jdk) { $JavaHome = $jdk.FullName }
}
$javac = if ($JavaHome) { Join-Path $JavaHome "bin\javac.exe" } else { "javac" }
$java  = if ($JavaHome) { Join-Path $JavaHome "bin\java.exe" }  else { "java" }

$m2 = Join-Path $env:USERPROFILE ".m2\repository"
$jars = @(
    "org\junit\jupiter\junit-jupiter-api\5.13.4\junit-jupiter-api-5.13.4.jar",
    "org\junit\jupiter\junit-jupiter-engine\5.13.4\junit-jupiter-engine-5.13.4.jar",
    "org\junit\jupiter\junit-jupiter-params\5.13.4\junit-jupiter-params-5.13.4.jar",
    "org\junit\platform\junit-platform-commons\1.13.4\junit-platform-commons-1.13.4.jar",
    "org\junit\platform\junit-platform-engine\1.13.4\junit-platform-engine-1.13.4.jar",
    "org\junit\platform\junit-platform-launcher\1.13.4\junit-platform-launcher-1.13.4.jar",
    "org\opentest4j\opentest4j\1.3.0\opentest4j-1.3.0.jar",
    "org\apiguardian\apiguardian-api\1.1.2\apiguardian-api-1.1.2.jar"
) | ForEach-Object { Join-Path $m2 $_ }

foreach ($j in $jars) {
    if (-not (Test-Path $j)) { throw "JAR nao encontrado: $j (rode 'mvn test' uma vez para baixa-lo)" }
}
$cpJunit = $jars -join ";"

$out = Join-Path $raiz "out"
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Force "$out\main", "$out\test", "$out\runner" | Out-Null

$fontesMain = @(Get-ChildItem "$raiz\src\main\java" -Recurse -Filter *.java -ErrorAction SilentlyContinue | ForEach-Object FullName)
$fontesTest = @(Get-ChildItem "$raiz\src\test\java" -Recurse -Filter *.java -ErrorAction SilentlyContinue | ForEach-Object FullName)

function Executar([scriptblock]$bloco) {
    $ErrorActionPreference = "Continue"   # stderr de javac/java nao deve abortar o script
    $saidaCmd = & $bloco 2>&1 | ForEach-Object { "$_" }
    return @{ Codigo = $LASTEXITCODE; Texto = $saidaCmd }
}

$log = New-Object System.Collections.Generic.List[string]
$log.Add("Execucao em: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')")
$log.Add("")

$r = @{ Codigo = 0; Texto = @() }
if ($fontesMain.Count -gt 0) {
    $r = Executar { & $javac -encoding UTF-8 -d "$out\main" $fontesMain }
}
if ($r.Codigo -eq 0) {
    $r = Executar { & $javac -encoding UTF-8 -cp "$out\main;$cpJunit" -d "$out\test" $fontesTest }
}
if ($r.Codigo -ne 0) {
    $log.Add(">>> ERRO DE COMPILACAO (fase RED: o codigo de producao ainda nao existe)")
    $log.AddRange([string[]]$r.Texto)
    $codigo = 1
} else {
    $r = Executar { & $javac -encoding UTF-8 -cp $cpJunit -d "$out\runner" "$PSScriptRoot\ConsoleRunner.java" }
    if ($r.Codigo -ne 0) { $log.AddRange([string[]]$r.Texto); throw "Falha ao compilar o ConsoleRunner" }
    $r = Executar { & $java "-Dfile.encoding=UTF-8" "-Dstdout.encoding=UTF-8" -cp "$out\main;$out\test;$out\runner;$cpJunit" ConsoleRunner }
    $log.AddRange([string[]]$r.Texto)
    $codigo = $r.Codigo
}

$log | ForEach-Object { Write-Output $_ }
if ($Saida) {
    $destino = if ([System.IO.Path]::IsPathRooted($Saida)) { $Saida } else { Join-Path $raiz $Saida }
    New-Item -ItemType Directory -Force (Split-Path -Parent $destino) | Out-Null
    [System.IO.File]::WriteAllLines($destino, $log, (New-Object System.Text.UTF8Encoding($false)))
}
exit $codigo
