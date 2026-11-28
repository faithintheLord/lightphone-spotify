import assert from "node:assert/strict";
import { createHash } from "node:crypto";

function base64Url(buf) {
  return buf.toString("base64").replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function pkceChallengeS256(verifier) {
  return base64Url(createHash("sha256").update(verifier).digest());
}

const RFC_VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
const RFC_CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";
assert.equal(pkceChallengeS256(RFC_VERIFIER), RFC_CHALLENGE);
console.log("PKCE RFC 7636 vector ok");