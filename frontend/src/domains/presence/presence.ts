import { Client, type StompSubscription } from '@stomp/stompjs';
import { apiClient } from '@/shared/lib/http/apiClient';
import { csrfHeader } from '@/domains/member/api/memberApi';

type PlaceStats = { id: number; active: number; today: number; total: number; favorites: number };
type Snapshot = { active: number | null; place: PlaceStats | null };
const empty: Snapshot = { active: null, place: null };
let state = empty;
const listeners = new Set<() => void>();
let wanted: number | null = null;
let changeRoom: (() => void) | undefined;

export const subscribe = (fn: () => void) => { listeners.add(fn); return () => { listeners.delete(fn); }; };
export const snapshot = () => state;
export const serverSnapshot = () => empty;
function set(next: Snapshot) { state = next; listeners.forEach(fn => fn()); }
export function viewPlace(id: number) {
  wanted = id;
  changeRoom?.();
  return () => { if (wanted === id) { wanted = null; changeRoom?.(); } };
}
function count(value: unknown): value is number { return Number.isSafeInteger(value) && Number(value) >= 0; }

export function startPresence() {
  let alive = true;
  let epoch = 0;
  let failures = 0;
  let retry: ReturnType<typeof setTimeout> | undefined;
  let pulse: ReturnType<typeof setInterval> | undefined;
  let client: Client | undefined;
  let room: StompSubscription | undefined;

  function stop() {
    epoch++;
    clearTimeout(retry);
    clearInterval(pulse);
    const old = client;
    client = undefined;
    room = undefined;
    if (old) void old.deactivate({ force: true });
    if (state !== empty) set(empty);
  }
  function start() {
    stop();
    if (!alive || document.hidden || !navigator.onLine) return;
    const version = epoch;
    const current = () => alive && version === epoch;
    function reconnect() {
      if (!current()) return;
      stop();
      const wait = Math.min(30000, 700 * 2 ** Math.min(failures++, 6));
      retry = setTimeout(start, wait * (0.7 + Math.random() * 0.6));
    }
    async function issue() {
      if (!current()) return;
      const headers = await csrfHeader();
      return (await apiClient.post<{ ticket: string; heartbeatMs: number }>('/api/v1/presence/ticket', null, { headers })).data;
    }
    async function connect() {
      // First visits from concurrent tabs must agree on the server-issued browser cookie.
      const grant = navigator.locks ? await navigator.locks.request('outpick-presence-ticket', issue) : await issue();
      if (!grant || !current()) return;
      const url = new URL('/ws', new URL(process.env.NEXT_PUBLIC_API_BASE_URL || '/', location.origin));
      url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:';
      const connection = new Client({
        brokerURL: url.href, connectHeaders: { ticket: grant.ticket }, reconnectDelay: 0,
        connectionTimeout: 8000, heartbeatIncoming: 10000, heartbeatOutgoing: 10000,
        onWebSocketClose: reconnect, onStompError: reconnect,
        onConnect: () => {
          if (!current()) return;
          failures = 0;
          connection.subscribe('/topic/presence/global', message => {
            if (!current()) return;
            const data = JSON.parse(message.body);
            if (count(data.active)) set({ ...state, active: data.active });
          }, { id: 'global' });
          changeRoom?.();
          pulse = setInterval(() => {
            if (current() && connection.connected) connection.publish({ destination: '/app/presence/heartbeat' });
          }, grant.heartbeatMs);
        },
      });
      client = connection;
      connection.activate();
    }
    void connect().catch(reconnect);
  }
  changeRoom = () => {
    if (room && client?.connected) room.unsubscribe();
    room = undefined;
    if (state.place) set({ ...state, place: null });
    if (!client?.connected || wanted === null) return;
    const id = wanted;
    const version = epoch;
    room = client.subscribe('/topic/presence/places/' + id, message => {
      if (!alive || epoch !== version || wanted !== id) return;
      const data = JSON.parse(message.body);
      const place = [data.active, data.today, data.total, data.favorites].every(count) ? { ...data, id } : null;
      set({ ...state, place });
    }, { id: 'place-' + id });
  };
  document.addEventListener('visibilitychange', start);
  window.addEventListener('online', start);
  window.addEventListener('offline', stop);
  window.addEventListener('pagehide', stop);
  window.addEventListener('pageshow', start);
  start();
  return () => {
    alive = false;
    changeRoom = undefined;
    document.removeEventListener('visibilitychange', start);
    window.removeEventListener('online', start);
    window.removeEventListener('offline', stop);
    window.removeEventListener('pagehide', stop);
    window.removeEventListener('pageshow', start);
    stop();
  };
}
