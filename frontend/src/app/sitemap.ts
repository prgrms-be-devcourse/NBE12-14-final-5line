import type { MetadataRoute } from 'next';
import { getIndexablePlaceIds } from '@/domains/place/lib/placeIndex';

export const dynamic = 'force-static';

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const origin = process.env.NEXT_PUBLIC_SITE_URL ?? 'https://outpick.chocobe.shop';
  const ids = await getIndexablePlaceIds();
  return ['/', '/explore/', ...ids.map(id => `/places/p/${id}/`)]
    .map(path => ({ url: new URL(path, origin).href }));
}
