import type { Metadata } from 'next';
import { Suspense } from 'react';
import { notFound } from 'next/navigation';
import PlaceDetail from '../../detail/_components/PlaceDetail/PlaceDetail';
import { getIndexablePlace, getIndexablePlaceIds } from '@/domains/place/lib/placeIndex';
import { getLicensedFacilityPhoto } from '@/domains/place/lib/placeIllustration';

type PlacePageProps = { params: Promise<{ placeId: string }> };

export const dynamicParams = false;

export async function generateStaticParams() {
  const ids = await getIndexablePlaceIds();
  return ids.length ? ids.map(id => ({ placeId: String(id) })) : [{ placeId: 'unpublished' }];
}

export async function generateMetadata({ params }: PlacePageProps): Promise<Metadata> {
  const place = await getIndexablePlace((await params).placeId);
  if (!place) return { robots: { index: false, follow: true } };
  const url = `/places/p/${place.id}/`;
  const title = `${place.name} | OUTPICK`;
  const description = place.description?.replace(/\s+/g, ' ').trim().slice(0, 150)
    || [place.address, ...place.activities.map(activity => activity.activityTypeName)].filter(Boolean).join(' · ')
    || `${place.name}의 위치와 방문 정보를 OUTPICK에서 확인하세요.`;
  const photo = getLicensedFacilityPhoto(place);
  const images = photo ? [{ url: photo.url, alt: `${place.name} · ${photo.attribution} · ${photo.licenseLabel}` }] : undefined;
  return { title, description, alternates: { canonical: url },
    openGraph: { title, description, url, images, type: 'website', locale: 'ko_KR' },
    twitter: { card: 'summary_large_image', title, description, images } };
}

export default async function IndexedPlacePage({ params }: PlacePageProps) {
  const place = await getIndexablePlace((await params).placeId);
  if (!place) notFound();
  return <Suspense fallback={<main className="mx-auto max-w-5xl px-6 py-10">
    <h1 className="text-3xl font-bold text-[#17172b]">{place.name}</h1>
    {place.address && <p className="mt-3 text-slate-600">{place.address}</p>}
    {place.description?.trim() && <p className="mt-5 whitespace-pre-line text-slate-700">{place.description}</p>}
  </main>}>
    <PlaceDetail staticId={place.id} />
  </Suspense>;
}
