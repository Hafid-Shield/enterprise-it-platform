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
        Call-Api Get "/api/software-requests?companyId=$([guid]::Empty)" | Out-Null
        Call-Api Get "/api/support-tickets?companyId=$([guid]::Empty)" | Out-Null
        Call-Api Get "/api/purchase-requests?companyId=$([guid]::Empty)" | Out-Null
        foreach ($route in @('suppliers', 'supplier-deliveries', 'invoices', 'documents', 'audit-events')) {
            Call-Api Get "/api/${route}?companyId=$([guid]::Empty)" | Out-Null
        }
        Call-Api Get "/api/notifications?companyId=$([guid]::Empty)&employeeId=$([guid]::Empty)" | Out-Null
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

$reviewer = Call-Api Post '/api/employees' @{
    companyId = $company.id
    departmentId = $department.id
    fullName = 'Demo Reviewer'
    jobTitle = 'IT Manager'
}
$first = Call-Api Post '/api/software-requests' @{
    companyId = $company.id
    employeeId = $employee.id
    softwareName = 'IntelliJ IDEA'
    reason = 'Java development'
}
$second = Call-Api Post '/api/software-requests' @{
    companyId = $company.id
    employeeId = $employee.id
    softwareName = 'Other tool'
    reason = 'Demo rejection'
}
if ($first.status -ne 'PENDING') { throw 'A new software request must be pending' }
$decision = "/api/software-requests/$($first.id)/decision?companyId=$($company.id)"
$self = Invoke-WebRequest -Uri "$BaseUrl$decision" -Method Put -ContentType 'application/json' -SkipHttpErrorCheck -Body (
    @{ reviewerId = $employee.id; outcome = 'APPROVED' } | ConvertTo-Json
)
if ($self.StatusCode -ne 409) { throw 'Self-approval must be refused' }
Call-Api Put $decision @{ reviewerId = $reviewer.id; outcome = 'APPROVED' } | Out-Null
Call-Api Put "/api/software-requests/$($second.id)/decision?companyId=$($company.id)" @{
    reviewerId = $reviewer.id
    outcome = 'REJECTED'
} | Out-Null
$requests = Call-Api Get "/api/software-requests?companyId=$($company.id)"
$approved = $requests | Where-Object id -eq $first.id
$rejected = $requests | Where-Object id -eq $second.id
if ($approved.status -ne 'APPROVED' -or $approved.decidedBy -ne $reviewer.id -or
    $rejected.status -ne 'REJECTED' -or $rejected.decidedBy -ne $reviewer.id) {
    throw 'Software request decisions were not saved'
}
Write-Output 'Software requests, approval, rejection, and self-approval protection passed.'

function Find-SupportTicket($CompanyId, $TicketId) {
    $response = Invoke-WebRequest -Uri "$BaseUrl/api/support-tickets?companyId=$CompanyId"
    $tickets = ConvertFrom-Json -InputObject $response.Content -NoEnumerate
    $tickets | Where-Object id -eq $TicketId
}

$ticket = Call-Api Post '/api/support-tickets' @{
    companyId = $company.id
    reporterId = $employee.id
    title = 'Laptop will not start'
    description = 'The power light flashes and the laptop shuts down.'
}
$open = Find-SupportTicket $company.id $ticket.id
if ($open.status -ne 'OPEN' -or $open.reporterId -ne $employee.id) {
    throw 'Support ticket was not opened for the reporting employee'
}
$ticketPath = "/api/support-tickets/$($ticket.id)"
$companyQuery = "?companyId=$($company.id)"
Call-Api Put "$ticketPath/assignment$companyQuery" @{ technicianId = $reviewer.id } | Out-Null
$assigned = Find-SupportTicket $company.id $ticket.id
if ($assigned.status -ne 'ASSIGNED' -or $assigned.technicianId -ne $reviewer.id -or -not $assigned.assignedAt) {
    throw 'Technician assignment was not saved'
}
$unassigned = Invoke-WebRequest -Uri "$BaseUrl$ticketPath/repair$companyQuery" -Method Put -ContentType 'application/json' -SkipHttpErrorCheck -Body (
    @{ technicianId = $employee.id; note = 'Incorrect technician' } | ConvertTo-Json
)
if ($unassigned.StatusCode -ne 409) { throw 'A different employee must not record the repair' }
Call-Api Put "$ticketPath/repair$companyQuery" @{ technicianId = $reviewer.id; note = 'Replaced the power adapter.' } | Out-Null
$resolved = Find-SupportTicket $company.id $ticket.id
if ($resolved.status -ne 'RESOLVED' -or $resolved.repairNote -ne 'Replaced the power adapter.' -or -not $resolved.resolvedAt) {
    throw 'The completed repair was not saved'
}
$otherResponse = Invoke-WebRequest -Uri "$BaseUrl/api/support-tickets?companyId=$($other.id)"
$otherTickets = ConvertFrom-Json -InputObject $otherResponse.Content -NoEnumerate
if ($otherTickets -isnot [array] -or $otherTickets.Count -ne 0) {
    throw 'Expected an empty ticket list for the other company'
}
Write-Output 'Support ticket reporting, technician assignment, repair, and company filtering passed.'

$purchase = Call-Api Post '/api/purchase-requests' @{
    companyId = $company.id
    employeeId = $employee.id
    itemName = 'USB-C power adapter'
    quantity = 2
    reason = 'Replace damaged adapters'
}
if ($purchase.status -ne 'PENDING' -or $purchase.quantity -ne 2) {
    throw 'Purchase request was not recorded with the requested quantity'
}
$purchaseDecision = "/api/purchase-requests/$($purchase.id)/decision?companyId=$($company.id)"
Call-Api Put $purchaseDecision @{ reviewerId = $reviewer.id; outcome = 'APPROVED' } | Out-Null
$purchaseResponse = Invoke-WebRequest -Uri "$BaseUrl/api/purchase-requests?companyId=$($company.id)"
$purchaseItems = ConvertFrom-Json -InputObject $purchaseResponse.Content -NoEnumerate
$approvedPurchase = $purchaseItems | Where-Object id -eq $purchase.id
if ($approvedPurchase.status -ne 'APPROVED' -or $approvedPurchase.decidedBy -ne $reviewer.id) {
    throw 'Purchase approval was not saved'
}
$repeat = Invoke-WebRequest -Uri "$BaseUrl$purchaseDecision" -Method Put -ContentType 'application/json' -SkipHttpErrorCheck -Body (
    @{ reviewerId = $reviewer.id; outcome = 'REJECTED' } | ConvertTo-Json
)
if ($repeat.StatusCode -ne 409) { throw 'A decided purchase request must not be changed' }
Write-Output 'Purchase request quantity, approval, and duplicate decision protection passed.'

$orderInput = @{ companyId = $company.id; requestId = $purchase.id; supplierName = 'Demo Supplier' }
$order = Call-Api Post '/api/purchase-orders' $orderInput
if ($order.requestId -ne $purchase.id -or $order.quantity -ne 2 -or $order.itemName -ne 'USB-C power adapter') {
    throw 'The purchase order did not copy the approved item and quantity'
}
$duplicateOrder = Invoke-WebRequest -Uri "$BaseUrl/api/purchase-orders" -Method Post -ContentType 'application/json' -SkipHttpErrorCheck -Body (
    $orderInput | ConvertTo-Json
)
if ($duplicateOrder.StatusCode -ne 409) { throw 'A request must not generate two orders' }
Write-Output 'Purchase order creation and duplicate prevention passed.'

# Supplier and Finance use the approved purchase order created above.
$supplier = Call-Api Post '/api/suppliers' @{
    companyId = $company.id
    name = 'Demo Supplier'
    contactEmail = 'orders@example.test'
}
$supplierOrdersResponse = Invoke-WebRequest -Uri "$BaseUrl/api/suppliers/$($supplier.id)/orders?companyId=$($company.id)"
$supplierOrders = ConvertFrom-Json -InputObject $supplierOrdersResponse.Content -NoEnumerate
if (-not ($supplierOrders | Where-Object id -eq $order.id)) { throw 'Supplier could not see its purchase order' }
$delivery = Call-Api Post '/api/supplier-deliveries' @{
    companyId = $company.id
    supplierId = $supplier.id
    orderId = $order.id
    status = 'CONFIRMED'
    expectedAt = (Get-Date).ToUniversalTime().AddDays(2).ToString('o')
}
if ($delivery.orderId -ne $order.id -or $delivery.status -ne 'CONFIRMED') {
    throw 'Supplier delivery confirmation was not saved'
}
$invoice = Call-Api Post '/api/invoices' @{
    companyId = $company.id
    orderId = $order.id
    invoiceNumber = 'DEMO-001'
    amount = 45.50
    currency = 'USD'
}
$invoiceUrl = "/api/invoices/$($invoice.id)"
$companyQuery = "?companyId=$($company.id)"
$earlyPayment = Invoke-WebRequest -Uri "$BaseUrl$invoiceUrl/payment$companyQuery" -Method Put -SkipHttpErrorCheck
if ($earlyPayment.StatusCode -ne 409) { throw 'An unapproved invoice cannot be paid' }
Call-Api Put "$invoiceUrl/approval$companyQuery" | Out-Null
Call-Api Put "$invoiceUrl/payment$companyQuery" | Out-Null
$invoiceList = Invoke-WebRequest -Uri "$BaseUrl/api/invoices$companyQuery"
$invoices = ConvertFrom-Json -InputObject $invoiceList.Content -NoEnumerate
$paid = $invoices | Where-Object id -eq $invoice.id
if ($paid.status -ne 'PAID' -or -not $paid.paidAt) { throw 'Invoice payment was not recorded' }

$contentBase64 = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes('Demo invoice attachment'))
$document = Call-Api Post '/api/documents' @{
    companyId = $company.id
    filename = 'invoice.txt'
    contentBase64 = $contentBase64
}
$download = Invoke-WebRequest -Uri "$BaseUrl/api/documents/$($document.id)/content$companyQuery"
if ([Convert]::ToBase64String($download.Content) -ne $contentBase64) { throw 'Document bytes changed' }
$foreign = Invoke-WebRequest -Uri "$BaseUrl/api/documents/$($document.id)/content?companyId=$($other.id)" -SkipHttpErrorCheck
if ($foreign.StatusCode -ne 404) { throw 'Document was visible under another company ID' }

$event = Call-Api Post '/api/audit-events' @{
    companyId = $company.id
    actorId = $reviewer.id
    action = 'INVOICE_PAID'
    resourceType = 'invoice'
    resourceId = $invoice.id
}
if ($event.action -ne 'INVOICE_PAID' -or $event.actorId -ne $reviewer.id) {
    throw 'Audit record did not identify the action and actor'
}
$notification = Call-Api Post '/api/notifications' @{
    companyId = $company.id
    employeeId = $employee.id
    eventId = $event.id
    message = 'The supplier invoice was paid.'
}
$recipientQuery = "$companyQuery&employeeId=$($employee.id)"
Call-Api Put "/api/notifications/$($notification.id)/read$recipientQuery" | Out-Null
$notificationList = Invoke-WebRequest -Uri "$BaseUrl/api/notifications$recipientQuery"
$notifications = ConvertFrom-Json -InputObject $notificationList.Content -NoEnumerate
$read = $notifications | Where-Object id -eq $notification.id
if ($read.status -ne 'READ' -or -not $read.readAt) { throw 'Notification acknowledgement was not saved' }
Write-Output 'Supplier, Finance, Documents, Notifications, and Audit workflows passed.'
