#Requires -Version 5.1
# 本参考脚本针对 Windows PowerShell 5.1 编写，不保证 macOS 或 Linux 兼容性。
# 运行项目无需依赖本脚本。本脚本锁定当前 SQL 的字节哈希，注释变更也需要核对后更新基准。
[CmdletBinding()]
param(
    [ValidatePattern('\A[A-Za-z0-9_-]+\z')]
    [string]$LoginPath = 'm6-test'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$repo = Split-Path -Parent $PSScriptRoot
$utf8 = [System.Text.UTF8Encoding]::new($false, $true)
$database = 'senzhi_m6_tmp_' + [guid]::NewGuid().ToString('N')
$databaseCreated = $false
$tempDir = $null
$completed = 0
$failure = $null
$testNames = @('First initialization', 'Non-demo data and reference protection', 'Transaction rollback')
$tables = @('post', 'post_comment', 'post_like', 'report_record', 'content_review')

function Assert-True {
    param([bool]$Condition, [string]$Message)
    if (!$Condition) { throw $Message }
}

function Read-PinnedSql {
    param([string]$File, [string]$ExpectedHash)
    $bytes = [System.IO.File]::ReadAllBytes($File)
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        $hash = [System.BitConverter]::ToString($sha.ComputeHash($bytes)).Replace('-', '')
    } finally {
        $sha.Dispose()
    }
    Assert-True ($hash -ceq $ExpectedHash) ("Pending SQL differs from the reviewed version: " + (Split-Path -Leaf $File))
    return $utf8.GetString($bytes)
}

function Invoke-MySql {
    param([string]$Sql, [switch]$WithoutDatabase)

    $start = [System.Diagnostics.ProcessStartInfo]::new($mysql)
    $start.UseShellExecute = $false
    $start.CreateNoWindow = $true
    $start.RedirectStandardInput = $true
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $start.StandardOutputEncoding = $utf8
    $start.StandardErrorEncoding = $utf8
    $start.EnvironmentVariables.Remove('MYSQL_PWD')

    # .NET Framework accepts a command-line string. All tokens are ASCII and need no quoting.
    $arguments = @('--no-defaults', "--login-path=$LoginPath", '--protocol=TCP', '--host=127.0.0.1',
                   '--port=3307', '--default-character-set=utf8mb4', '--skip-reconnect',
                   '--connect-timeout=5', '--batch', '--raw', '--skip-column-names')
    if (!$WithoutDatabase) {
        Assert-True ($databaseCreated -and $database -cmatch '\Asenzhi_m6_tmp_[0-9a-f]{32}\z') 'Unsafe database selection.'
        $arguments += "--database=$database"
    }
    foreach ($argument in $arguments) {
        Assert-True ($argument -cmatch '\A--[A-Za-z0-9_.=-]+\z') 'Unsafe mysql argument.'
    }
    $start.Arguments = $arguments -join ' '

    $process = [System.Diagnostics.Process]::Start($start)
    try {
        $stdoutTask = $process.StandardOutput.ReadToEndAsync()
        $stderrTask = $process.StandardError.ReadToEndAsync()
        $pipeError = $null
        # Bypass the .NET Framework stdin writer's console encoding. Send BOM-free UTF-8.
        $stdin = $process.StandardInput.BaseStream
        $inputBytes = $utf8.GetBytes($Sql + "`n")
        try {
            $stdin.Write($inputBytes, 0, $inputBytes.Length)
        } catch {
            $pipeError = $_
        } finally {
            try { $stdin.Close() } catch { $pipeError = $_ }
        }
        $process.WaitForExit()
        if ($pipeError -and $process.ExitCode -eq 0) { throw $pipeError }
        return [pscustomobject]@{
            ExitCode = $process.ExitCode
            Stdout = $stdoutTask.GetAwaiter().GetResult().Replace("`r`n", "`n")
            Stderr = $stderrTask.GetAwaiter().GetResult()
        }
    } finally {
        $process.Dispose()
    }
}

function Assert-MySqlSuccess {
    param($Result, [string]$Step)
    if ($Result.ExitCode -ne 0) {
        $errorCode = [regex]::Match($Result.Stderr, 'ERROR \d+').Value
        throw "$Step failed (mysql exit $($Result.ExitCode) $errorCode)."
    }
}

function Get-ResultLines {
    param([string]$Value)
    return $Value.TrimEnd([char]10) -split "`n"
}

function Assert-SeedResult {
    param($Result, [string]$Status)
    Assert-MySqlSuccess $Result 'Pending data script'
    $lines = @(Get-ResultLines $Result.Stdout)
    Assert-True ($lines[-1] -ceq $Status) ("Unexpected seed result. Expected $Status.")
}

function Get-Snapshot {
    # Stable ordering preserves all stored values, IDs and logical reference columns.
    $sql = ($tables | ForEach-Object { "SELECT '$_', t.* FROM $_ AS t ORDER BY t.id;" }) -join "`n"
    $result = Invoke-MySql $sql
    Assert-MySqlSuccess $result 'Database snapshot'
    return $result.Stdout
}

function ConvertTo-CanonicalJsonRow {
    param([string]$Line)
    # Wrapping the array keeps it intact in Windows PowerShell, including trailing nulls.
    $parsed = ConvertFrom-Json -InputObject ('{"row":' + $Line + '}')
    return ConvertTo-Json -InputObject $parsed.row -Compress
}

function Assert-FirstInitialization {
    param([string]$Seed)

    $projection = @'
SELECT JSON_ARRAY('post', p.demo_key, u.account, p.category, p.title, p.content, p.status,
                  DATE_FORMAT(p.publish_time, '%Y-%m-%d %H:%i:%s'), p.review_opinion)
FROM post AS p LEFT JOIN sys_user AS u ON u.id = p.author_id;
SELECT JSON_ARRAY('post_comment', p.demo_key, u.account, c.content, c.status,
                  DATE_FORMAT(c.create_time, '%Y-%m-%d %H:%i:%s'))
FROM post_comment AS c LEFT JOIN post AS p ON p.id = c.post_id
LEFT JOIN sys_user AS u ON u.id = c.user_id;
SELECT JSON_ARRAY('post_like', p.demo_key, u.account, l.deleted)
FROM post_like AS l LEFT JOIN post AS p ON p.id = l.post_id
LEFT JOIN sys_user AS u ON u.id = l.user_id;
SELECT JSON_ARRAY('report_record', r.biz_type, p.demo_key,
                  DATE_FORMAT(c.create_time, '%Y-%m-%d %H:%i:%s'), u.account, r.reason, r.status,
                  h.account, r.handle_opinion, DATE_FORMAT(r.create_time, '%Y-%m-%d %H:%i:%s'),
                  DATE_FORMAT(r.handle_time, '%Y-%m-%d %H:%i:%s'))
FROM report_record AS r LEFT JOIN post_comment AS c ON r.biz_type = 'COMMENT' AND c.id = r.biz_id
LEFT JOIN post AS p ON p.id = IF(r.biz_type = 'POST', r.biz_id, c.post_id)
LEFT JOIN sys_user AS u ON u.id = r.reporter_id LEFT JOIN sys_user AS h ON h.id = r.handler_id;
SELECT JSON_ARRAY('content_review', r.biz_type, p.demo_key,
                  DATE_FORMAT(c.create_time, '%Y-%m-%d %H:%i:%s'), u.account, r.result, r.opinion,
                  DATE_FORMAT(r.review_time, '%Y-%m-%d %H:%i:%s'))
FROM content_review AS r LEFT JOIN post_comment AS c ON r.biz_type = 'COMMENT' AND c.id = r.biz_id
LEFT JOIN post AS p ON p.id = IF(r.biz_type = 'POST', r.biz_id, c.post_id)
LEFT JOIN sys_user AS u ON u.id = r.operator_id;
'@
    # Fixed expected values for the reviewed seed version. IDs are resolved by joins.
    $expectedJson = @'
["post","member6-community-demo-01","user01","OBSERVATION_NOTE","校园林缘观察记录示例","课程演示：记录地点类型、天气与观察方法。","PUBLISHED","2026-01-02 10:00:00",null]
["post","member6-community-demo-02","admin01","SCIENCE","如何记录树叶特征","课程演示：先观察叶序，再记录叶缘和叶脉。","PUBLISHED","2026-01-02 10:00:00",null]
["post","member6-community-demo-03","user01","ASK_ID","林缘植物求鉴定示例","课程演示：求鉴定时描述株高、叶形和生境。","PUBLISHED","2026-01-03 10:00:00",null]
["post","member6-community-demo-04","user01","SCIENCE","野外拍照与生境信息","课程演示：记录生境时避免公开敏感点位。","PUBLISHED","2026-01-03 10:00:00",null]
["post","member6-community-demo-05","superadmin","OBSERVATION_NOTE","雨后样线记录模板","课程演示：区分现场记录与后续补记。","PUBLISHED","2026-01-04 10:00:00",null]
["post","member6-community-demo-06","user01","ASK_ID","待审的枝叶鉴定问题","课程演示：待审核的鉴定问题，未关联任何观察记录。","REVIEW",null,null]
["post","member6-community-demo-07","user01","SCIENCE","待审的样方入门说明","课程演示：待审核的科普分享。","REVIEW",null,null]
["post","member6-community-demo-08","user01","OBSERVATION_NOTE","已驳回的观察笔记示例","课程演示：模拟记录缺少可核对的观察条件。","REJECTED",null,"请补充观察条件"]
["post","member6-community-demo-09","user01","SCIENCE","已下架的科普示例","课程演示：模拟曾发布后下架的科普内容。","OFFLINE","2026-01-03 10:00:00","资料需要更正"]
["post","member6-community-demo-10","user01","ASK_ID","未提交的求鉴定草稿","课程演示：草稿仅供作者完善。","DRAFT",null,null]
["post_comment","member6-community-demo-01","superadmin","记录格式便于复核。","VISIBLE","2026-01-11 10:00:00"]
["post_comment","member6-community-demo-02","user01","能否加一份叶形记录表？","VISIBLE","2026-01-12 10:00:00"]
["post_comment","member6-community-demo-03","admin01","请补充叶片背面特征。","VISIBLE","2026-01-13 10:00:00"]
["post_comment","member6-community-demo-04","user01","课程演示用的隐藏评论。","HIDDEN","2026-01-14 10:00:00"]
["post_comment","member6-community-demo-09","superadmin","课程演示：下架前已有的评论。","VISIBLE","2026-01-15 10:00:00"]
["post_like","member6-community-demo-01","admin01",0]
["post_like","member6-community-demo-01","superadmin",0]
["post_like","member6-community-demo-02","user01",0]
["post_like","member6-community-demo-03","superadmin",1]
["post_like","member6-community-demo-04","admin01",0]
["post_like","member6-community-demo-05","user01",0]
["report_record","POST","member6-community-demo-03",null,"superadmin","课程演示：请复核鉴定信息。","PENDING",null,null,"2026-01-16 10:00:00",null]
["report_record","COMMENT","member6-community-demo-04","2026-01-14 10:00:00","admin01","课程演示：评论内容需要处理。","ACCEPTED","superadmin","已确认并隐藏评论","2026-01-17 10:00:00","2026-01-20 10:00:00"]
["report_record","POST","member6-community-demo-02",null,"user01","课程演示：反馈文字疑似有误。","REJECTED","admin01","核对后未发现该问题","2026-01-18 10:00:00","2026-01-21 10:00:00"]
["content_review","POST","member6-community-demo-01",null,"admin01","PASS","准予发布","2026-01-02 10:00:00"]
["content_review","POST","member6-community-demo-02",null,"superadmin","PASS","准予发布","2026-01-02 10:00:00"]
["content_review","POST","member6-community-demo-03",null,"admin01","PASS","准予发布","2026-01-03 10:00:00"]
["content_review","POST","member6-community-demo-04",null,"admin01","PASS","准予发布","2026-01-03 10:00:00"]
["content_review","POST","member6-community-demo-05",null,"admin01","PASS","准予发布","2026-01-04 10:00:00"]
["content_review","POST","member6-community-demo-08",null,"admin01","REJECT","请补充观察条件","2026-01-05 10:00:00"]
["content_review","POST","member6-community-demo-09",null,"admin01","PASS","准予发布","2026-01-03 10:00:00"]
["content_review","POST","member6-community-demo-09",null,"admin01","OFFLINE","资料需要更正","2026-01-19 10:00:00"]
["content_review","COMMENT","member6-community-demo-04","2026-01-14 10:00:00","superadmin","OFFLINE","隐藏演示评论（待确认映射）","2026-01-20 10:00:00"]
'@
    $empty = Invoke-MySql $projection
    Assert-MySqlSuccess $empty 'Empty database verification'
    Assert-True ($empty.Stdout.Length -eq 0) 'A community table was not empty before first initialization.'
    Assert-SeedResult (Invoke-MySql $Seed) 'COMMITTED'

    $actual = Invoke-MySql $projection
    Assert-MySqlSuccess $actual 'Seed content and reference verification'
    [string[]]$actualRows = (Get-ResultLines $actual.Stdout) | ForEach-Object {
        ConvertTo-CanonicalJsonRow $_
    }
    [string[]]$expectedRows = (Get-ResultLines $expectedJson.Replace("`r`n", "`n")) | ForEach-Object {
        ConvertTo-CanonicalJsonRow $_
    }
    [Array]::Sort($actualRows, [StringComparer]::Ordinal)
    [Array]::Sort($expectedRows, [StringComparer]::Ordinal)
    Assert-True (($actualRows -join "`n") -ceq ($expectedRows -join "`n")) 'The initial rows or their logical references differ from the expected seed content.'

    $audit = Invoke-MySql @'
SELECT (SELECT COUNT(*) FROM post WHERE NOT (create_by <=> author_id) OR observation_id IS NOT NULL)
     + (SELECT COUNT(*) FROM post_comment WHERE NOT (create_by <=> user_id))
     + (SELECT COUNT(*) FROM post_like WHERE NOT (create_by <=> user_id))
     + (SELECT COUNT(*) FROM report_record WHERE NOT (create_by <=> reporter_id))
     + (SELECT COUNT(*) FROM content_review WHERE NOT (create_by <=> operator_id));
'@
    Assert-MySqlSuccess $audit 'Creator and optional association verification'
    Assert-True ($audit.Stdout.Trim() -ceq '0') 'Invalid creator identity or nonempty observation reference.'
}

function Assert-NonDemoProtection {
    param([string]$Seed)

    # Standalone non-demo thread, with child rows and history that must survive a successful reset.
    $sentinel = Invoke-MySql @'
SET @outsider = (SELECT id FROM sys_user WHERE account = 'm6_outsider');
INSERT INTO post (author_id, category, title, content, create_by)
VALUES (@outsider, 'SCIENCE', 'M6 non-demo post', 'Keep original post content', @outsider);
SET @independent_post = LAST_INSERT_ID();
INSERT INTO post_comment (post_id, user_id, content, create_by)
VALUES (@independent_post, @outsider, 'Keep independent comment', @outsider);
SET @independent_comment = LAST_INSERT_ID();
INSERT INTO post_like (post_id, user_id, create_by) VALUES (@independent_post, @outsider, @outsider);
INSERT INTO report_record (biz_type, biz_id, reporter_id, reason, create_by)
VALUES ('COMMENT', @independent_comment, @outsider, 'Keep independent report', @outsider);
INSERT INTO content_review (biz_type, biz_id, operator_id, result, opinion, create_by)
VALUES ('POST', @independent_post, @outsider, 'PASS', 'Keep independent review', @outsider);
SELECT @outsider;
'@
    Assert-MySqlSuccess $sentinel 'Independent fixture creation'
    $outsider = $sentinel.Stdout.Trim()
    Assert-True ($outsider -cmatch '\A[1-9]\d*\z') 'Could not identify the non-demo fixture.'
    $sentinelSql = ($tables | ForEach-Object { "SELECT '$_', t.* FROM $_ AS t WHERE t.create_by = $outsider ORDER BY t.id;" }) -join "`n"
    $before = Invoke-MySql $sentinelSql
    Assert-MySqlSuccess $before 'Independent fixture baseline'
    Assert-True (@(Get-ResultLines $before.Stdout).Count -eq 5) 'Independent fixture did not create one row per table.'
    Assert-SeedResult (Invoke-MySql $Seed) 'COMMITTED'
    $after = Invoke-MySql $sentinelSql
    Assert-MySqlSuccess $after 'Independent fixture verification'
    Assert-True ($after.Stdout -ceq $before.Stdout) 'A successful reset changed non-demo data or its history.'

    # Each dependency is tested separately so another blocker cannot mask a missing check.
    $targetSql = @'
SET @demo_post = (SELECT id FROM post WHERE demo_key = 'member6-community-demo-04');
SET @demo_comment = (SELECT id FROM post_comment WHERE post_id = @demo_post AND create_time = '2026-01-14 10:00:00');
SET @outsider = (SELECT id FROM sys_user WHERE account = 'm6_outsider');
'@
    $fixtures = @(
        @{ Table = 'post_comment'; Insert = "INSERT INTO post_comment (post_id, user_id, content, create_by, deleted) VALUES (@demo_post, @outsider, 'Keep soft-deleted external comment', @outsider, 1)" }
        @{ Table = 'post_like'; Insert = "INSERT INTO post_like (post_id, user_id, create_by) VALUES (@demo_post, @outsider, @outsider)" }
        @{ Table = 'report_record'; Insert = "INSERT INTO report_record (biz_type, biz_id, reporter_id, reason, create_by) VALUES ('COMMENT', @demo_comment, @outsider, 'Keep external report', @outsider)" }
        @{ Table = 'content_review'; Insert = "INSERT INTO content_review (biz_type, biz_id, operator_id, result, opinion, create_by) VALUES ('POST', @demo_post, @outsider, 'PASS', 'Keep external review', @outsider)" }
    )
    foreach ($fixture in $fixtures) {
        $added = Invoke-MySql ($targetSql + "`n" + $fixture.Insert + "; SELECT LAST_INSERT_ID();")
        Assert-MySqlSuccess $added ("External reference fixture " + $fixture.Table)
        $fixtureId = $added.Stdout.Trim()
        Assert-True ($fixtureId -cmatch '\A[1-9]\d*\z') 'Missing external reference fixture ID.'
        $snapshot = Get-Snapshot
        Assert-SeedResult (Invoke-MySql $Seed) 'UNRECOGNIZED_OR_AMBIGUOUS_DATA'
        Assert-True ((Get-Snapshot) -ceq $snapshot) ("Blocked reset changed stored data for " + $fixture.Table)

        $removed = Invoke-MySql ("DELETE FROM " + $fixture.Table + " WHERE id = $fixtureId AND create_by = $outsider; SELECT ROW_COUNT();")
        Assert-MySqlSuccess $removed 'External reference fixture cleanup'
        Assert-True ($removed.Stdout.Trim() -ceq '1') 'Unexpected external fixture cleanup count.'
    }
}

function Assert-Rollback {
    param([string]$Seed, [string]$WorkDir)
    $baseline = Get-Snapshot
    $cases = @(
        @{
            Name = 'AFTER_DELETE'
            Anchor = 'SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = @m6_old_content_review);'
            Proof = @'
SELECT 'M6_MUTATION_AFTER_DELETE'
WHERE @m6_ok = 1 AND @m6_old_content_review = 9
  AND NOT EXISTS (SELECT 1 FROM content_review AS r JOIN m6_old_content_review AS prior ON r.id = prior.id);
'@
        }
        @{
            Name = 'AFTER_INSERT'
            Anchor = 'SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = 10);'
            Proof = @'
SELECT 'M6_MUTATION_AFTER_INSERT'
WHERE @m6_ok = 1 AND @m6_old_post = 10
  AND (SELECT COUNT(*) FROM post AS p JOIN m6_seed_post AS s ON p.demo_key = s.demo_key) = 10
  AND NOT EXISTS (SELECT 1 FROM post AS p JOIN m6_old_post AS prior ON p.id = prior.id);
'@
        }
    )
    foreach ($case in $cases) {
        $anchor = [regex]::new([regex]::Escape($case.Anchor))
        Assert-True ($anchor.Matches($Seed).Count -eq 1) 'Fault injection anchor missing or ambiguous.'
        $marker = 'M6_INJECTED_' + $case.Name
        $injection = $case.Anchor + "`n" + $case.Proof + "`nSIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '$marker';"
        $copy = $anchor.Replace($Seed, $injection, 1)
        $copyPath = Join-Path $WorkDir ($case.Name + '.sql')
        [System.IO.File]::WriteAllText($copyPath, $copy, $utf8)
        $failed = Invoke-MySql ([System.IO.File]::ReadAllText($copyPath, $utf8))
        $lines = @(Get-ResultLines $failed.Stdout)
        Assert-True ($failed.ExitCode -ne 0 -and $failed.Stderr.Contains($marker) -and
                     $lines -ccontains 'READY' -and $lines -ccontains ('M6_MUTATION_' + $case.Name) -and
                     $lines -cnotcontains 'COMMITTED') ("Expected mutation or injected failure was not observed: " + $case.Name)
        Assert-True ((Get-Snapshot) -ceq $baseline) ("Rollback did not restore the original rows and IDs: " + $case.Name)
    }
}

try {
    Assert-True (Test-Path -LiteralPath $mysql -PathType Leaf) 'MySQL 8.0 client not found.'
    $ddl = Read-PinnedSql (Join-Path $repo 'sql/pending/M6-community.sql') '9969E571B35A7E98474F29415C135A93E78BFD55C68C3D2470DC4E2229FD62E7'
    $seed = Read-PinnedSql (Join-Path $repo 'sql/pending/M6-community-data.sql') 'F68730386A29C4E75C0F7E6ED6C84C8832F8B995B00357B40E1B3E7A74A85DA5'
    Assert-True ($database -cmatch '\Asenzhi_m6_tmp_[0-9a-f]{32}\z') 'Unsafe test database name.'

    $server = Invoke-MySql "SELECT CONCAT(@@port, '|', VERSION());" -WithoutDatabase
    Assert-MySqlSuccess $server 'Connection using the MySQL login path'
    Assert-True ($server.Stdout.Trim() -cmatch '\A3307\|8\.0\.') 'Expected a MySQL 8.0 server on port 3307.'

    # CREATE intentionally has no IF NOT EXISTS. Cleanup only owns a successfully created DB.
    $created = Invoke-MySql "CREATE DATABASE $database CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;" -WithoutDatabase
    Assert-MySqlSuccess $created 'Create new isolated database'
    $databaseCreated = $true
    Write-Host "Temporary database: $database"

    # Minimal sys_user fixture for the seed lookups. It contains no authentication material.
    $bootstrap = @'
CREATE TABLE sys_user (
    id BIGINT NOT NULL PRIMARY KEY,
    account VARCHAR(50) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0
) ENGINE=InnoDB;
INSERT INTO sys_user (id, account, status) VALUES
    (10601, 'superadmin', 'ENABLED'), (10602, 'admin01', 'ENABLED'),
    (10603, 'user01', 'ENABLED'), (10699, 'm6_outsider', 'ENABLED');
'@
    Assert-MySqlSuccess (Invoke-MySql ($bootstrap + "`n" + $ddl)) 'Isolated schema setup'

    Assert-FirstInitialization $seed
    Write-Host "PASS - $($testNames[0])"
    $completed++

    Assert-NonDemoProtection $seed
    Write-Host "PASS - $($testNames[1])"
    $completed++

    $tempDir = [System.IO.Directory]::CreateDirectory((Join-Path ([System.IO.Path]::GetTempPath()) ('senzhi_m6_sql_' + [guid]::NewGuid().ToString('N'))))
    Assert-Rollback $seed $tempDir.FullName
    Write-Host "PASS - $($testNames[2])"
    $completed++
} catch {
    $failure = $_.Exception.Message
    Write-Host "FAIL - $($testNames[$completed]): $failure"
    for ($remaining = $completed + 1; $remaining -lt $testNames.Count; $remaining++) {
        Write-Host "FAIL - $($testNames[$remaining]): skipped after prerequisite failure"
    }
} finally {
    if ($databaseCreated) {
        try {
            Assert-True ($database -cmatch '\Asenzhi_m6_tmp_[0-9a-f]{32}\z') 'Unsafe cleanup target.'
            Assert-MySqlSuccess (Invoke-MySql "DROP DATABASE $database;" -WithoutDatabase) 'Drop this run''s temporary database'
        } catch {
            $failure = $_.Exception.Message
            Write-Host "FAIL - Cleanup of $database. $failure"
        }
    }
    if ($null -ne $tempDir) {
        try {
            foreach ($name in @('AFTER_DELETE.sql', 'AFTER_INSERT.sql')) {
                [System.IO.File]::Delete((Join-Path $tempDir.FullName $name))
            }
            $tempDir.Delete()
        } catch {
            $failure = $_.Exception.Message
            Write-Host "FAIL - Cleanup of SQL copies. $failure"
        }
    }
}
if ($failure) { exit 1 }
exit 0
