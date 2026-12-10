param([string]$BaseUrl = 'http://localhost:8080')

$ErrorActionPreference = 'Stop'

function Call-Api($Method, $Path, $Body) {
    $arguments = @{ Method = $Method; Uri = "$BaseUrl$Path" }
    if ($null -ne $Body) {
        $arguments.ContentType = 'application/json'
        $arguments.Body = $Body | ConvertTo-Json -Compress
    }
    Invoke-RestMethod @arguments
}

$deadline = (Get-Date).AddSeconds(120)
do {
    try {
        Call-Api Get "/api/employees?companyId=$([guid]::Empty)" | Out-Null
        Call-Api Get "/api/equipment?companyId=$([guid]::Empty)" | Out-Null
        break
    } catch {
        if ((Get-Date) -ge $deadline) { throw }
        Start-Sleep -Seconds 2
    }
} while ($true)

$company = Call-Api Post '/api/companies' @{ name = 'MVP smoke company' }
$other = Call-Api Post '/api/companies' @{ name = 'MVP other company' }
$department = Call-Api Post "/api/companies/$($company.id)/departments" @{ name = 'IT' }
$employee = Call-Api Post '/api/employees' @{
    companyId = $company.id
    departmentId = $department.id
    fullName = 'Demo Technician'
    jobTitle = 'Technician'
}
$asset = Call-Api Post '/api/equipment' @{
    companyId = $company.id
    assetTag = 'DEMO-01'
    name = 'Demo Laptop'
}
$assignment = "/api/equipment/$($asset.id)/assignment?companyId=$($company.id)"
Call-Api Put $assignment @{ employeeId = $employee.id } | Out-Null
$items = @(Call-Api Get "/api/equipment?companyId=$($company.id)")
if ($items.Count -ne 1 -or $items[0].employeeId -ne $employee.id) { throw 'Assignment was not saved' }
$otherResponse = Invoke-WebRequest -Uri "$BaseUrl/api/equipment?companyId=$($other.id)"
$otherItems = ConvertFrom-Json -InputObject $otherResponse.Content -NoEnumerate
if ($otherItems -isnot [array] -or $otherItems.Count -ne 0) {
    throw 'Expected an empty equipment list for the other company'
}
Call-Api Delete $assignment | Out-Null
$items = @(Call-Api Get "/api/equipment?companyId=$($company.id)")
if ($items.Count -ne 1 -or $null -ne $items[0].employeeId) { throw 'Return was not saved' }
$history = Invoke-WebRequest -Uri "$BaseUrl/api/equipment/$($asset.id)/history?companyId=$($company.id)"
$events = ConvertFrom-Json -InputObject $history.Content -NoEnumerate
if ($events.Count -ne 2 -or $events[0].action -ne 'RETURNED' -or $events[1].action -ne 'ASSIGNED' -or
    $events[0].employeeId -ne $employee.id -or $events[1].employeeId -ne $employee.id) {
    throw 'The equipment history did not record both actions for the employee'
}
Write-Output 'Company setup, equipment assignment, company filtering, and return passed.'
