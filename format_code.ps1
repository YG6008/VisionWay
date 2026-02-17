# Java代码格式化脚本
# 格式化所有Java文件，确保自动换行和代码整洁

$javaFiles = Get-ChildItem -Path "app\src\main\java" -Recurse -Filter "*.java"
$totalFiles = $javaFiles.Count
$processedFiles = 0

Write-Host "开始格式化 $totalFiles 个Java文件..."

foreach ($file in $javaFiles) {
    $processedFiles++
    Write-Host "[$processedFiles/$totalFiles] 处理: $($file.Name)"
    
    $content = Get-Content -Path $file.FullName -Raw -Encoding UTF8
    $lines = $content -split "`n"
    $formattedLines = @()
    
    foreach ($line in $lines) {
        $trimmedLine = $line.TrimEnd()
        
        # 如果行长度超过120字符，尝试在合适的位置换行
        if ($trimmedLine.Length -gt 120 -and -not $trimmedLine.StartsWith("//") -and -not $trimmedLine.StartsWith("*")) {
            # 尝试在逗号、分号、运算符后换行
            if ($trimmedLine -match "(.{0,100})([,;]|&&|\|\||\+|\-|\*|/|\?|:)\s*(.+)$") {
                $formattedLines += $matches[1] + $matches[2]
                $formattedLines += "                        " + $matches[3].TrimStart()
            } else {
                $formattedLines += $trimmedLine
            }
        } else {
            $formattedLines += $trimmedLine
        }
    }
    
    # 保存格式化后的内容
    $formattedContent = $formattedLines -join "`n"
    Set-Content -Path $file.FullName -Value $formattedContent -Encoding UTF8 -NoNewline
}

Write-Host "格式化完成！已处理 $processedFiles 个文件。"
