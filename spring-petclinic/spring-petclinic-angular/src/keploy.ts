import { KeployCapture } from '@keploy/capture-sdk';
import { environment } from './environments/environment';

async function startCapture(): Promise<void> {
  const endpoint = environment.KEPLOY_INGEST_ENDPOINT;
  const apiKey = environment.KEPLOY_INGEST_KEY;

  // Temporary workaround until the fix ships: during `keploy ui run`,
  // Keploy's replay runner currently rejects the SDK's own
  // POST /ui/v1/ingest calls, which causes replayed journeys to fail unless
  // capture is skipped in automated replay browsers. Remove this guard once
  // `keploy ui run` passes with it deleted. For automated/CI capture-health
  // checks, set `window.__KEPLOY_ALLOW_WEBDRIVER__ = true` before boot.
  if (
    typeof navigator !== 'undefined' &&
    typeof window !== 'undefined' &&
    navigator.webdriver &&
    !(window as unknown as { __KEPLOY_ALLOW_WEBDRIVER__?: boolean })
      .__KEPLOY_ALLOW_WEBDRIVER__
  ) {
    console.info(
      '[petclinic] Keploy UI capture skipped under automated browser (set window.__KEPLOY_ALLOW_WEBDRIVER__ = true to enable)'
    );
    return;
  }

  if (!endpoint || !apiKey) {
    console.info(
      '[petclinic] Keploy UI capture is off: set KEPLOY_INGEST_ENDPOINT and KEPLOY_INGEST_KEY in src/environments/environment.ts'
    );
    return;
  }

  await KeployCapture.init({
    endpoint,
    apiKey,
    privacyMode: 'balanced',
    onError(err) {
      if (err.code === 'KUI_E_CAPTURE_DECLINED') {
        return;
      }
      console.error(
        `[petclinic] Keploy UI capture stopped: ${err.code}`,
        err.message
      );
    },
  });

  const sessionId = KeployCapture.getSessionId();
  if (sessionId) {
    console.info(
      `[petclinic] Keploy UI capture is recording session ${sessionId}`
    );
  }
}

/** Settles once capture has started, or once it is off, declined, or refused. */
export const captureReady: Promise<void> = startCapture().catch(
  (err: unknown) => {
    console.error('[petclinic] Keploy UI capture did not start:', err);
  }
);
