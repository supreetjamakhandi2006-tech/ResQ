$ErrorActionPreference = 'Stop'
$root = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$base = Join-Path $root 'app\src\main\java\com\sentinel'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-SourceFile {
    param([string]$RelativePath, [string]$Content)
    $fullPath = Join-Path $base $RelativePath
    $dir = Split-Path $fullPath -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [System.IO.File]::WriteAllText($fullPath, ($Content -replace "`r`n", "`n"), $utf8NoBom)
    Write-Host "  wrote $RelativePath"
}

$pattern = '^\s*(?:(?:open|internal)\s+)?(class|object)\s+(\w+)[^{\r\n]*:\s*DispatcherProvider'
$hit = Get-ChildItem -Path $base -Recurse -Filter *.kt | Select-String -Pattern $pattern | Select-Object -First 1
if (-not $hit) { throw "No DispatcherProvider implementation found. Nothing written." }

$kind = $hit.Matches[0].Groups[1].Value
$implName = $hit.Matches[0].Groups[2].Value
$src = [System.IO.File]::ReadAllText($hit.Path)
$pkg = [regex]::Match($src, '(?m)^package\s+([\w.]+)').Groups[1].Value
$implImport = "$pkg.$implName"
$implExpr = if ($kind -eq 'object') { $implName } else { "$implName()" }
Write-Host "found: $implImport ($kind)" -ForegroundColor Green

$dispatcherModule = @'
package com.sentinel.di

import com.sentinel.core.DispatcherProvider
import __IMPL_IMPORT__
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the app-wide [DispatcherProvider]. Replaceable in tests. */
@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {

    @Provides
    @Singleton
    fun provideDispatcherProvider(): DispatcherProvider = __IMPL_EXPR__
}
'@
Write-SourceFile 'di\DispatcherModule.kt' $dispatcherModule.Replace('__IMPL_IMPORT__', $implImport).Replace('__IMPL_EXPR__', $implExpr)

Write-SourceFile 'di\DatabaseModule.kt' @'
package com.sentinel.di

import android.content.Context
import androidx.room.Room
import com.sentinel.data.local.dao.EmergencyAlertDao
import com.sentinel.data.local.dao.EmergencyContactDao
import com.sentinel.data.local.dao.UserDao
import com.sentinel.data.local.database.SentinelDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides the Room database and its DAOs.
 *
 * Deliberately NO fallbackToDestructiveMigration(): a schema change without
 * a proper Migration must fail loudly instead of deleting user data.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSentinelDatabase(
        @ApplicationContext context: Context
    ): SentinelDatabase = Room.databaseBuilder(
        context,
        SentinelDatabase::class.java,
        SentinelDatabase.DATABASE_NAME
    ).build()

    @Provides
    fun provideUserDao(database: SentinelDatabase): UserDao = database.userDao()

    @Provides
    fun provideEmergencyContactDao(database: SentinelDatabase): EmergencyContactDao =
        database.emergencyContactDao()

    @Provides
    fun provideEmergencyAlertDao(database: SentinelDatabase): EmergencyAlertDao =
        database.emergencyAlertDao()
}
'@

Write-Host "Module 7a complete. 2 files written." -ForegroundColor Green