$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;" + $env:PATH
Set-Location "D:\A - Học Tập\Lập Trình Web\Đ.Án\apps\backend"
& "C:\Users\PC HP\apache-maven-3.10.0\bin\mvn.cmd" test
