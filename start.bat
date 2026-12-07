@echo off
setlocal
chcp 936 >nul
title 健身房管理系统 - 启动器
color 0A
cd /d "%~dp0"

rem ---------- 选择兼容的 JDK（Tomcat 7 的 JSP 编译器不支持 JDK 12 及以上版本） ----------
set "ALT_JDK="
if exist "%USERPROFILE%\.jdks" (
    for /d %%d in ("%USERPROFILE%\.jdks\*11*") do if not defined ALT_JDK set "ALT_JDK=%%~d"
    for /d %%d in ("%USERPROFILE%\.jdks\*1.8*") do if not defined ALT_JDK set "ALT_JDK=%%~d"
)
if not defined ALT_JDK (
    for %%P in ("C:\Program Files\Java\jdk-11*" "C:\Program Files\Java\jdk1.8*" "C:\Program Files\Eclipse Adoptium\jdk-11*" "C:\Program Files\Eclipse Adoptium\jdk-8*" "C:\Program Files\Microsoft\jdk-11*") do (
        for /d %%d in (%%P) do if not defined ALT_JDK set "ALT_JDK=%%~d"
    )
)
if defined ALT_JDK (
    set "JAVA_HOME=%ALT_JDK%"
    set "PATH=%ALT_JDK%\bin;%PATH%"
    echo [信息] 使用兼容的 JDK：%ALT_JDK%
)

rem 启动端口，可通过参数覆盖：start.bat 8081
set "PORT=8080"
if not "%~1"=="" set "PORT=%~1"
set "APP_URL=http://localhost:%PORT%/gym/"

echo ============================================
echo    健身房管理系统 - 启动器
echo ============================================
echo.

rem ---------- 环境检查 ----------
where java >nul 2>&1
if errorlevel 1 (
    echo [错误] 未检测到 Java，请先安装 JDK 并配置 JAVA_HOME / PATH。
    goto :fail
)

where mvn >nul 2>&1
if errorlevel 1 (
    echo [错误] 未检测到 Maven，请确保已安装 Maven 并配置环境变量。
    goto :fail
)

if not exist "pom.xml" (
    echo [错误] 找不到 pom.xml，请确认 start.bat 与 pom.xml 位于同一目录。
    goto :fail
)

rem ---------- 端口检查 ----------
netstat -ano | findstr /c:":%PORT% " | findstr /c:"LISTENING" >nul
if not errorlevel 1 (
    echo [信息] %PORT% 端口已被占用，正在检查是否为本系统已经在运行...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $r = Invoke-WebRequest -Uri '%APP_URL%' -UseBasicParsing -TimeoutSec 5; if ($r.StatusCode -eq 200) { Start-Process '%APP_URL%'; exit 0 } } catch { }; exit 1"
    if not errorlevel 1 (
        echo [信息] 系统已经在运行，已在浏览器中打开：%APP_URL%
        timeout /t 3 >nul
        exit /b 0
    )
    echo [错误] %PORT% 端口被其他程序占用，无法启动 Tomcat。
    echo [提示] 查看占用进程：netstat -ano ^| findstr :%PORT%
    echo        结束占用进程：taskkill /PID 进程号 /F
    echo        或换一个端口启动：start.bat 8081
    goto :fail
)

rem ---------- 数据库配置提醒 ----------
powershell -NoProfile -ExecutionPolicy Bypass -Command "$p = 'src\main\resources\db.properties'; if (-not (Test-Path $p)) { exit 2 }; $m = @(Select-String -Path $p -Pattern '^\s*jdbc\.password\s*=\s*(.*)$'); if ($m.Count -eq 0) { exit 2 }; $v = $m[0].Matches[0].Groups[1].Value.Trim(); if ($v -eq '' -or $v -match '[^\x00-\x7F]' -or $v -match '^(?i)(password|changeme|your_password|xxx+)$') { exit 1 }; exit 0"
if errorlevel 2 (
    echo [警告] 未找到 src\main\resources\db.properties，请先配置数据库连接信息。
    echo.
    goto :db_ok
)
if errorlevel 1 (
    echo [警告] src\main\resources\db.properties 中的数据库密码为空或仍是占位符，
    echo        请先按 README 初始化数据库并填写正确的库名、账号、密码，否则无法登录。
    echo.
)
:db_ok

echo [信息] 正在启动内嵌 Tomcat（首次启动需要下载依赖，可能需要几分钟）...
echo [信息] 启动完成后会自动打开浏览器；按 Ctrl+C 可停止服务。
echo.

rem 后台轮询，等服务真正可用后再打开浏览器（最多等待约 3 分钟）
start "gym-open-browser" /min powershell -NoProfile -ExecutionPolicy Bypass -Command "$u = '%APP_URL%'; for ($i = 0; $i -lt 180; $i++) { try { $r = Invoke-WebRequest -Uri $u -UseBasicParsing -TimeoutSec 2; if ($r.StatusCode -eq 200) { Start-Process $u; break } } catch { }; Start-Sleep -Seconds 1 }"

rem 必须使用 call，否则 mvn.cmd 结束后本脚本会直接退出，窗口闪退看不到错误
call mvn tomcat7:run -Dmaven.tomcat.port=%PORT%

echo.
echo [信息] Tomcat 已停止。
echo [提示] 如果上面出现 [ERROR] 或异常堆栈，请按提示排查后重新运行本脚本。
pause
exit /b 0

:fail
echo.
echo [信息] 启动未完成，请根据上面的提示处理后重试。
pause
exit /b 1
