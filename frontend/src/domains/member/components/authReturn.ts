const origin = 'https://outpick.invalid';

export function returnPath(value: string | null): string | null {
  if (!value?.startsWith('/') || value.startsWith('//') || /[\\\u0000-\u001f]/.test(value)) return null;
  const url = new URL(value, origin);
  if (url.origin !== origin || !/^\/(?:places|explore|mypage|admin)(?:\/|$)/.test(url.pathname)) return null;
  return url.pathname + url.search + url.hash;
}

export function loginForCurrentPage(fallback?: string) {
  const location = typeof window === 'undefined' ? null : window.location;
  const next = returnPath(location && location.pathname + location.search + location.hash) ?? returnPath(fallback ?? null);
  return next ? '/login/?next=' + encodeURIComponent(next) : '/login/';
}
