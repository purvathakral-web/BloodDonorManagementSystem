$ErrorActionPreference = "Stop"

New-Item -ItemType Directory -Force -Path "out" | Out-Null
New-Item -ItemType Directory -Force -Path "out-test" | Out-Null

$sources = Get-ChildItem -Path "src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
javac -cp "lib\mysql-connector-j-9.7.0.jar" -d out $sources

$m2 = "$env:USERPROFILE\.m2\repository"
$junitJars = @(
    "$m2\org\junit\jupiter\junit-jupiter-api\5.11.0\junit-jupiter-api-5.11.0.jar",
    "$m2\org\junit\platform\junit-platform-commons\1.11.0\junit-platform-commons-1.11.0.jar",
    "$m2\org\opentest4j\opentest4j\1.3.0\opentest4j-1.3.0.jar",
    "$m2\org\apiguardian\apiguardian-api\1.1.2\apiguardian-api-1.1.2.jar"
)

foreach ($jar in $junitJars) {
    if (-not (Test-Path $jar)) {
        Write-Error "Missing JUnit 5 JAR: $jar. Run 'mvn test' with internet once or add JUnit 5 JARs to lib/."
    }
}

$cp = "out;lib\mysql-connector-j-9.7.0.jar;" + ($junitJars -join ";")
$testSources = Get-ChildItem -Path "test" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
javac -cp $cp -d out-test $testSources

java -cp "out-test;$cp" runner.JUnit5ConsoleRunner
