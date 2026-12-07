@echo off
rem 低碳校园资源循环流转系统：Windows 双击启动脚本
rem 依赖：已安装 JDK/JRE 8+ 且 java 在 PATH 中；已执行 mvn clean package
chcp 65001 >nul
cd /d "%~dp0"

set JAR=target\lowcarbon-campus-1.0.0.jar
if not exist "%JAR%" (
    echo [错误] 未找到 %JAR%
    echo         请先在当前目录执行：mvn clean package
    pause
    exit /b 1
)

start "" javaw -Dfile.encoding=UTF-8 -jar "%JAR%"
exit /b 0
