import {Suspense} from 'react';
import Comparison from '@/domains/place/comparison/Comparison';
export default function Page(){return <Suspense fallback={<p>비교표를 준비하고 있어요.</p>}><Comparison/></Suspense>}
