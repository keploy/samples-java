# Dropwizard Dynamic Deduplication Sample

This sample validates that Keploy Java dynamic deduplication works for a non-Spring Java service. The app is a Dropwizard/Jersey HTTP service and does not import or depend on the Keploy SDK at compile time.

CI does not record this sample. The `keploy/` directory contains checked-in fixtures, so Enterprise CI only builds the app and runs replay with `--dedup`. When the sample behavior changes, record the fixtures locally and push the updated `keploy/` files.

Build without Keploy on the compile classpath:

```bash
mvn -B -DskipTests clean package
```

Build with the runtime Java agent (`io.keploy:keploy-sdk >= 2.3.0`, current release `2.4.0`) copied into `target/keploy-sdk.jar`:

```bash
mvn -B -DskipTests -Dkeploy.agent.version=2.4.0 clean package
```

Run with only `keploy-sdk.jar` attached (`keploy-sdk.jar` bundles the JaCoCo runtime agent automatically; do not attach a separate `jacocoagent.jar`):

```bash
java \
  -javaagent:target/keploy-sdk.jar \
  -jar target/dropwizard-dedup.jar server config.yml
```
