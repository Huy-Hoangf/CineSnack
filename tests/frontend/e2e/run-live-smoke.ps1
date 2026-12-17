param([string]$Server='.\SQLEXPRESS', [Parameter(Mandatory=$true)][string]$Database, [int]$Port=18089, [switch]$FrontendIntegration)
$ErrorActionPreference='Stop'
if($Database -notmatch '^CineSnack_Test_[A-Za-z0-9_]+$'){throw 'Only isolated test databases are permitted'}
$goc=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../..'))
$jar=Join-Path $goc 'target/cinesnack-0.0.1-SNAPSHOT.jar'
if(!(Test-Path $jar)){throw 'Run mvn -DskipTests package first'}
$ketNoi=[System.Data.SqlClient.SqlConnection]::new("Server=$Server;Database=$Database;Integrated Security=True;TrustServerCertificate=True")
$tenDangNhap='CineSnack_Test_'+[Guid]::NewGuid().ToString('N')
$matKhau=[Guid]::NewGuid().ToString('N')+'!Aa9'
$tienTo=[Guid]::NewGuid().ToString('N')
$tienTrinh=$null
$daTao=$false
$cacBien=@('SPRING_APPLICATION_JSON','CINESNACK_E2E_BASE_URL','CINESNACK_E2E_PASSWORD','CINESNACK_E2E_CUSTOMER_EMAIL','CINESNACK_E2E_STAFF_EMAIL','CINESNACK_E2E_ADMIN_EMAIL','NODE_PATH','CINESNACK_LIVE_URL','CINESNACK_TEST_FIXTURE_DATABASE','CINESNACK_FIXTURE_FILE')
$giaTriCu=@{}
foreach($ten in $cacBien){$giaTriCu[$ten]=[Environment]::GetEnvironmentVariable($ten,'Process')}
function ChaySql([string]$sql){$lenh=$ketNoi.CreateCommand();$lenh.CommandText=$sql;try{return $lenh.ExecuteScalar()}finally{$lenh.Dispose()}}
try{
    $ketNoi.Open()
    if((ChaySql 'SELECT DB_NAME()') -ne $Database){throw 'Wrong database'}
    [void](ChaySql "IF NOT EXISTS(SELECT 1 FROM SAN_PHAM WHERE trang_thai='HOAT_DONG') INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) VALUES(N'Live E2E test product','BAP',59000,'HOAT_DONG');")
    [void](ChaySql "USE master; CREATE LOGIN [$tenDangNhap] WITH PASSWORD=N'$matKhau',CHECK_POLICY=ON; USE [$Database]; CREATE USER [$tenDangNhap] FOR LOGIN [$tenDangNhap]; ALTER ROLE db_owner ADD MEMBER [$tenDangNhap];")
    $daTao=$true
    $env:SPRING_APPLICATION_JSON=@{
        'server.port'=$Port;'server.address'='127.0.0.1';
        'spring.datasource.url'="jdbc:sqlserver://localhost:1433;databaseName=$Database;encrypt=true;trustServerCertificate=true";
        'spring.datasource.username'=$tenDangNhap;'spring.datasource.password'=$matKhau;
        'mail.gmail.client-id'='';'mail.gmail.client-secret'='';'mail.gmail.refresh-token'='';'mail.gmail.sender-email'='';'mail.gmail.preflight-on-startup'=$false;
        'security.guest-link-secret'=[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([Guid]::NewGuid().ToString('N')));
        'payment.sepay.webhook-secret'=[Guid]::NewGuid().ToString('N');'payment.qr.account-no'='0000000000';'payment.qr.bank-id'='970407';
        'app.public-base-url'="http://127.0.0.1:$Port"
    }|ConvertTo-Json -Compress
    $tienTrinh=Start-Process -FilePath (Get-Command java).Source -ArgumentList @('-jar',$jar) -WorkingDirectory $goc -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $goc 'target/e2e-server.log') -RedirectStandardError (Join-Path $goc 'target/e2e-server-error.log')
    $env:CINESNACK_E2E_BASE_URL="http://127.0.0.1:$Port"
    $sanSang=$false
    for($lan=0;$lan -lt 120;$lan++){
        try{[void](Invoke-RestMethod "$env:CINESNACK_E2E_BASE_URL/api/csrf");$sanSang=$true;break}catch{if($tienTrinh.HasExited){throw 'Test app exited; inspect redacted server log'};Start-Sleep -Milliseconds 250}
    }
    if(!$sanSang){throw 'Test app did not start'}
    $env:CINESNACK_E2E_PASSWORD=[Guid]::NewGuid().ToString('N')+'!Aa9'
    $env:CINESNACK_E2E_CUSTOMER_EMAIL="customer-$tienTo@example.test"
    $env:CINESNACK_E2E_STAFF_EMAIL="staff-$tienTo@example.test"
    $env:CINESNACK_E2E_ADMIN_EMAIL="admin-$tienTo@example.test"
    foreach($ten in @('CUSTOMER','STAFF','ADMIN')){
        $email=[Environment]::GetEnvironmentVariable("CINESNACK_E2E_${ten}_EMAIL",'Process')
        $phien=New-Object Microsoft.PowerShell.Commands.WebRequestSession
        $csrf=Invoke-RestMethod "$env:CINESNACK_E2E_BASE_URL/api/csrf" -WebSession $phien
        $headers=@{};$headers[$csrf.headerName]=$csrf.token
        $body=@{hoTen="Test $ten";email=$email;matKhau=$env:CINESNACK_E2E_PASSWORD}|ConvertTo-Json
        [void](Invoke-WebRequest "$env:CINESNACK_E2E_BASE_URL/api/auth/register" -Method Post -WebSession $phien -Headers $headers -ContentType 'application/json' -Body $body -UseBasicParsing)
        if($ten -ne 'CUSTOMER'){
            $vaiTro=if($ten -eq 'ADMIN'){'QUAN_TRI'}else{'NHAN_VIEN'}
            [void](ChaySql "UPDATE NGUOI_DUNG SET vai_tro='$vaiTro' WHERE email='$email'")
        }
    }
    $env:NODE_PATH=Join-Path $env:TEMP 'cinesnack-browser-tests/node_modules'
    if ($FrontendIntegration) {
        $env:CINESNACK_LIVE_URL=$env:CINESNACK_E2E_BASE_URL
        $env:CINESNACK_TEST_FIXTURE_DATABASE=$Database
        $env:CINESNACK_FIXTURE_FILE=Join-Path $goc 'target/frontend-fixture.json'
        Push-Location $goc
        try {
            & cmd /c 'node tests/frontend/integration/chuan-bi-du-lieu.cjs > target/frontend-fixture.log 2>&1'
            if($LASTEXITCODE -ne 0){throw 'Frontend fixture failed; see target/frontend-fixture.log'}
            & cmd /c 'node --test tests/frontend/integration/accounts.test.cjs tests/frontend/integration/catalog.test.cjs > target/frontend-live-integration.log 2>&1'
            if($LASTEXITCODE -ne 0){throw 'Frontend live integration failed; see target/frontend-live-integration.log'}
            Write-Output 'PASS: six frontend integration tests executed against isolated test app'
        } finally { Pop-Location }
    }
    Push-Location $goc
    try{& cmd /c 'node --test --test-concurrency=1 tests/frontend/e2e/live-smoke.cjs > target\live-e2e.log 2>&1';if($LASTEXITCODE -ne 0){throw 'Live E2E failed; see target/live-e2e.log'}}finally{Pop-Location}
    Write-Output 'PASS: live browser/backend/SQL Server smoke (four roles; no external mail or payments)'
}finally{
    if($tienTrinh -and !$tienTrinh.HasExited){
        # java.exe may be a Windows launcher that starts a child JVM.
        & cmd /c "taskkill /PID $($tienTrinh.Id) /T /F >nul 2>&1"
        $tienTrinh.WaitForExit(5000) | Out-Null
    }
    try {
        if($daTao -and $ketNoi.State -eq 'Open'){
            # Chỉ thu hồi login ngẫu nhiên do chính lượt test này tạo.
            # SQL Server có thể chưa nhận đóng kết nối ngay khi JVM kết thúc.
            [void](ChaySql "USE master; ALTER LOGIN [$tenDangNhap] DISABLE;")
            for($lanDon=0;$lanDon -lt 20;$lanDon++){
                $soPhien=ChaySql "SELECT COUNT(*) FROM sys.dm_exec_sessions WHERE login_name=N'$tenDangNhap'"
                if($soPhien -eq 0){break}
                Start-Sleep -Milliseconds 250
            }
            [void](ChaySql "DECLARE @maPhien INT,@lenh NVARCHAR(40);
                DECLARE phienTest CURSOR LOCAL FAST_FORWARD FOR
                    SELECT session_id FROM sys.dm_exec_sessions WHERE login_name=N'$tenDangNhap' AND session_id<>@@SPID;
                OPEN phienTest; FETCH NEXT FROM phienTest INTO @maPhien;
                WHILE @@FETCH_STATUS=0 BEGIN
                    SET @lenh=N'KILL '+CONVERT(NVARCHAR(12),@maPhien); EXEC(@lenh);
                    FETCH NEXT FROM phienTest INTO @maPhien;
                END; CLOSE phienTest; DEALLOCATE phienTest;
                USE [$Database]; IF USER_ID(N'$tenDangNhap') IS NOT NULL DROP USER [$tenDangNhap];
                USE master; IF SUSER_ID(N'$tenDangNhap') IS NOT NULL DROP LOGIN [$tenDangNhap];")
        }
    } finally {
        $ketNoi.Dispose()
        foreach($ten in $cacBien){[Environment]::SetEnvironmentVariable($ten,$giaTriCu[$ten],'Process')}
    }
}
