import { KeployCapture } from '@keploy/capture-sdk';
import { environment } from './environments/environment';

async function startCapture(): Promise<void> {
  const endpoint = environment.KEPLOY_INGEST_ENDPOINT;
  const apiKey = environment.KEPLOY_INGEST_KEY;

  if (
    typeof navigator !== 'undefined' &&
    typeof window !== 'undefined' &&
    navigator.webdriver &&
    !(window as unknown as { __KEPLOY_ALLOW_WEBDRIVER__?: boolean })
      .__KEPLOY_ALLOW_WEBDRIVER__
  ) {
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
