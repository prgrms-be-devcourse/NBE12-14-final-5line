import type { PlaceSummary } from '../types/placeApi.type';

import collectedPhotos from './collectedPlacePhotos.json';

const collectedById = new Map(collectedPhotos.map(photo => [photo.id, photo]));

export type LicensedPlacePhoto = {
  originalUrl?: string;
  checkedAt?: string;
  url: string;
  attribution: string;
  source: string;
  licenseLabel: string;
  licenseUrl: string;
};

const photos: Record<string, { address: string; photo: LicensedPlacePhoto } | { id: number; photo: LicensedPlacePhoto }> = {
  '제주레일바이크': {
    address: '제주특별자치도 제주시 구좌읍 용눈이오름로 641',
    photo: {
      url: 'https://upload.wikimedia.org/wikipedia/commons/a/ac/Jeju_Rail_Bike.jpg',
      attribution: 'Jeju Rail Bike · ProjectManhattan',
      source: 'https://commons.wikimedia.org/wiki/File:Jeju_Rail_Bike.jpg',
      licenseLabel: 'CC BY-SA 3.0',
      licenseUrl: 'https://creativecommons.org/licenses/by-sa/3.0/',
    },
  },
  '엘리시안 강촌 스키장': {
    address: '강원특별자치도 춘천시 남산면 북한강변길 688',
    photo: {
      url: 'https://upload.wikimedia.org/wikipedia/commons/3/3d/Elysian_Gangchon%2C_Gangchon%2C_South_Korea_%283154680049%29.jpg',
      attribution: 'Elysian Gangchon · yeowatzup',
      source: 'https://commons.wikimedia.org/wiki/File:Elysian_Gangchon,_Gangchon,_South_Korea_(3154680049).jpg',
      licenseLabel: 'CC BY 2.0',
      licenseUrl: 'https://creativecommons.org/licenses/by/2.0/',
    },
  },
  '휘닉스 평창 스노우파크': {
    address: '강원특별자치도 평창군 봉평면 태기로 174',
    photo: {
      url: 'https://upload.wikimedia.org/wikipedia/commons/7/79/Bogwang_Phoenix_Park_02.jpg',
      attribution: 'Bogwang Phoenix Park 02 · Steven Williams',
      source: 'https://commons.wikimedia.org/wiki/File:Bogwang_Phoenix_Park_02.jpg',
      licenseLabel: 'CC BY-SA 3.0',
      licenseUrl: 'https://creativecommons.org/licenses/by-sa/3.0/',
    },
  },
  '강문해수욕장': {
    id: 379,
    photo: {
      url: 'https://upload.wikimedia.org/wikipedia/commons/7/7a/Gangmun_Beach.jpg',
      attribution: 'Gangmun Beach · Christophe95',
      source: 'https://commons.wikimedia.org/wiki/File:Gangmun_Beach.jpg',
      licenseLabel: 'CC BY-SA 4.0',
      licenseUrl: 'https://creativecommons.org/licenses/by-sa/4.0/',
    },
  },
  '알펜시아 스키700': {
    id: 524,
    photo: {
      url: 'https://upload.wikimedia.org/wikipedia/commons/f/f2/Alpensia.jpg',
      attribution: 'Alpensia · Albert Lee1',
      source: 'https://commons.wikimedia.org/wiki/File:Alpensia.jpg',
      licenseLabel: 'CC BY-SA 4.0',
      licenseUrl: 'https://creativecommons.org/licenses/by-sa/4.0/',
    },
  },
  '곤지암리조트 스키장': {
    address: '경기도 광주시 도척면 도척윗로 278',
    photo: {
      url: 'https://upload.wikimedia.org/wikipedia/commons/b/b5/%EA%B3%A4%EC%A7%80%EC%95%94_%EB%A6%AC%EC%A1%B0%ED%8A%B8_-_panoramio.jpg',
      attribution: '곤지암 리조트 - panoramio · 우한길(HK Woo)',
      source: 'https://commons.wikimedia.org/wiki/File:%EA%B3%A4%EC%A7%80%EC%95%94_%EB%A6%AC%EC%A1%B0%ED%8A%B8_-_panoramio.jpg',
      licenseLabel: 'CC BY 3.0',
      licenseUrl: 'https://creativecommons.org/licenses/by/3.0/',
    },
  },
  '캐리비안 베이': {
    id: 561,
    photo: {
      url: 'https://upload.wikimedia.org/wikipedia/commons/0/0e/%EC%BA%90%EB%A6%AC%EB%B9%84%EC%95%88_%EB%B2%A0%EC%9D%B4_%EC%B9%B4%EB%B0%94%EB%82%98.jpg',
      attribution: '캐리비안 베이 카바나 · 박은영',
      source: 'https://commons.wikimedia.org/wiki/File:%EC%BA%90%EB%A6%AC%EB%B9%84%EC%95%88_%EB%B2%A0%EC%9D%B4_%EC%B9%B4%EB%B0%94%EB%82%98.jpg',
      licenseLabel: 'CC BY 4.0',
      licenseUrl: 'https://creativecommons.org/licenses/by/4.0/',
    },
  },
  '송정솔바람해변해수욕장': {
    id: 449,
    photo: {
      url: 'https://www.kogl.or.kr/upload_recommend/2023New/%EA%B3%B5%EA%B3%B5%EB%88%84%EB%A6%AC/thumnail/%EA%B3%B5%EA%B3%B5%EB%88%84%EB%A6%AC%20%EC%8D%B8%EB%84%A4%EC%9D%BC%20%EB%B3%80%ED%99%98/12.%20%EB%82%A8%ED%95%B4%EA%B5%B0/02.%20%EC%BD%98%ED%85%90%EC%B8%A0/04.%20%EB%82%A8%ED%95%B4%EA%B5%B0%20%EC%86%8C%EC%85%9C%EB%AF%B8%EB%94%94%EC%96%B4/%EB%82%A8%ED%95%B4%EC%82%AC%EC%A7%84_2306_%EC%A0%9C8%EA%B2%BD%20%EC%86%A1%EC%A0%95%EC%86%94%EB%B0%94%EB%9E%8C%ED%95%B4%EB%B3%80-%EC%86%A1%EC%A0%95%ED%95%B4%EC%88%98%EC%9A%95%EC%9E%A5_detail_thumnail.jpg',
      attribution: '경상남도 남해군 · 제8경 송정솔바람해변',
      source: 'https://www.kogl.or.kr/recommend/recommendDivView.do?division=img&recommendIdx=57297',
      licenseLabel: '공공누리 제1유형',
      licenseUrl: 'https://www.kogl.or.kr/info/licenseType1.do',
    },
  },
};

export function getLicensedFacilityPhoto(place: Pick<PlaceSummary, 'id' | 'name' | 'address'>): LicensedPlacePhoto | null {
  const collected = collectedById.get(place.id);
  if (collected && collected.name === place.name && (!collected.address || collected.address === place.address?.trim())) {
    return collected;
  }
  const entry = place.name && Object.hasOwn(photos, place.name) ? photos[place.name] : null;
  if (!entry) return null;
  const matches = 'address' in entry ? place.address?.trim() === entry.address : place.id === entry.id;
  return matches ? entry.photo : null;
}
