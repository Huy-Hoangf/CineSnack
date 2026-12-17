param(
    [string]$Server = '.\SQLEXPRESS',
    [Parameter(Mandatory=$true)][string]$Database,
    [switch]$SchemaOnly
)
$ErrorActionPreference = 'Stop'
if ($Database -notmatch '^CineSnack_Test_[A-Za-z0-9_]+$') { throw 'Only CineSnack_Test_* databases are allowed' }
$goc = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$ketNoi = [System.Data.SqlClient.SqlConnection]::new("Server=$Server;Database=master;Integrated Security=True;TrustServerCertificate=True")
$tenDangNhap = 'CineSnack_Test_' + [Guid]::NewGuid().ToString('N')
$matKhau = [Guid]::NewGuid().ToString('N') + '!aA9'
$daTaoLogin = $false
function ChaySql([string]$sql) {
    $lenh = $ketNoi.CreateCommand()
    $lenh.CommandTimeout = 120
    $lenh.CommandText = $sql
    try { return $lenh.ExecuteScalar() } finally { $lenh.Dispose() }
}
function DauVanTay {
    ChaySql @'
DECLARE @sql NVARCHAR(MAX)=N'',@ketQua NVARCHAR(MAX)=N'';
SELECT @sql=@sql+N'SELECT @ketQua=@ketQua+N'''+REPLACE(name,'''','''''')+N':''+CONVERT(VARCHAR(30),COUNT_BIG(*))+N'':''+COALESCE(CONVERT(VARCHAR(30),CHECKSUM_AGG(BINARY_CHECKSUM(*))),''NULL'')+N'';'' FROM dbo.'+QUOTENAME(name)+N';'
FROM sys.tables WHERE is_ms_shipped=0 ORDER BY name;
EXEC sp_executesql @sql,N'@ketQua NVARCHAR(MAX) OUTPUT',@ketQua OUTPUT;
SELECT @ketQua;
'@
}
try {
    $ketNoi.Open()
    $sql = [IO.File]::ReadAllText((Join-Path $goc 'database/cinesnack.sql'))
    $sql = $sql.Replace('[CineSnack]',"[$Database]")
    $sql = [regex]::Replace($sql,"(?i)DB_ID\s*\(\s*N'CineSnack'\s*\)","DB_ID(N'$Database')")
    $sql = [regex]::Replace($sql,'(?im)^\s*USE\s+CineSnack\s*;',"USE [$Database];")
    if ($sql -match "(?i)DB_ID\s*\(\s*N'CineSnack'\s*\)|\bUSE\s+\[?CineSnack\]?\s*;|\bCREATE\s+DATABASE\s+\[?CineSnack\]?(?:\s|;)") {
        throw 'SQL still references the application database; refusing to execute test setup'
    }
    if ([DBNull]::Value.Equals((ChaySql "SELECT DB_ID(N'$Database')"))) {
        foreach ($batch in [regex]::Split($sql,'(?im)^\s*GO\s*$')) {
            if ($batch.Trim()) { [void](ChaySql $batch) }
        }
        Write-Output 'PASS: new isolated schema and basic seed'
    }
    [void](ChaySql "USE [$Database];")
    if ((ChaySql 'SELECT DB_NAME()') -ne $Database) { throw 'Database mismatch' }
    $truoc = DauVanTay
    $thuMuc = ChaySql "SELECT CONVERT(NVARCHAR(4000),SERVERPROPERTY('InstanceDefaultBackupPath'))"
    $tepBackup = Join-Path $thuMuc ($Database + '_' + [Guid]::NewGuid().ToString('N') + '.bak')
    [void](ChaySql "BACKUP DATABASE [$Database] TO DISK=N'$($tepBackup.Replace("'","''"))' WITH COPY_ONLY, CHECKSUM")
    [void](ChaySql "RESTORE VERIFYONLY FROM DISK=N'$($tepBackup.Replace("'","''"))' WITH CHECKSUM")
    Write-Output 'PASS: isolated test DB backup and verification'
    for ($lan=1; $lan -le 2; $lan++) {
        foreach ($batch in [regex]::Split($sql,'(?im)^\s*GO\s*$')) {
            if ($batch.Trim()) { [void](ChaySql $batch) }
        }
        if ((DauVanTay) -ne $truoc) { throw "Business data changed on schema rerun $lan" }
        Write-Output "PASS: schema rerun $lan preserved every table row count/checksum"
    }
    if ($SchemaOnly) { Write-Output 'PASS: schema checks only; integration tests not requested'; return }
    [void](ChaySql "USE master; CREATE LOGIN [$tenDangNhap] WITH PASSWORD=N'$matKhau',CHECK_POLICY=ON; USE [$Database]; CREATE USER [$tenDangNhap] FOR LOGIN [$tenDangNhap]; ALTER ROLE db_owner ADD MEMBER [$tenDangNhap];")
    $daTaoLogin = $true
    $env:CINESNACK_TEST_DB_URL = "jdbc:sqlserver://localhost:1433;databaseName=$Database;encrypt=true;trustServerCertificate=true"
    $env:CINESNACK_TEST_DB_USER = $tenDangNhap
    $env:CINESNACK_TEST_DB_PASSWORD = $matKhau
    Push-Location $goc
    try {
        # cmd redirection avoids treating the JVM's stderr warning as a terminating
        # PowerShell 5 error; Maven's exit code remains authoritative.
        & cmd /c 'mvn -Dtest=ThanhToanSqlServerTichHop,QuanLyBapNuocSqlServerTichHop,KhoiPhucHttpSqlServerTichHop test > target\sqlserver-integration.log 2>&1'
        if ($LASTEXITCODE -ne 0) { throw 'SQL Server integration failed; see target/sqlserver-integration.log' }
        Write-Output 'PASS: SQL Server integration tests executed (see log for counts)'
    } finally { Pop-Location }
} finally {
    if ($ketNoi.State -eq 'Open' -and $daTaoLogin) {
        [void](ChaySql "USE [$Database]; IF USER_ID(N'$tenDangNhap') IS NOT NULL DROP USER [$tenDangNhap]; USE master; IF SUSER_ID(N'$tenDangNhap') IS NOT NULL DROP LOGIN [$tenDangNhap];")
    }
    $ketNoi.Dispose()
    Remove-Item Env:CINESNACK_TEST_DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:CINESNACK_TEST_DB_USER -ErrorAction SilentlyContinue
    Remove-Item Env:CINESNACK_TEST_DB_URL -ErrorAction SilentlyContinue
}
