# Дописывает в MSI поиск прежней папки установки.
#
# Шаблон WiX у jpackage папку не запоминает: при обновлении INSTALLDIR всегда равен
# C:\Program Files\YummyTV. Но Windows Installer при каждой установке пишет выбранную папку
# в HKLM\...\Uninstall\{ProductCode}\InstallLocation (jpackage задаёт ARPINSTALLLOCATION).
# FindRelatedProducts кладёт ProductCode уже установленной версии в JP_UPGRADABLE_FOUND,
# поэтому AppSearch читает InstallLocation именно этой версии и подставляет его в INSTALLDIR
# до окна выбора папки. Нет старой версии или её папки больше нет — остаётся путь по умолчанию.
#
# Подложить свой main.wxs через --resource-dir нельзя: Compose очищает эту папку перед jpackage.
#
#   powershell -NoProfile -ExecutionPolicy Bypass -File patch-msi.ps1 -Msi <путь к .msi>
#   (с -Check только печатает, что найдено в MSI, и ничего не меняет)
param(
    [Parameter(Mandatory = $true)][string]$Msi,
    [switch]$Check
)
$ErrorActionPreference = 'Stop'

Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
using System.Text;
using System.Collections.Generic;

public static class MsiDb {
    [DllImport("msi.dll", CharSet = CharSet.Unicode)] static extern uint MsiOpenDatabaseW(string path, IntPtr persist, out IntPtr db);
    [DllImport("msi.dll", CharSet = CharSet.Unicode)] static extern uint MsiDatabaseOpenViewW(IntPtr db, string query, out IntPtr view);
    [DllImport("msi.dll")] static extern uint MsiViewExecute(IntPtr view, IntPtr record);
    [DllImport("msi.dll")] static extern uint MsiViewFetch(IntPtr view, out IntPtr record);
    [DllImport("msi.dll")] static extern uint MsiViewClose(IntPtr view);
    [DllImport("msi.dll", CharSet = CharSet.Unicode)] static extern uint MsiRecordGetStringW(IntPtr rec, uint field, StringBuilder buf, ref uint len);
    [DllImport("msi.dll")] static extern uint MsiRecordGetFieldCount(IntPtr rec);
    [DllImport("msi.dll")] static extern uint MsiDatabaseCommit(IntPtr db);
    [DllImport("msi.dll", CharSet = CharSet.Unicode)] static extern int MsiDatabaseIsTablePersistentW(IntPtr db, string table);
    [DllImport("msi.dll")] static extern uint MsiCloseHandle(IntPtr h);

    public static IntPtr Open(string path, bool write) {
        IntPtr db;
        uint r = MsiOpenDatabaseW(path, new IntPtr(write ? 1 : 0), out db);
        if (r != 0) throw new Exception("MsiOpenDatabase: " + r);
        return db;
    }

    public static void Exec(IntPtr db, string sql) {
        IntPtr v;
        uint r = MsiDatabaseOpenViewW(db, sql, out v);
        if (r != 0) throw new Exception("OpenView " + r + ": " + sql);
        try {
            r = MsiViewExecute(v, IntPtr.Zero);
            if (r != 0) throw new Exception("Execute " + r + ": " + sql);
        } finally { MsiViewClose(v); MsiCloseHandle(v); }
    }

    public static List<string[]> Query(IntPtr db, string sql) {
        var rows = new List<string[]>();
        IntPtr v;
        uint r = MsiDatabaseOpenViewW(db, sql, out v);
        if (r != 0) throw new Exception("OpenView " + r + ": " + sql);
        try {
            r = MsiViewExecute(v, IntPtr.Zero);
            if (r != 0) throw new Exception("Execute " + r + ": " + sql);
            IntPtr rec;
            while (MsiViewFetch(v, out rec) == 0) {
                uint n = MsiRecordGetFieldCount(rec);
                var row = new string[n];
                for (uint i = 1; i <= n; i++) {
                    uint len = 0;
                    var sb = new StringBuilder(1);
                    MsiRecordGetStringW(rec, i, sb, ref len);
                    len++;
                    sb = new StringBuilder((int)len);
                    MsiRecordGetStringW(rec, i, sb, ref len);
                    row[i - 1] = sb.ToString();
                }
                rows.Add(row);
                MsiCloseHandle(rec);
            }
        } finally { MsiViewClose(v); MsiCloseHandle(v); }
        return rows;
    }

    public static bool HasTable(IntPtr db, string table) { return MsiDatabaseIsTablePersistentW(db, table) == 1; }
    public static void Commit(IntPtr db) { uint r = MsiDatabaseCommit(db); if (r != 0) throw new Exception("Commit: " + r); }
    public static void Close(IntPtr h) { MsiCloseHandle(h); }
}
'@

$Signature = 'YtvPrevInstallDir'
$UninstallKey = 'SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall\[JP_UPGRADABLE_FOUND]'
# msidbLocatorTypeDirectory (0) | msidbLocatorType64bit (16): папка должна существовать, 64-битный реестр.
$LocatorType = 16
$AppSearchSeq = 50   # стандартное место: после FindRelatedProducts (25), до CostInitialize

$path = (Resolve-Path $Msi).Path
$db = [MsiDb]::Open($path, -not $Check)
try {
    $hasAppSearch = [MsiDb]::HasTable($db, 'AppSearch')
    $hasRegLocator = [MsiDb]::HasTable($db, 'RegLocator')
    "AppSearch table: $hasAppSearch, RegLocator table: $hasRegLocator"
    foreach ($seq in 'InstallUISequence', 'InstallExecuteSequence') {
        $rows = [MsiDb]::Query($db, "SELECT ``Action``, ``Sequence`` FROM ``$seq``") |
            Where-Object { $_[0] -in 'FindRelatedProducts', 'JpFindRelatedProducts', 'AppSearch', 'CostInitialize', 'RemoveExistingProducts' }
        "${seq}: " + (($rows | ForEach-Object { "$($_[0])=$($_[1])" }) -join ', ')
    }
    if ($hasAppSearch) {
        [MsiDb]::Query($db, 'SELECT `Property`, `Signature_` FROM `AppSearch`') | ForEach-Object { "AppSearch: $($_ -join ' | ')" }
    }
    if ($hasRegLocator) {
        [MsiDb]::Query($db, 'SELECT `Signature_`, `Root`, `Key`, `Name`, `Type` FROM `RegLocator`') | ForEach-Object { "RegLocator: $($_ -join ' | ')" }
    }
    if ($Check) { return }

    if (-not $hasRegLocator) {
        [MsiDb]::Exec($db, 'CREATE TABLE `RegLocator` (`Signature_` CHAR(72) NOT NULL, `Root` SHORT NOT NULL, `Key` CHAR(255) NOT NULL LOCALIZABLE, `Name` CHAR(255) LOCALIZABLE, `Type` SHORT PRIMARY KEY `Signature_`)')
    }
    if (-not $hasAppSearch) {
        [MsiDb]::Exec($db, 'CREATE TABLE `AppSearch` (`Property` CHAR(72) NOT NULL, `Signature_` CHAR(72) NOT NULL PRIMARY KEY `Property`, `Signature_`)')
    }
    [MsiDb]::Exec($db, "DELETE FROM ``RegLocator`` WHERE ``Signature_`` = '$Signature'")
    [MsiDb]::Exec($db, "DELETE FROM ``AppSearch`` WHERE ``Signature_`` = '$Signature'")
    [MsiDb]::Exec($db, "INSERT INTO ``RegLocator`` (``Signature_``, ``Root``, ``Key``, ``Name``, ``Type``) VALUES ('$Signature', 2, '$UninstallKey', 'InstallLocation', $LocatorType)")
    [MsiDb]::Exec($db, "INSERT INTO ``AppSearch`` (``Property``, ``Signature_``) VALUES ('INSTALLDIR', '$Signature')")

    foreach ($seq in 'InstallUISequence', 'InstallExecuteSequence') {
        $has = [MsiDb]::Query($db, "SELECT ``Action`` FROM ``$seq`` WHERE ``Action`` = 'AppSearch'").Count -gt 0
        if (-not $has) {
            [MsiDb]::Exec($db, "INSERT INTO ``$seq`` (``Action``, ``Sequence``) VALUES ('AppSearch', $AppSearchSeq)")
        }
    }
    [MsiDb]::Commit($db)
    "Patched: $path"
} finally {
    [MsiDb]::Close($db)
}
