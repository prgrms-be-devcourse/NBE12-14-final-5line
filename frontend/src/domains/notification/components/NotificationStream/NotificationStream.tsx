'use client';

import { useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { adminOperatingChangesKey } from '@/domains/admin/queries/adminOperatingChangeQueries';
import { adminEvidenceRechecksKey } from '@/domains/admin/api/adminEvidenceRecheckApi';
import { adminPlaceReportsKey } from '@/domains/admin/queries/adminPlaceReportQueries';
import { useCurrentMember } from '@/domains/member/hooks/useCurrentMember';
import { currentMemberQuery } from '@/domains/member/queries/currentMemberQuery';
import ActionToast from '@/shared/components/ActionToast';
import { openNotificationStream } from '../../api/notificationApi';
import { adminNotificationKey, adminWorkCountsKey } from '../../queries/adminNotificationQueries';
import { notificationInboxKey } from '../../queries/notificationQueries';

const TOAST_DURATION_MS = 5_000;

function isNotificationId(value: unknown): value is string {
  return typeof value === 'string' && /^(0|[1-9]\d*)$/.test(value);
}

function readReplayIds(data: string): unknown[] {
  try {
    const payload: unknown = JSON.parse(data);
    if (payload && typeof payload === 'object' && 'notificationIds' in payload
      && Array.isArray(payload.notificationIds)) {
      return payload.notificationIds;
    }
  } catch {
    // 올바른 복구 이벤트를 받을 때까지 수신 기준을 유지한다.
  }
  return [];
}

export default function NotificationStream() {
  const { data: member } = useCurrentMember();
  if (!member || (member.role !== 'USER' && member.role !== 'ADMIN')) return null;
  return <AccountNotificationStream key={`${member.role}:${member.id}`} memberId={member.id} role={member.role} />;
}

function AccountNotificationStream({ memberId, role }: { memberId: number; role: 'USER' | 'ADMIN' }) {
  const queryClient = useQueryClient();
  const [toast, setToast] = useState<{ sequence: number; message: string } | null>(null);

  useEffect(() => {
    if (typeof EventSource === 'undefined') return;

    let stream: EventSource | null = null;
    let lastId: string | undefined;
    let pendingCount = 0;
    let toastSequence = 0;
    let ready = false;
    let attemptedReplacement = false;

    function advanceCursor(id: unknown) {
      // 서버가 ID 오름차순으로 보낸다. 문자열을 유지해 큰 정수의 정밀도 손실을 피한다.
      if (!isNotificationId(id) || (lastId !== undefined && BigInt(id) <= BigInt(lastId))) return false;
      lastId = id;
      return true;
    }

    function refreshInbox() {
      const queryKey = role === 'ADMIN' ? adminNotificationKey(memberId) : notificationInboxKey(memberId);
      void queryClient.invalidateQueries({ queryKey });
    }

    function refreshAdminWork(type?: 'OPERATING_REVIEW' | 'PLACE_REPORT') {
      void queryClient.invalidateQueries({ queryKey: adminWorkCountsKey });
      if (!type || type === 'OPERATING_REVIEW') {
        void queryClient.invalidateQueries({ queryKey: adminOperatingChangesKey });
        void queryClient.invalidateQueries({ queryKey: adminEvidenceRechecksKey });
      }
      if (!type || type === 'PLACE_REPORT') {
        void queryClient.invalidateQueries({ queryKey: adminPlaceReportsKey });
      }
    }

    function showPending() {
      if (!ready || pendingCount === 0 || document.visibilityState !== 'visible') return;
      setToast({ sequence: ++toastSequence, message: `새 알림 ${pendingCount}개가 있어요` });
      pendingCount = 0;
    }

    async function replaceStream(closedStream: EventSource) {
      if (attemptedReplacement) return;
      attemptedReplacement = true;
      try {
        // 인증 조회의 401 처리는 일반 API와 진행 중인 쿠키 갱신을 공유한다.
        const member = await queryClient.fetchQuery({ ...currentMemberQuery, staleTime: 0, retry: false });
        const cachedMember = queryClient.getQueryData(currentMemberQuery.queryKey);
        if (stream === closedStream && member?.id === memberId && cachedMember?.id === memberId
          && cachedMember.role === role) {
          connect();
        }
      } catch {
        // 인증 확인에 실패하면 기존 알림함 조회를 계속 이용할 수 있다.
      }
    }

    function connect() {
      const connection = openNotificationStream(lastId, role);
      stream = connection;

      connection.addEventListener('ready', event => {
        if (stream !== connection || !(event instanceof MessageEvent) || !isNotificationId(event.lastEventId)) return;
        advanceCursor(event.lastEventId);
        ready = true;
        attemptedReplacement = false;
        refreshInbox();
        if (role === 'ADMIN') refreshAdminWork();
        showPending();
      });

      connection.addEventListener('notification', event => {
        if (stream !== connection || !(event instanceof MessageEvent) || !advanceCursor(event.lastEventId)) return;
        pendingCount++;
        refreshInbox();
        if (role === 'ADMIN') refreshAdminWork();
        showPending();
      });

      connection.addEventListener('notification-replay', event => {
        if (stream !== connection || !(event instanceof MessageEvent) || typeof event.data !== 'string') return;
        ready = false;
        for (const id of readReplayIds(event.data)) {
          if (advanceCursor(id)) pendingCount++;
        }
      });

      if (role === 'ADMIN') {
        connection.addEventListener('work-changed', event => {
          if (stream !== connection || !(event instanceof MessageEvent)) return;
          try {
            const type = JSON.parse(event.data)?.type;
            if (type === 'OPERATING_REVIEW' || type === 'PLACE_REPORT') refreshAdminWork(type);
          } catch {
            // 잘못된 업무 신호는 무시하고 다음 연결에서 최신 업무를 조회한다.
          }
        });
      }

      connection.onerror = () => {
        if (stream !== connection) return;
        ready = false;
        if (connection.readyState === EventSource.CLOSED) void replaceStream(connection);
      };
    }

    connect();
    document.addEventListener('visibilitychange', showPending);
    return () => {
      const connection = stream;
      stream = null;
      connection?.close();
      document.removeEventListener('visibilitychange', showPending);
    };
  }, [memberId, queryClient, role]);

  useEffect(() => {
    if (!toast) return;
    const timer = window.setTimeout(() => setToast(null), TOAST_DURATION_MS);
    return () => window.clearTimeout(timer);
  }, [toast]);

  return toast ? <ActionToast key={toast.sequence} message={toast.message} onDismiss={() => setToast(null)} /> : null;
}
