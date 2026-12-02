$RepoRoot = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$BackendDir = Join-Path $RepoRoot "apps\backend"
Set-Location $BackendDir

$BuiltWar = Join-Path $BackendDir "target\utecoffe-platform-1.0.0-SNAPSHOT.war"
$LocalWar = Join-Path $BackendDir "app.war"

if (Test-Path $BuiltWar) {
    & java -jar $BuiltWar --server.port=8080 --spring.profiles.active=local --server.tomcat.basedir=./tomcat-work
} elseif (Test-Path $LocalWar) {
    & java -jar $LocalWar --server.port=8080 --spring.profiles.active=local --server.tomcat.basedir=./tomcat-work
} else {
    & .\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
}
