$ErrorActionPreference = "Stop"

$outDir = ".\perf"

$targets = @(
  @{ name="webflux-r2dbc"; service="svc-spring-webflux-r2dbc"; host="svc-spring-webflux-r2dbc" },
  @{ name="go-pgx";        service="svc-go-pgx";              host="svc-go-pgx" },
  @{ name="spring-mvc";    service="svc-spring-mvc-jdbc";     host="svc-spring-mvc-jdbc" },
  @{ name="ktor-jdbc";     service="svc-ktor-jdbc";           host="svc-ktor-jdbc" }
)

# остановим бенч-сервисы перед стартом
docker compose stop svc-spring-webflux-r2dbc svc-go-pgx svc-spring-mvc-jdbc svc-ktor-jdbc | Out-Null

foreach ($t in $targets) {
  $name = $t.name
  $svc  = $t.service
  $targetHost = $t.host   # <-- НЕ $host

  Write-Host "==============================="
  Write-Host "RUNNING BENCH FOR: $name"
  Write-Host "==============================="

  # 1) подняли сервис
  docker compose up -d $svc

  # 2) подождали прогрев
  Start-Sleep -Seconds 40

  # 3) удаляем прошлый репорт, если был
  $reportDir = Join-Path $outDir "report-$name"
  if (Test-Path $reportDir) {
    Remove-Item $reportDir -Recurse -Force
  }

  $jtl = "results-$name.jtl"
  $report = "report-$name"

  $hostArg = "-JHOST=$targetHost"
  $portArg = "-JPORT=8080"

  docker compose run --rm jmeter `
    $hostArg $portArg `
    -n -t plan2.jmx `
    -l $jtl -e -o $report


  # 5) стопаем сервис
  docker compose stop $svc

  Start-Sleep -Seconds 10
}

Write-Host "`nALL DONE!"
Write-Host "Results: perf/results-*.jtl"
Write-Host "Reports: perf/report-*"
