$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$route = '/api/station/orders/{orderId}/items/{itemId}/pickup'
$authority = 'station:order:pickup'
$openApi = Get-Content -Raw (Join-Path $repoRoot 'docs/api/openapi/mall-openapi.json') | ConvertFrom-Json
$controller = Get-Content -Raw (Join-Path $repoRoot 'mall-station/src/main/java/com/mall/station/controller/StationOrderController.java')
$writeEntryDocument = Get-Content -Raw (Join-Path $repoRoot 'docs/上线阻断项-写入口清单.md')

$pickupPath = ($openApi.paths.PSObject.Properties | Where-Object Name -eq $route).Value
if (-not $pickupPath.post) {
    throw "OpenAPI missing POST $route"
}
if ($controller -notmatch [regex]::Escape("@stationAuthorization.can('$authority')")) {
    throw "Controller missing scoped station authorization for $authority"
}
if ($writeEntryDocument -notmatch [regex]::Escape(("| POST | ``{0}`` | ``{1}`` | mall-station |" -f $route, $authority))) {
    throw "Write-entry document must publish $route with $authority"
}

Write-Output 'station pickup route, authority, and OpenAPI contract passed'
