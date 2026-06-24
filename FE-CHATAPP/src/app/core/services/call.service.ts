import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { ChatService } from './chat.service';

export type CallStatus = 'idle' | 'calling' | 'incoming' | 'in-call';

export interface CallState {
  status: CallStatus;
  peerUserId: string;
  peerName: string;
  conversationId: string;
  isCaller: boolean;
  micOn: boolean;
  camOn: boolean;
}

const IDLE: CallState = {
  status: 'idle', peerUserId: '', peerName: '', conversationId: '', isCaller: false, micOn: true, camOn: true,
};

const ICE_CONFIG: RTCConfiguration = {
  iceServers: [{ urls: ['stun:stun.l.google.com:19302', 'stun:stun1.l.google.com:19302'] }],
};

/** Manages a single 1-1 WebRTC video call. Signaling is relayed through chat-service. */
@Injectable({ providedIn: 'root' })
export class CallService {
  readonly state$ = new BehaviorSubject<CallState>({ ...IDLE });
  readonly localStream$ = new BehaviorSubject<MediaStream | null>(null);
  readonly remoteStream$ = new BehaviorSubject<MediaStream | null>(null);

  private pc: RTCPeerConnection | null = null;
  private localStream: MediaStream | null = null;
  private remoteStream: MediaStream | null = null;
  private pendingOfferSdp: string | null = null;          // offer received while ringing
  private pendingCandidates: RTCIceCandidateInit[] = [];   // ICE arriving before remoteDescription
  private connectTimer: ReturnType<typeof setTimeout> | null = null;

  constructor(private readonly chat: ChatService) {}

  private get s(): CallState { return this.state$.value; }
  private set(patch: Partial<CallState>): void { this.state$.next({ ...this.s, ...patch }); }

  // ─── Outgoing call ──────────────────────────────────────────────────────────
  async startCall(peerUserId: string, conversationId: string, peerName: string): Promise<void> {
    if (this.s.status !== 'idle') return;
    this.set({ status: 'calling', peerUserId, conversationId, peerName, isCaller: true, micOn: true, camOn: true });
    try {
      await this.openMedia();
      this.createPeer();
      const offer = await this.pc!.createOffer();
      await this.pc!.setLocalDescription(offer);
      this.signal('OFFER', JSON.stringify(offer));
      // Auto-cancel if the call never connects (avoids getting stuck "busy")
      this.connectTimer = setTimeout(() => { if (this.s.status !== 'in-call') this.hangup(); }, 30000);
    } catch (e) {
      this.cleanup(); throw e;
    }
  }

  // ─── Incoming call ────────────────────────────────────────────────────────────
  private onOffer(fromUserId: string, conversationId: string, sdp: string): void {
    if (this.s.status !== 'idle') { // busy → auto-reject
      this.chat.sendCallSignal(fromUserId, conversationId, 'REJECT', '').subscribe({ error: () => {} });
      return;
    }
    this.pendingOfferSdp = sdp;
    this.set({ status: 'incoming', peerUserId: fromUserId, conversationId, isCaller: false, micOn: true, camOn: true });
  }

  /** Caller/peer display name resolved by the component once it knows the conversation. */
  setPeerName(name: string): void { if (name) this.set({ peerName: name }); }

  async accept(): Promise<void> {
    if (this.s.status !== 'incoming' || !this.pendingOfferSdp) return;
    try {
      await this.openMedia();
      this.createPeer();
      await this.pc!.setRemoteDescription({ type: 'offer', sdp: JSON.parse(this.pendingOfferSdp).sdp });
      await this.flushCandidates();
      const answer = await this.pc!.createAnswer();
      await this.pc!.setLocalDescription(answer);
      this.signal('ANSWER', JSON.stringify(answer));
      this.pendingOfferSdp = null;
      this.set({ status: 'in-call' });
    } catch (e) {
      this.cleanup(); throw e;
    }
  }

  reject(): void {
    if (this.s.peerUserId) this.signal('REJECT', '');
    this.cleanup();
  }

  hangup(): void {
    if (this.s.peerUserId && (this.s.status === 'in-call' || this.s.status === 'calling')) this.signal('END', '');
    this.cleanup();
  }

  toggleMic(): void {
    if (!this.localStream) return;
    const on = !this.s.micOn;
    this.localStream.getAudioTracks().forEach(t => (t.enabled = on));
    this.set({ micOn: on });
  }

  toggleCam(): void {
    if (!this.localStream) return;
    const on = !this.s.camOn;
    this.localStream.getVideoTracks().forEach(t => (t.enabled = on));
    this.set({ camOn: on });
  }

  // ─── Signaling intake (called by the chat component on WS CALL_SIGNAL events) ──
  async handleSignal(signalType: string, fromUserId: string, conversationId: string, payload: string): Promise<void> {
    switch (signalType) {
      case 'OFFER':
        this.onOffer(fromUserId, conversationId, payload); break;
      case 'ANSWER':
        if (this.pc) {
          await this.pc.setRemoteDescription({ type: 'answer', sdp: JSON.parse(payload).sdp });
          await this.flushCandidates();
          this.set({ status: 'in-call' });
        }
        break;
      case 'ICE':
        try {
          const cand: RTCIceCandidateInit = JSON.parse(payload);
          if (this.pc && this.pc.remoteDescription) await this.pc.addIceCandidate(cand);
          else this.pendingCandidates.push(cand);
        } catch { /* ignore */ }
        break;
      case 'END':
      case 'REJECT':
        this.cleanup(); break;
    }
  }

  // ─── internals ────────────────────────────────────────────────────────────
  private async openMedia(): Promise<void> {
    if (!navigator.mediaDevices?.getUserMedia) {
      throw new Error('Trình duyệt không hỗ trợ camera/mic (cần truy cập qua localhost hoặc HTTPS).');
    }
    try {
      this.localStream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });
    } catch (e1) {
      // Fallback to audio-only (e.g. the machine has no webcam or it is in use)
      try {
        this.localStream = await navigator.mediaDevices.getUserMedia({ video: false, audio: true });
        this.set({ camOn: false });
      } catch {
        throw e1; // surface the original, more informative error
      }
    }
    this.localStream$.next(this.localStream);
  }

  private createPeer(): void {
    this.pc = new RTCPeerConnection(ICE_CONFIG);
    this.remoteStream = new MediaStream();
    this.remoteStream$.next(this.remoteStream);
    this.localStream?.getTracks().forEach(t => this.pc!.addTrack(t, this.localStream!));
    this.pc.ontrack = (ev) => {
      ev.streams[0]?.getTracks().forEach(t => this.remoteStream!.addTrack(t));
      this.remoteStream$.next(this.remoteStream);
    };
    this.pc.onicecandidate = (ev) => {
      if (ev.candidate) this.signal('ICE', JSON.stringify(ev.candidate.toJSON()));
    };
    this.pc.onconnectionstatechange = () => {
      const st = this.pc?.connectionState;
      if (st === 'failed' || st === 'disconnected' || st === 'closed') this.cleanup();
    };
  }

  private async flushCandidates(): Promise<void> {
    for (const c of this.pendingCandidates) {
      try { await this.pc!.addIceCandidate(c); } catch { /* ignore */ }
    }
    this.pendingCandidates = [];
  }

  private signal(type: string, payload: string): void {
    this.chat.sendCallSignal(this.s.peerUserId, this.s.conversationId, type, payload)
      .subscribe({ error: () => {} });
  }

  private cleanup(): void {
    if (this.connectTimer) { clearTimeout(this.connectTimer); this.connectTimer = null; }
    try { this.pc?.close(); } catch { /* ignore */ }
    this.pc = null;
    this.localStream?.getTracks().forEach(t => t.stop());
    this.localStream = null;
    this.remoteStream = null;
    this.pendingOfferSdp = null;
    this.pendingCandidates = [];
    this.localStream$.next(null);
    this.remoteStream$.next(null);
    this.state$.next({ ...IDLE });
  }
}
