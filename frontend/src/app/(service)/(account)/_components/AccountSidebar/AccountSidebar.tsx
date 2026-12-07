'use client';

import { useQuery } from '@tanstack/react-query';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useId } from 'react';
import type { Member } from '@/domains/member/api/memberApi';
import { adminNavigationItems, commonNavigationItems, memberNavigationItems } from '@/domains/member/navigation/accountNavigationItems';
import NotificationUnreadIndicator from '@/domains/notification/components/NotificationUnreadIndicator';
import type { AdminWorkCounts } from '@/domains/notification/api/adminNotificationApi';
import { adminWorkCountsQuery } from '@/domains/notification/queries/adminNotificationQueries';

const regularMemberItems = [...commonNavigationItems, ...memberNavigationItems];

function currentLocation(href: string, pathname: string) {
  if (pathname === href.replace(/\/$/, '')) return 'page';
  if (href === '/admin/places/' && pathname.startsWith(href)) return 'location';
  return undefined;
}

function NavigationLinks({ items, pathname, memberId, workCounts }: {
  items: typeof commonNavigationItems;
  pathname: string;
  memberId?: number;
  workCounts?: AdminWorkCounts;
}) {
  const unreadDescriptionId = useId();

  return (
    <ul className="flex flex-wrap gap-1 md:flex-col">
      {items.map(({ href, label, Icon }) => {
        const pendingCount = href === '/admin/operating-changes/' && workCounts
          ? workCounts.operatingReviewPlaces + (workCounts.evidenceRecheckItems ?? 0)
          : href === '/admin/place-reports/' ? workCounts?.placeReports : undefined;
        return (
          <li key={href}>
            <Link
              href={href}
              aria-current={currentLocation(href, pathname)}
              aria-label={pendingCount ? `${label} 미처리 ${pendingCount}건` : undefined}
              aria-describedby={href === '/mypage/notifications/' ? unreadDescriptionId : undefined}
              className="flex min-h-11 items-center gap-2 rounded-lg px-2.5 py-2 text-sm font-semibold whitespace-nowrap text-[#51627a]
                  hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#5147ff]
                  [&[aria-current]]:bg-[#eaf5ff] [&[aria-current]]:text-[#4338e8] md:px-3"
            >
              <Icon size={18} className="shrink-0" aria-hidden="true" />
              {label}
              {href === '/mypage/notifications/' && memberId !== undefined && (
                <NotificationUnreadIndicator memberId={memberId} descriptionId={unreadDescriptionId} />
              )}
              {!!pendingCount && <span aria-hidden="true" className="ml-auto rounded-full bg-[#eeeaff] px-2 py-0.5 text-xs text-[#4338e8]">
                {pendingCount}
              </span>}
            </Link>
          </li>
        );
      })}
    </ul>
  );
}

export default function AccountSidebar({ member }: { member: Pick<Member, 'id' | 'role'> }) {
  const pathname = usePathname().replace(/\/$/, '');
  const { id, role } = member;
  const workCounts = useQuery({ ...adminWorkCountsQuery, enabled: role === 'ADMIN' });

  return (
    <aside className="rounded-2xl border border-[#e4e9f1] bg-white p-2.5 md:p-3">
      <nav aria-label="공통 메뉴">
        <NavigationLinks items={role === 'USER' ? regularMemberItems : commonNavigationItems} pathname={pathname} memberId={id} />
      </nav>
      {role === 'ADMIN' && (
        <nav aria-label="관리자 메뉴" className="mt-3 border-t border-[#e4e9f1] pt-2">
          <NavigationLinks items={adminNavigationItems} pathname={pathname} workCounts={workCounts.data} />
        </nav>
      )}
    </aside>
  );
}
