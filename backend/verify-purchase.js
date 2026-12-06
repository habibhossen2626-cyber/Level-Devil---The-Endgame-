/**
 * TrapCraft Google Play Purchase Verification Backend Template (Node.js)
 *
 * Verifies one-time INAPP product purchases against Google Play Developer API v3
 * before the Android app grants entitlement.
 *
 * Environment variables required:
 *   GOOGLE_APPLICATION_CREDENTIALS=/path/to/play-service-account.json
 *   BILLING_VERIFIER_SHARED_KEY=<optional shared secret header x-trapcraft-key>
 *   PORT=8080
 *
 * NOTE: For production multi-instance scale, replace `verifiedTokenCache` with a
 * durable database table (unique constraint on purchaseToken) and put behind HTTPS.
 */
const http = require('http');
const { google } = require('googleapis');

const androidPublisher = google.androidpublisher('v3');
const MAX_BODY_BYTES = 16 * 1024;
const verifiedTokenCache = new Set();

async function verifyOneTimePurchase({ packageName, productId, purchaseToken }) {
  if (verifiedTokenCache.has(purchaseToken)) {
    return false;
  }

  const auth = new google.auth.GoogleAuth({
    scopes: ['https://www.googleapis.com/auth/androidpublisher'],
  });
  const authClient = await auth.getClient();

  const res = await androidPublisher.purchases.products.get({
    auth: authClient,
    packageName,
    productId,
    token: purchaseToken,
  });

  // purchaseState: 0 = Purchased, 1 = Canceled, 2 = Pending
  // consumptionState: 0 = Yet to be consumed, 1 = Consumed
  const data = res && res.data;
  const valid = Boolean(data && data.purchaseState === 0 && data.consumptionState === 0);
  if (valid) {
    verifiedTokenCache.add(purchaseToken);
  }
  return valid;
}

const server = http.createServer(async (req, res) => {
  if (req.method !== 'POST' || req.url !== '/verify-purchase') {
    res.writeHead(404, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ valid: false, error: 'Not found' }));
    return;
  }

  const requiredKey = process.env.BILLING_VERIFIER_SHARED_KEY;
  if (requiredKey && req.headers['x-trapcraft-key'] !== requiredKey) {
    res.writeHead(401, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ valid: false, error: 'Unauthorized' }));
    return;
  }

  let body = '';
  let aborted = false;
  req.on('data', (chunk) => {
    body += chunk;
    if (body.length > MAX_BODY_BYTES) {
      aborted = true;
      res.writeHead(413, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ valid: false, error: 'Payload too large' }));
      req.destroy();
    }
  });
  req.on('end', async () => {
    if (aborted) return;
    try {
      const payload = JSON.parse(body);
      const { packageName, productId, purchaseToken } = payload;
      if (!packageName || !productId || !purchaseToken) {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ valid: false, error: 'Missing required fields' }));
        return;
      }
      const valid = await verifyOneTimePurchase({ packageName, productId, purchaseToken });
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ valid }));
    } catch (err) {
      res.writeHead(500, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ valid: false, error: 'Verification error' }));
    }
  });
});

const port = process.env.PORT || 8080;
server.listen(port, () => {
  console.log(`TrapCraft Billing Verifier listening on port ${port}`);
});
