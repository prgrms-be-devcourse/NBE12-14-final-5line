'use client';

import { useQuery } from '@tanstack/react-query';
import { getSocialProviders, socialAuthorizationUrl } from '../api/memberApi';

export default function SocialSignIn({ next }: { next: string | null }) {
  const { data: providers } = useQuery({
    queryKey: ['auth', 'social-providers'],
    queryFn: ({ signal }) => getSocialProviders(signal),
    staleTime: 60_000,
    retry: false,
  });
  if (!providers?.length) return null;
  const button = 'relative flex min-h-12 w-full items-center justify-center px-10 text-sm font-medium focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-[#5942ff]';
  return <section aria-label="간편 로그인" className="mt-5 space-y-2.5">
    <div className="mb-3 flex items-center gap-3 text-xs font-semibold text-slate-600">
      <span className="h-px flex-1 bg-slate-200" />간편 로그인<span className="h-px flex-1 bg-slate-200" />
    </div>
    {providers.includes('kakao') && <a href={socialAuthorizationUrl('kakao', next)}
      className={`${button} social-signin-kakao rounded-[12px] bg-[#fee500]`}>
      <img src="/auth/kakao-login-symbol.svg" width="18" height="18" alt="" className="absolute left-3.5" />
      카카오 로그인
    </a>}
    {providers.includes('naver') && <a href={socialAuthorizationUrl('naver', next)}
      className={`${button} social-signin-naver rounded-[12px] bg-[#03a94d]`}>
      <img src="/auth/naver-login-icon.png" width="48" height="48" alt="" className="absolute left-0" />
      네이버 로그인
    </a>}
    {providers.includes('google') && <a href={socialAuthorizationUrl('google', next)}
      className={`${button} social-signin-google rounded-[12px] border border-[#747775] bg-white [font-family:'Google_Sans',Arial,sans-serif]`}>
      <img src="/auth/google-g.png" width="18" height="18" alt="" className="absolute left-3" />
      Google로 로그인
    </a>}
  </section>;
}
