# Orders: an HTTPS app that calls an HTTPS API

A small Spring Boot app to record and replay on your own machine with [Keploy](https://keploy.io). It uses TLS in both directions:

- **Incoming:** it serves HTTPS on `https://localhost:8443`, with a development certificate you make yourself.
- **Outgoing:** it prices each order with today's exchange rate, which it fetches over HTTPS (HTTP/2) with the JDK's `HttpClient`.

You record three requests passively (no proxy redirection, no certificate added to Windows or your JDK), then replay them without the exchange-rate API. You never install or trust a Keploy certificate.

> [!NOTE]
> This walkthrough is for local testing. To record production traffic, use Keploy's [live recording agents](https://keploy.io/docs/traffic-replay/quickstart/kubernetes/) (k8s-proxy), which come with complete orchestration.

The steps are for Windows 10 (version 1809 or later), Windows 11, or Windows Server 2019 or later (64-bit x64), in an ordinary PowerShell window.

## Before you start

- [Keploy for Windows](https://keploy.io/docs/installation/windows-installation/) (3.13.1 or later)
- JDK 21 to build this Spring Boot 4 sample, with `java` and `keytool` on your `Path` (your own Java apps can run on Java 8 or later)

Then get the app:

```powershell
git clone https://github.com/keploy/samples-java.git
cd samples-java\spring-boot-https-orders
```

## 1. Make the app's certificate

This is the app's own development certificate:

```powershell
keytool -genkeypair -alias orders -keyalg RSA -dname CN=localhost -ext SAN=dns:localhost -validity 365 -keystore orders-dev.p12 -storepass changeit
```

Save its public certificate too. `curl.exe` uses it in step 3 to verify that it is talking to your app:

```powershell
keytool -exportcert -rfc -alias orders -keystore orders-dev.p12 -storepass changeit -file orders-dev.pem
```

## 2. Build the app

```powershell
.\mvnw.cmd -q package
```

## 3. Record

Start the app through Keploy. (`--disableAutoReplay` is there because you replay the recording yourself in step 4.)

```powershell
keploy record -c "java -jar target\orders.jar" --disableAutoReplay
```

The first time, Keploy opens your browser to sign in. Once the app says `Started OrdersApplication`, place two orders and read one back from a second PowerShell window in the same folder:

```powershell
curl.exe --cacert orders-dev.pem https://localhost:8443/orders -H "Content-Type: application/json" -d "@requests/keyboard-eur.json"
curl.exe --cacert orders-dev.pem https://localhost:8443/orders -H "Content-Type: application/json" -d "@requests/monitor-gbp.json"
curl.exe --cacert orders-dev.pem https://localhost:8443/orders/1
```

You'll see each order in the answers, at today's rates:

```json
{"id":1,"item":"keyboard","quantity":2,"totalUsd":98.00,"currency":"EUR","rate":0.925379,"total":90.69}
{"id":2,"item":"monitor","quantity":1,"totalUsd":189.00,"currency":"GBP","rate":0.770878,"total":145.70}
{"id":1,"item":"keyboard","quantity":2,"totalUsd":98.00,"currency":"EUR","rate":0.925379,"total":90.69}
```

`curl.exe` trusts only the certificate you made in step 1, so each answer came over your app's own TLS. Keploy logs each request as it becomes a test:

```text
🟠 Keploy has captured test cases for the user's application.  {..., "testcase name": "post-orders-1"}
🟠 Keploy has captured test cases for the user's application.  {..., "testcase name": "post-orders-2"}
🟠 Keploy has captured test cases for the user's application.  {..., "testcase name": "get-orders-by-id-1"}
```

Press **Ctrl+C** in the first window to stop recording. Keploy forwards Ctrl+C directly to the JVM inside its own pseudo console so the app shuts down cleanly. You now have:

```text
keploy\test-set-0\
    tests\post-orders-1.yaml         the requests to your app, and its answers
    tests\post-orders-2.yaml
    tests\get-orders-by-id-1.yaml
    mocks.yaml                       the calls your app made to the exchange-rate API
```

## 4. Replay

```powershell
keploy test -c "java -jar target\orders.jar"
```

Keploy starts the app, sends it the recorded requests over HTTPS, and answers its calls to the exchange-rate API from the recording. Keploy verifies through Windows that the HTTPS connection belongs to the app it launched and trusts its certificate automatically.

```text
Testrun passed for testcase with id: "post-orders-1"
Testrun passed for testcase with id: "post-orders-2"
Testrun passed for testcase with id: "get-orders-by-id-1"

  TESTRUN SUMMARY. For test-set: "test-set-0"
        Total tests:        3
        Total test passed:  3
        Total test failed:  0
```

### See it pass with the API cut off

To be sure nothing reaches the real API, block it and replay again. From a PowerShell window opened as Administrator:

```powershell
New-NetFirewallRule -DisplayName "Block the rates API" -Direction Outbound -Action Block -RemoteAddress (Resolve-DnsName open.er-api.com).IPAddress
```

Run the `keploy test` command again: the same three tests pass. Remove the block when you're done:

```powershell
Remove-NetFirewallRule -DisplayName "Block the rates API"
```

## 5. Check your certificates

Keploy adds no certificate to Windows or to your JDK. If you used Keploy on this PC before, run `keploy ca clean` first (Windows asks to confirm the removal: select **Yes**; run it from an Administrator PowerShell if you ever ran Keploy as Administrator). Then look for one:

```powershell
Get-ChildItem Cert:\ -Recurse | Where-Object { "$($_.Subject) $($_.Issuer)" -match "Keploy" }
keytool -list -cacerts -storepass changeit | Select-String Keploy
```

Neither prints anything.

## How it works

While you record a Java app (from Keploy 3.13.1), Keploy captures traffic passively inside the app's own process: none of the app's connections are routed through a proxy or redirected, and Keploy adds no certificate to Windows or your JDK and no truststore to `JAVA_TOOL_OPTIONS`. Your clients talk directly to your app with its own certificate, and your app talks directly to the real API.

While you replay (`keploy test`), Keploy starts the app, verifies through Windows that the HTTPS connection belongs to the app it launched and trusts its certificate automatically, and answers outgoing calls from the recording. Only the app that Keploy started trusts the replay certificate, and Keploy makes a new one for every run.

## On Linux

Use `./mvnw -q package`, `java -jar target/orders.jar`, and `curl` in place of `curl.exe`. To record incoming HTTPS on Linux, pass `--low-latency` on `keploy record` (for example `keploy record -c "java -jar target/orders.jar" --low-latency --disableAutoReplay`; Keploy uses eBPF on Linux and asks for `sudo`).

---

Exchange rates: [Rates By Exchange Rate API](https://www.exchangerate-api.com).
