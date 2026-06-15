$uri = 'http://localhost:5173/'
for ($i = 0; $i -lt 120; $i++) {
  try {
    $tcp = New-Object System.Net.Sockets.TcpClient('127.0.0.1', 5173)
    $tcp.Close()
    Start-Process $uri
    exit 0
  } catch {
    Start-Sleep -Milliseconds 500
  }
}
Start-Process $uri
