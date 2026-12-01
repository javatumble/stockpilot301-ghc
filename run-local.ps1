<# Local helper: StockPilot - Vanilla + Spring REST 5.3
   -Action env     : set JAVA_HOME for this session only
   -Action build   : mvn clean package
   -Action deploy  : build + copy WAR into Tomcat webapps (default)
#>
param([ValidateSet('env', 'build', 'deploy')][string]$Action = 'deploy')

$env:JAVA_HOME = 'C:\softwaredistribution\fpacdev\java\java-21-openjdk-21.0.7.0.6-1.win.jdk.x86_64'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
java -version
if ($Action -eq 'env') { return }

mvn clean package -DskipTests
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if ($Action -eq 'deploy') {
    Copy-Item 'target\stockpilot-rest5.war' 'C:\softwaredistribution\base\apache-tomcat-9.0.12.tar\apache-tomcat-9.0.12\webapps\stockpilot-rest5.war' -Force
    Write-Host 'Deployed to C:\softwaredistribution\base\apache-tomcat-9.0.12.tar\apache-tomcat-9.0.12\webapps\stockpilot-rest5.war' -ForegroundColor Green
    Write-Host "Start Tomcat: & 'C:\softwaredistribution\base\apache-tomcat-9.0.12.tar\apache-tomcat-9.0.12\bin\startup.bat'" -ForegroundColor Yellow
    Write-Host 'Open: http://localhost:8080/stockpilot-rest5/' -ForegroundColor Cyan
}
