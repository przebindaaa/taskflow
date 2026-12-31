# TASKFLOW - RAPORT TESTOW AUTOMATYCZNYCH

$ErrorActionPreference = "Stop"

# Katalog projektu to folder,w ktorym zapisano ten skrypt.

$projectPath = $PSScriptRoot

$reportsPath = Join-Path `
    $projectPath "target\surefire-reports"

$outputPath = Join-Path `
    $projectPath "PODSUMOWANIE_TESTOW.md"

Write-Host ""
Write-Host "======================================"
Write-Host " TASKFLOW - PODSUMOWANIE TESTOW"
Write-Host "======================================"
Write-Host ""

# SPRAWDZANIE RAPORTOW

if (-not (Test-Path $reportsPath)) {

    Write-Host "Nie znaleziono raportow Maven." `
        -ForegroundColor Red

    Write-Host "Najpierw uruchom:"
    Write-Host ".\mvnw.cmd clean test"

    exit 1
}

$files = @(
    Get-ChildItem `
        -LiteralPath $reportsPath `
        -Filter "TEST-*.xml" `
        -File
)

if ($files.Count -eq 0) {

    Write-Host "Nie znaleziono raportow XML." `
        -ForegroundColor Red

    exit 1
}

# ODCZYT RAPORTOW XML


$results = @()

foreach ($file in $files) {

    [xml]$xml = Get-Content `
        -LiteralPath $file.FullName `
        -Raw

    $suite = $xml.DocumentElement

    if ($suite.LocalName -ne "testsuite") {
        continue
    }

    $name = $suite.GetAttribute("name")

    $tests = [int]$suite.GetAttribute("tests")
    $failures = [int]$suite.GetAttribute("failures")
    $errors = [int]$suite.GetAttribute("errors")
    $skipped = [int]$suite.GetAttribute("skipped")

    $result = [PSCustomObject]@{
        Name = $name
        Tests = $tests
        Failures = $failures
        Errors = $errors
        Skipped = $skipped
    }

    $results += $result
}

if ($results.Count -eq 0) {

    Write-Host "Brak poprawnych raportow testowych." `
        -ForegroundColor Red

    exit 1
}

# PODSUMOWANIE LICZBOWE

$totalTests = (
    $results | Measure-Object -Property Tests -Sum
).Sum

$totalFailures = (
    $results | Measure-Object -Property Failures -Sum
).Sum

$totalErrors = (
    $results | Measure-Object -Property Errors -Sum
).Sum

$totalSkipped = (
    $results | Measure-Object -Property Skipped -Sum
).Sum

$totalPassed = $totalTests `
    - $totalFailures `
    - $totalErrors `
    - $totalSkipped

$classesCount = $results.Count

# WYSWIETLANIE WYNIKOW

Write-Host "Liczba klas testowych: $classesCount"
Write-Host "Liczba wszystkich testow: $totalTests"
Write-Host "Zaliczone testy: $totalPassed"
Write-Host "Niepowodzenia: $totalFailures"
Write-Host "Bledy: $totalErrors"
Write-Host "Pominiete testy: $totalSkipped"

Write-Host ""

$results |
    Sort-Object Name |
    Format-Table Name, Tests, Failures, Errors, Skipped `
        -AutoSize

# GENEROWANIE RAPORTU MARKDOWN

$date = Get-Date -Format "dd.MM.yyyy HH:mm"

$lines = @(
    "# TaskFlow - podsumowanie testow automatycznych"
    ""
    "**Data raportu:** $date"
    ""
    "## 1. Wyniki zbiorcze"
    ""
    "| Metryka | Wynik |"
    "|---|---:|"
    "| Klasy testowe | $classesCount |"
    "| Wszystkie testy | $totalTests |"
    "| Zaliczone testy | $totalPassed |"
    "| Niepowodzenia | $totalFailures |"
    "| Bledy | $totalErrors |"
    "| Pominiete testy | $totalSkipped |"
    ""
    "## 2. Wyniki poszczegolnych klas"
    ""
    "| Klasa testowa | Testy | Niepowodzenia | Bledy | Pominiete |"
    "|---|---:|---:|---:|---:|"
)

foreach ($result in ($results | Sort-Object Name)) {

    $lines += (
        "| " + $result.Name +
        " | " + $result.Tests +
        " | " + $result.Failures +
        " | " + $result.Errors +
        " | " + $result.Skipped +
        " |"
    )
}

$lines += ""
$lines += "## 3. Metodyka"
$lines += ""
$lines += "Wyniki pobrano z raportow Maven Surefire."
$lines += ""
$lines += "W projekcie wykorzystano JUnit, Mockito, MockMvc i Spring Security Test."
$lines += ""
$lines += "Raport zawiera wyniki testow wykonanych przez Maven."
$lines += "Nie stanowi pomiaru procentowego pokrycia kodu."
$lines += ""
$lines += "## 4. Zrodlo"
$lines += ""
$lines += "Opracowanie wlasne na podstawie plikow"
$lines += "target/surefire-reports/TEST-*.xml."

$content = $lines -join [Environment]::NewLine

# Zapis UTF-8 bez BOM.
$encoding = New-Object System.Text.UTF8Encoding($false)

[System.IO.File]::WriteAllText(
    $outputPath,
    $content,
    $encoding
)

Write-Host ""
Write-Host "Raport zostal zapisany:" `
    -ForegroundColor Green

Write-Host $outputPath

if ($totalFailures -gt 0 -or $totalErrors -gt 0) {

    Write-Host ""
    Write-Host "UWAGA: W raportach wystepuja nieudane testy." `
        -ForegroundColor Red

    exit 1
}

Write-Host ""
Write-Host "Brak niepowodzen i bledow testow." `
    -ForegroundColor Green
