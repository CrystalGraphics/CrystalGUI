# Elevated, once: makes and starts the Hyper-V machine from what linux-desktop-prepare.sh wrote.
#
#   powershell -ExecutionPolicy Bypass -File linux-desktop-create.ps1 X:\vm\linux\desk
param([Parameter(Mandatory)][string]$desk)
$ErrorActionPreference = 'Stop'
$name = 'crystal-desk'
Start-Transcript -Path "$desk\create.log" -Force | Out-Null
try {
    if (Get-VM -Name $name -ErrorAction SilentlyContinue) { throw "$name already exists" }
    # Hyper-V refuses a sparse or compressed disk.
    fsutil sparse setflag "$desk\desk.vhdx" 0
    compact /u "$desk\desk.vhdx" | Out-Null

    New-VM -Name $name -Generation 2 -MemoryStartupBytes 8GB -VHDPath "$desk\desk.vhdx" -Path "$desk\machine" -SwitchName 'Default Switch' | Out-Null
    Set-VMProcessor -VMName $name -Count 4
    Set-VMMemory -VMName $name -DynamicMemoryEnabled $true -MinimumBytes 2GB -StartupBytes 8GB -MaximumBytes 12GB
    Set-VMFirmware -VMName $name -SecureBootTemplate 'MicrosoftUEFICertificateAuthority'
    Add-VMDvdDrive -VMName $name -Path "$desk\seed.iso"
    Set-VMVideo -VMName $name -ResolutionType Single -HorizontalResolution 1920 -VerticalResolution 1080
    Set-VM -Name $name -AutomaticStartAction Nothing -AutomaticStopAction ShutDown -AutomaticCheckpointsEnabled $false
    Start-VM -Name $name
    Get-VM -Name $name | Format-List Name, State, ProcessorCount, MemoryAssigned
    'OK'
} catch {
    "FAILED: $_"
} finally {
    Stop-Transcript | Out-Null
}
