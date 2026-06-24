import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environments';

/**
 * End-to-end encryption for 1-1 (DIRECT) conversations.
 *
 * Scheme: each user owns an ECDH P-256 key pair. The private key never leaves the
 * browser (stored in localStorage per userId); the public key is uploaded to the
 * server. For a pair (me, other) both sides derive the SAME AES-GCM key via ECDH
 * (my private + their public == their private + my public), so the server only ever
 * stores ciphertext.
 *
 * Wire format of an encrypted message content:  e2ee:1:<base64 iv>.<base64 ciphertext>
 */
@Injectable({ providedIn: 'root' })
export class CryptoService {
  private static readonly PREFIX = 'e2ee:1:';
  private readonly api = environment.apiUrl;

  private myPrivateKey: CryptoKey | null = null;
  private myUserId = '';
  // cache: otherUserId -> derived AES-GCM key (or null when their key is unavailable)
  private readonly sharedKeys = new Map<string, Promise<CryptoKey | null>>();

  constructor(private readonly http: HttpClient) {}

  /** Generate (or load) this user's key pair and make sure the public key is on the server. */
  async ensureIdentity(userId: string): Promise<void> {
    this.myUserId = userId;
    this.sharedKeys.clear();
    const privJwkRaw = localStorage.getItem(this.privKeyStore(userId));
    const pubB64 = localStorage.getItem(this.pubKeyStore(userId));

    if (privJwkRaw && pubB64) {
      this.myPrivateKey = await crypto.subtle.importKey(
        'jwk', JSON.parse(privJwkRaw), { name: 'ECDH', namedCurve: 'P-256' }, false, ['deriveKey']);
      // Make sure the server still has our public key (e.g. after DB reset).
      await this.uploadPublicKey(pubB64).catch(() => {});
      return;
    }

    const pair = await crypto.subtle.generateKey(
      { name: 'ECDH', namedCurve: 'P-256' }, true, ['deriveKey']);
    const privJwk = await crypto.subtle.exportKey('jwk', pair.privateKey);
    const pubRaw = await crypto.subtle.exportKey('raw', pair.publicKey);
    const newPubB64 = this.toB64(pubRaw);

    localStorage.setItem(this.privKeyStore(userId), JSON.stringify(privJwk));
    localStorage.setItem(this.pubKeyStore(userId), newPubB64);
    // Re-import the private key as non-extractable for use.
    this.myPrivateKey = await crypto.subtle.importKey(
      'jwk', privJwk, { name: 'ECDH', namedCurve: 'P-256' }, false, ['deriveKey']);
    await this.uploadPublicKey(newPubB64).catch(() => {});
  }

  isEncrypted(content: string | null | undefined): boolean {
    return !!content && content.startsWith(CryptoService.PREFIX);
  }

  /** Encrypt plaintext for a given peer. Returns the wire string, or null if no shared key. */
  async encryptFor(otherUserId: string, plaintext: string): Promise<string | null> {
    const key = await this.getSharedKey(otherUserId);
    if (!key) return null;
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const data = new TextEncoder().encode(plaintext);
    const ct = await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, data);
    return CryptoService.PREFIX + this.toB64(iv.buffer) + '.' + this.toB64(ct);
  }

  /** Decrypt a wire string from a given peer. Returns plaintext, or null on failure. */
  async decryptFrom(otherUserId: string, wire: string): Promise<string | null> {
    if (!this.isEncrypted(wire)) return wire;
    const key = await this.getSharedKey(otherUserId);
    if (!key) return null;
    try {
      const body = wire.slice(CryptoService.PREFIX.length);
      const [ivB64, ctB64] = body.split('.');
      const iv = new Uint8Array(this.fromB64(ivB64));
      const ct = this.fromB64(ctB64);
      const pt = await crypto.subtle.decrypt({ name: 'AES-GCM', iv }, key, ct);
      return new TextDecoder().decode(pt);
    } catch {
      return null;
    }
  }

  // ─── internals ────────────────────────────────────────────────────────────
  private getSharedKey(otherUserId: string): Promise<CryptoKey | null> {
    const cached = this.sharedKeys.get(otherUserId);
    if (cached) return cached;
    const p = this.deriveSharedKey(otherUserId);
    this.sharedKeys.set(otherUserId, p);
    return p;
  }

  private async deriveSharedKey(otherUserId: string): Promise<CryptoKey | null> {
    if (!this.myPrivateKey) return null;
    let pubB64: string | null = null;
    try {
      const res: any = await firstValueFrom(
        this.http.get(`${this.api}/auth/users/${otherUserId}/public-key`));
      pubB64 = res?.data ?? null;
    } catch {
      return null;
    }
    if (!pubB64) return null;
    try {
      const otherPub = await crypto.subtle.importKey(
        'raw', this.fromB64(pubB64), { name: 'ECDH', namedCurve: 'P-256' }, false, []);
      return await crypto.subtle.deriveKey(
        { name: 'ECDH', public: otherPub }, this.myPrivateKey,
        { name: 'AES-GCM', length: 256 }, false, ['encrypt', 'decrypt']);
    } catch {
      return null;
    }
  }

  private uploadPublicKey(publicKey: string): Promise<any> {
    return firstValueFrom(this.http.post(`${this.api}/auth/users/public-key`, { publicKey }));
  }

  private privKeyStore(userId: string): string { return `echo_e2ee_priv_${userId}`; }
  private pubKeyStore(userId: string): string { return `echo_e2ee_pub_${userId}`; }

  private toB64(buf: ArrayBuffer): string {
    const bytes = new Uint8Array(buf);
    let bin = '';
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    return btoa(bin);
  }

  private fromB64(b64: string): ArrayBuffer {
    const bin = atob(b64);
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
    return bytes.buffer;
  }
}
