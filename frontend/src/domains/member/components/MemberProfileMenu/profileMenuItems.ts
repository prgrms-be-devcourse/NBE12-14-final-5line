import { adminNavigationItems, commonNavigationItems, memberReportLink } from '../../navigation/accountNavigationItems';

export type ProfileMenuAudience = 'account' | 'member' | 'admin';

type ProfileMenuLink = {
  label: string;
  href: string;
};

export const profileMenuItems: Record<ProfileMenuAudience, readonly ProfileMenuLink[]> = {
  account: commonNavigationItems,
  member: [...commonNavigationItems, memberReportLink],
  admin: [...commonNavigationItems, ...adminNavigationItems],
};
