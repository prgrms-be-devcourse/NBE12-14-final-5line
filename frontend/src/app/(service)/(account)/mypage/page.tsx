import { Suspense } from 'react';
import MypageAccount from './_components/MypageAccount';

export default function Page() {
  return <Suspense><MypageAccount /></Suspense>;
}
