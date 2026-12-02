$keepHtml = $args -contains "-KeepHtml"
$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$markdownPath = Join-Path $PSScriptRoot "SDAMS_Final_Code_Analysis.md"
$pdfPath = Join-Path $repoRoot "SDAMS_Final_Code_Analysis.pdf"
$edgeCandidates = @(
    "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe",
    "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe"
)
$edgePath = $edgeCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $edgePath) {
    throw "Microsoft Edge is required to render the code-analysis PDF."
}

function Convert-InlineMarkdown([string] $text) {
    $encoded = [System.Net.WebUtility]::HtmlEncode($text)
    $encoded = [regex]::Replace($encoded, '\*\*(.+?)\*\*', '<strong>$1</strong>')
    $encoded = [regex]::Replace($encoded, '`([^`]+)`', '<code>$1</code>')
    return $encoded
}

$lines = Get-Content -LiteralPath $markdownPath -Encoding UTF8
$html = New-Object System.Text.StringBuilder
$index = 0
$insideCode = $false
$insideList = $false
$firstHeadingSkipped = $false

while ($index -lt $lines.Count) {
    $line = $lines[$index]
    if ($line -match '^\s*```') {
        if ($insideList) {
            [void]$html.AppendLine("</ul>")
            $insideList = $false
        }
        if ($insideCode) {
            [void]$html.AppendLine("</code></pre>")
        } else {
            [void]$html.AppendLine("<pre><code>")
        }
        $insideCode = -not $insideCode
        $index++
        continue
    }

    if ($insideCode) {
        [void]$html.AppendLine([System.Net.WebUtility]::HtmlEncode($line))
        $index++
        continue
    }

    if ($line -match '^\s*\|') {
        if ($insideList) {
            [void]$html.AppendLine("</ul>")
            $insideList = $false
        }
        $tableRows = New-Object System.Collections.Generic.List[string]
        while ($index -lt $lines.Count -and $lines[$index] -match '^\s*\|') {
            $tableRows.Add($lines[$index])
            $index++
        }
        [void]$html.AppendLine("<table><tbody>")
        $rowNumber = 0
        foreach ($tableRow in $tableRows) {
            if ($tableRow -match '^\s*\|[\s:|-]+\|\s*$') {
                continue
            }
            $cells = $tableRow.Trim().Trim('|').Split('|')
            $tag = if ($rowNumber -eq 0) { "th" } else { "td" }
            [void]$html.AppendLine("<tr>")
            foreach ($cell in $cells) {
                [void]$html.AppendLine("<$tag>$(Convert-InlineMarkdown $cell.Trim())</$tag>")
            }
            [void]$html.AppendLine("</tr>")
            $rowNumber++
        }
        [void]$html.AppendLine("</tbody></table>")
        continue
    }

    if ($line -match '^\s*[-*]\s+') {
        if (-not $insideList) {
            [void]$html.AppendLine("<ul>")
            $insideList = $true
        }
        $item = [regex]::Replace($line, '^\s*[-*]\s+', '')
        [void]$html.AppendLine("<li>$(Convert-InlineMarkdown $item)</li>")
        $index++
        continue
    } elseif ($insideList) {
        [void]$html.AppendLine("</ul>")
        $insideList = $false
    }

    if ($line -match '^#\s+SDAMS Final Code Analysis' -and -not $firstHeadingSkipped) {
        $firstHeadingSkipped = $true
        $index++
        continue
    }
    if ($line -match '^(#{1,6})\s+(.+)$') {
        $level = $Matches[1].Length
        $heading = Convert-InlineMarkdown $Matches[2]
        [void]$html.AppendLine("<h$level>$heading</h$level>")
    } elseif ($line -match '^\s*---+\s*$') {
        [void]$html.AppendLine("<hr>")
    } elseif ($line -match '^\s*&gt;') {
        [void]$html.AppendLine("<blockquote>$(Convert-InlineMarkdown ($line -replace '^\s*&gt;\s*', ''))</blockquote>")
    } elseif (-not [string]::IsNullOrWhiteSpace($line)) {
        [void]$html.AppendLine("<p>$(Convert-InlineMarkdown $line)</p>")
    }
    $index++
}

if ($insideList) {
    [void]$html.AppendLine("</ul>")
}
if ($insideCode) {
    [void]$html.AppendLine("</code></pre>")
}

$document = @"
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>SDAMS Final Code Analysis</title>
<style>
@page { size: A4; margin: 18mm 16mm 18mm 16mm; @bottom-right { content: "Page " counter(page); color: #64748b; font: 9pt Arial; } }
* { box-sizing: border-box; }
body { color: #172033; font: 10pt/1.48 Arial, sans-serif; }
.cover { height: 245mm; display: flex; flex-direction: column; justify-content: center; page-break-after: always; border-top: 8px solid #2563eb; padding: 18mm; background: #f8fafc; }
.cover h1 { color: #0f172a; font-size: 30pt; line-height: 1.15; margin: 0 0 14pt; }
.cover p { color: #475569; font-size: 13pt; margin: 4pt 0; }
.cover .accent { color: #2563eb; font-size: 12pt; font-weight: bold; letter-spacing: 1px; }
h1, h2, h3, h4 { color: #0f172a; page-break-after: avoid; line-height: 1.25; }
h1 { font-size: 20pt; border-bottom: 2px solid #2563eb; padding-bottom: 6pt; margin: 20pt 0 10pt; }
h2 { font-size: 15pt; border-bottom: 1px solid #cbd5e1; padding-bottom: 4pt; margin: 18pt 0 8pt; }
h3 { font-size: 12pt; margin: 14pt 0 6pt; }
p { margin: 5pt 0 8pt; }
table { border-collapse: collapse; width: 100%; margin: 8pt 0 13pt; font-size: 8.5pt; page-break-inside: auto; }
thead { display: table-header-group; }
tr { page-break-inside: avoid; }
th { background: #1e3a8a; color: white; text-align: left; }
th, td { border: 1px solid #cbd5e1; padding: 5pt 6pt; vertical-align: top; }
tr:nth-child(even) td { background: #f1f5f9; }
ul { margin: 4pt 0 10pt; padding-left: 19pt; }
li { margin: 3pt 0; }
blockquote { border-left: 3px solid #2563eb; color: #334155; margin: 10pt 0; padding: 4pt 10pt; background: #eff6ff; }
pre { background: #0f172a; color: #e2e8f0; padding: 10pt; white-space: pre-wrap; font: 8pt/1.35 Consolas, monospace; page-break-inside: avoid; }
code { color: #1d4ed8; font: 8.5pt Consolas, monospace; }
pre code { color: inherit; }
hr { border: 0; border-top: 1px solid #cbd5e1; margin: 12pt 0; }
</style>
</head>
<body>
<section class="cover">
<p class="accent">UNIVERSITY PROJECT | SOURCE ANALYSIS</p>
<h1>SDAMS Final Code Analysis</h1>
<p>Self Defence Academy Management System</p>
<p>Object Oriented Development with Java</p>
<p>Repository: greenpandas/SDAMS</p>
<p>Assessment snapshot: 2 December 2026</p>
<p>Verification: Ant build passed; login-window startup checked; role workflows not run</p>
</section>
$($html.ToString())
</body>
</html>
"@

$temporaryHtml = Join-Path ([System.IO.Path]::GetTempPath()) "sdams-code-analysis.html"
$profilePath = Join-Path ([System.IO.Path]::GetTempPath()) ("sdams-edge-" + [guid]::NewGuid().ToString("N"))
[System.IO.File]::WriteAllText($temporaryHtml, $document, [System.Text.Encoding]::UTF8)
try {
    $edgeProcess = Start-Process -FilePath $edgePath -ArgumentList @(
        "--headless",
        "--disable-gpu",
        "--no-pdf-header-footer",
        "--user-data-dir=$profilePath",
        "--print-to-pdf=$pdfPath",
        ([System.Uri]::new($temporaryHtml).AbsoluteUri)
    ) -PassThru -Wait
    if ($edgeProcess.ExitCode -ne 0 -or -not (Test-Path $pdfPath)) {
        throw "Edge did not produce the requested PDF."
    }
} finally {
    if (-not $keepHtml) {
        Remove-Item -LiteralPath $temporaryHtml -Force -ErrorAction SilentlyContinue
    }
    if (Test-Path $profilePath) {
        Remove-Item -LiteralPath $profilePath -Recurse -Force -ErrorAction SilentlyContinue
    }
}

Write-Output "Generated $pdfPath"
if ($keepHtml) {
    Write-Output "Retained preview source $temporaryHtml"
}
