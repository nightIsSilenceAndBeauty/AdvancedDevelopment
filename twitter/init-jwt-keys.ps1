$ErrorActionPreference = 'Stop'
$keyDir = Join-Path $PSScriptRoot '.keys'
$private = Join-Path $keyDir 'jwt-private.pem'
$public = Join-Path $keyDir 'jwt-public.pem'
if (Test-Path -LiteralPath $private) {
    if (Test-Path -LiteralPath $public) { return }
    throw "Private key already exists. Restore its matching public key."
}
if (Test-Path -LiteralPath $public) {
    throw "Public key already exists. Restore its matching private key."
}
New-Item -ItemType Directory -Force $keyDir | Out-Null
$rsa = [System.Security.Cryptography.RSA]::Create(3072)
try {
    [IO.File]::WriteAllText($private, $rsa.ExportPkcs8PrivateKeyPem())
    [IO.File]::WriteAllText($public, $rsa.ExportSubjectPublicKeyInfoPem())
} finally {
    $rsa.Dispose()
}