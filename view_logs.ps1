# AI对话日志查看脚本
# 使用方法：在PowerShell中运行 .\view_logs.ps1

Write-Host "正在查看AI对话相关日志..." -ForegroundColor Green
Write-Host "按 Ctrl+C 停止查看" -ForegroundColor Yellow
Write-Host ""

# 过滤AiChatActivity和AiChatManager的日志
adb logcat -s AiChatActivity:D AiChatManager:D *:S
