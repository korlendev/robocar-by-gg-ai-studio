import type { DifferentialCommand } from '../domain/types';

export type OutboundIntent =
  | { type: 'handshake'; protocolVersion: number }
  | { type: 'drive'; seq: number; command: DifferentialCommand }
  | { type: 'ping'; seq: number }
  | { type: 'stop' };

export type InboundMessage =
  | { type: 'ready'; deviceRole: string; protocolVersion: number }
  | { type: 'ack'; seq: number }
  | { type: 'pong'; seq: number }
  | {
      type: 'status';
      firmwareVersion: string;
      left: number;
      right: number;
      watchdogOk: boolean;
    }
  | { type: 'error'; code: string }
  | { type: 'unknown'; raw: string };

/**
 * Replaceable protocol contract between the UI/ViewModel layer and
 * the transport layer. Final command codes and Arduino firmware framing
 * can be swapped by providing a different ProtocolCodec implementation
 * without altering UI or Bluetooth transport code.
 */
export interface ProtocolCodec {
  readonly label: string;
  readonly protocolVersion: number;
  encode(intent: OutboundIntent): string;
  decodeLine(line: string): InboundMessage;
}

const MAX_SEQUENCE = 65535;
const MAX_FRAME_LENGTH = 48;

export function nextSequence(current: number): number {
  if (!Number.isFinite(current) || current < 0) {
    return 1;
  }
  return (Math.floor(current) % MAX_SEQUENCE) + 1;
}

function isValidSignedPwm(value: number): boolean {
  return Number.isInteger(value) && value >= -255 && value <= 255;
}

/**
 * Draft ASCII line-based protocol codec matching the v0.3 handover proposal.
 * Designed as a replaceable adapter until the shared Arduino firmware spec is finalized.
 */
export class DraftAsciiProtocolCodec implements ProtocolCodec {
  readonly label = 'Shared Protocol Adapter (Draft v1)';
  readonly protocolVersion = 1;

  encode(intent: OutboundIntent): string {
    switch (intent.type) {
      case 'handshake':
        return `HELLO,${intent.protocolVersion}\n`;
      case 'stop':
        return 'STOP\n';
      case 'ping':
        return `PING,${Math.max(1, Math.floor(intent.seq))}\n`;
      case 'drive': {
        const left = Math.max(-255, Math.min(255, Math.round(intent.command.left)));
        const right = Math.max(-255, Math.min(255, Math.round(intent.command.right)));
        const seq = Math.max(1, Math.floor(intent.seq));
        return `CMD,${seq},${left},${right}\n`;
      }
    }
  }

  decodeLine(rawLine: string): InboundMessage {
    const trimmed = rawLine.replace(/\r/g, '').trim();
    if (!trimmed) {
      return { type: 'unknown', raw: rawLine };
    }
    if (trimmed.length > MAX_FRAME_LENGTH) {
      return { type: 'error', code: 'FRAME_TOO_LONG' };
    }

    const parts = trimmed.split(',');
    const verb = parts[0];

    switch (verb) {
      case 'READY': {
        if (parts.length !== 3) {
          return { type: 'error', code: 'MALFORMED_READY' };
        }
        const version = Number(parts[2]);
        if (!Number.isInteger(version) || version < 1) {
          return { type: 'error', code: 'INVALID_PROTOCOL_VERSION' };
        }
        return {
          type: 'ready',
          deviceRole: parts[1] || 'ROBOCAR',
          protocolVersion: version,
        };
      }
      case 'ACK': {
        if (parts.length !== 2) {
          return { type: 'error', code: 'MALFORMED_ACK' };
        }
        const seq = Number(parts[1]);
        if (!Number.isInteger(seq) || seq < 1) {
          return { type: 'error', code: 'INVALID_SEQ' };
        }
        return { type: 'ack', seq };
      }
      case 'PONG': {
        if (parts.length !== 2) {
          return { type: 'error', code: 'MALFORMED_PONG' };
        }
        const seq = Number(parts[1]);
        if (!Number.isInteger(seq) || seq < 1) {
          return { type: 'error', code: 'INVALID_SEQ' };
        }
        return { type: 'pong', seq };
      }
      case 'STAT': {
        if (parts.length !== 5) {
          return { type: 'error', code: 'MALFORMED_STAT' };
        }
        const left = Number(parts[2]);
        const right = Number(parts[3]);
        if (!isValidSignedPwm(left) || !isValidSignedPwm(right)) {
          return { type: 'error', code: 'PWM_OUT_OF_RANGE' };
        }
        return {
          type: 'status',
          firmwareVersion: parts[1] || 'unknown',
          left,
          right,
          watchdogOk: parts[4] === 'OK' || parts[4] === '1',
        };
      }
      case 'ERR': {
        return {
          type: 'error',
          code: parts[1] || 'UNKNOWN_ERROR',
        };
      }
      default:
        return { type: 'unknown', raw: trimmed };
    }
  }
}
