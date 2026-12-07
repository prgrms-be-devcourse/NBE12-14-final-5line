'use client';

import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Bell, X } from 'lucide-react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useId, useRef, useState } from 'react';
import { markAdminNotificationRead, markAllAdminNotificationsRead, type AdminNotification } from '../api/adminNotificationApi';
import { adminNotificationInboxQuery, adminNotificationKey, adminNotificationUnreadQuery } from '../queries/adminNotificationQueries';

const actionClass = 'rounded-lg px-3 py-2 text-sm font-semibold text-[#5147d9] hover:bg-[#f3f1ff] focus-visible:outline-2 focus-visible:outline-[#5147ff] disabled:opacity-60';
const destinations = {
  PLACE_REPORT: { label: '장소 오류 제보', path: '/admin/place-reports/?id=' },
  OPERATING_REVIEW: { label: '운영 정보 검수', path: '/admin/operating-changes/?placeId=' },
  EVIDENCE_RECHECK: { label: '정보 재확인', path: '/admin/operating-changes/?recheckId=' },
};

export default function AdminNotificationMenu({ adminId, iconClassName }: { adminId: number; iconClassName: string }) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [open, setOpen] = useState(false);
  const [unreadOnly, setUnreadOnly] = useState(true);
  const titleId = useId();
  const dialogId = useId();
  const descriptionId = useId();
  const client = useQueryClient();
  const { data: hasUnread } = useQuery(adminNotificationUnreadQuery(adminId));
  const markAllRead = useMutation({
    mutationFn: markAllAdminNotificationsRead,
    onSuccess: () => client.invalidateQueries({ queryKey: adminNotificationKey(adminId) }),
  });

  const close = () => dialog.current?.close();

  return (
    <>
      <button type="button" className={`${iconClassName} relative cursor-pointer`} aria-label="관리자 알림함"
        aria-describedby={hasUnread ? descriptionId : undefined} aria-haspopup="dialog" aria-controls={dialogId}
        onClick={() => {
          if (!markAllRead.isPending) markAllRead.reset();
          setUnreadOnly(true);
          dialog.current?.showModal();
          setOpen(true);
        }}>
        <Bell size={22} strokeWidth={1.8} aria-hidden="true" />
        {hasUnread && <>
          <span aria-hidden="true" className="absolute top-2 right-1.5 size-2 rounded-full bg-red-500" />
          <span id={descriptionId} className="sr-only">읽지 않은 알림 있음</span>
        </>}
      </button>
      <dialog ref={dialog} id={dialogId} aria-labelledby={titleId} closedby="any" onClose={() => setOpen(false)}
        className="m-auto max-h-[calc(100%-2rem)] w-[calc(100%-2rem)] max-w-lg overflow-y-auto rounded-2xl bg-white p-5 text-[#16243b] shadow-xl backdrop:bg-slate-950/50 sm:p-6">
        <div className="mb-4 flex items-center justify-between gap-3">
          <h2 id={titleId} className="text-xl font-bold">관리자 알림함</h2>
          <button type="button" aria-label="알림함 닫기" className={iconClassName} onClick={close}>
            <X size={20} aria-hidden="true" />
          </button>
        </div>
        {open && <>
          <div className="mb-4 flex flex-wrap justify-between gap-2">
            <div role="group" aria-label="알림 필터" className="flex gap-2">
              <button type="button" aria-pressed={unreadOnly} className={`${actionClass} aria-pressed:bg-[#eeeaff]`}
                onClick={() => setUnreadOnly(true)}>미읽음</button>
              <button type="button" aria-pressed={!unreadOnly} className={`${actionClass} aria-pressed:bg-[#eeeaff]`}
                onClick={() => setUnreadOnly(false)}>전체</button>
            </div>
            <button type="button" className={actionClass} disabled={!hasUnread || markAllRead.isPending}
              onClick={() => markAllRead.mutate()}>
              {markAllRead.isPending ? '전체 읽음 처리 중…' : '전체 읽음'}
            </button>
          </div>
          {markAllRead.isError && <p role="alert" className="mb-2 text-sm text-red-700">전체 알림을 읽음 처리하지 못했어요.</p>}
          <AdminNotificationList key={String(unreadOnly)} adminId={adminId} unreadOnly={unreadOnly} onNavigate={close} />
        </>}
      </dialog>
    </>
  );
}

function AdminNotificationList({ adminId, unreadOnly, onNavigate }: {
  adminId: number; unreadOnly: boolean; onNavigate: () => void;
}) {
  const router = useRouter();
  const client = useQueryClient();
  const inbox = useInfiniteQuery(adminNotificationInboxQuery(adminId, unreadOnly));
  const markRead = useMutation({
    mutationFn: markAdminNotificationRead,
    onSuccess: () => { void client.invalidateQueries({ queryKey: adminNotificationKey(adminId) }); },
  });
  const items = inbox.data?.pages.flatMap(page => page.items) ?? [];

  async function openNotification(item: AdminNotification, href: string) {
    if (markRead.isPending) return;
    try {
      if (item.readAt === null) await markRead.mutateAsync(item.notificationId);
    } catch {
      return;
    }
    onNavigate();
    router.push(href);
  }

  return (
    <>
      {inbox.isPending && <p role="status" className="text-sm text-slate-600">알림을 불러오고 있어요.</p>}
      {inbox.isError && <div role="alert" className="text-sm text-red-700">
        알림을 불러오지 못했어요.{' '}
        <button type="button" className={actionClass} onClick={() => {
          if (inbox.isFetchNextPageError) void inbox.fetchNextPage();
          else void inbox.refetch();
        }}>다시 시도</button>
      </div>}
      {markRead.isError && <p role="alert" className="mb-2 text-sm text-red-700">알림을 읽음 처리하지 못했어요.</p>}
      {inbox.isSuccess && !items.length && <p className="text-sm text-slate-600">
        {unreadOnly ? '읽지 않은 알림이 없어요.' : '받은 알림이 없어요.'}
      </p>}
      {items.length > 0 && <ul className="divide-y divide-slate-200">
        {items.map(item => {
          const destination = destinations[item.eventType];
          const href = destination.path + item.targetId;
          return <li key={item.notificationId}>
            <Link href={href} className="block rounded-lg px-2 py-3 hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-[#5147ff]"
              onClick={event => {
                if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
                event.preventDefault();
                void openNotification(item, href);
              }}>
              <span className="block text-sm font-semibold">{destination.label}{item.placeName ? ` · ${item.placeName}` : ''}</span>
              {item.recheckReason && <span className="block text-xs text-slate-600">{item.recheckReason}</span>}
              <time className="text-xs text-slate-600" dateTime={item.createdAt}>{item.createdAt.replace('T', ' ').slice(0, 16)}</time>
              {item.readAt === null && <span className="ml-2 text-xs font-semibold text-[#5147d9]">미읽음</span>}
            </Link>
          </li>;
        })}
      </ul>}
      {inbox.hasNextPage && !inbox.isFetchNextPageError && <button type="button" className={`${actionClass} mt-3`}
        disabled={inbox.isFetching} onClick={() => void inbox.fetchNextPage()}>
        {inbox.isFetchingNextPage ? '불러오는 중…' : '더 보기'}
      </button>}
    </>
  );
}
