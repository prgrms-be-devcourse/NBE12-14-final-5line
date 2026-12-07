import { Suspense } from 'react';
import { SignupScreen } from '@/domains/member/components/AuthScreens';
export default function Page() { return <Suspense fallback={<p>가입 화면을 준비하고 있어요.</p>}><SignupScreen /></Suspense>; }
